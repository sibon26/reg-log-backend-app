package com.auth.backend.controller;

import com.auth.backend.dto.*;
import com.auth.backend.entity.User;
import com.auth.backend.exception.UnauthorizedException;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserRepository userRepository;

    public PaymentController(PaymentService paymentService, UserRepository userRepository) {
        this.paymentService = paymentService;
        this.userRepository = userRepository;
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new UnauthorizedException("User is not authenticated");
        }
        String email = auth.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user record not found"));
        return user.getId();
    }

    @GetMapping("/razorpay/status")
    public ResponseEntity<ApiResponse> getRazorpayStatus() {
        return ResponseEntity.ok(ApiResponse.success(
                "Razorpay configuration status",
                Map.of("configured", paymentService.isRazorpayConfigured())
        ));
    }

    @PostMapping("/razorpay/order")
    public ResponseEntity<ApiResponse> createRazorpayOrder(@Valid @RequestBody RazorpayOrderRequestDTO request) {
        Long userId = getCurrentUserId();
        RazorpayOrderResponseDTO response = paymentService.createRazorpayOrder(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Razorpay order initialized", response));
    }

    @PostMapping("/razorpay/verify")
    public ResponseEntity<ApiResponse> verifyRazorpayPayment(@Valid @RequestBody RazorpayVerifyDTO request) {
        Long userId = getCurrentUserId();
        PaymentResponseDTO response = paymentService.verifyRazorpayPayment(request, userId);
        return ResponseEntity.ok(ApiResponse.success(response.getMessage(), response));
    }

    @PostMapping("/razorpay/failure")
    public ResponseEntity<ApiResponse> recordRazorpayFailure(@Valid @RequestBody RazorpayVerifyDTO request) {
        Long userId = getCurrentUserId();
        PaymentResponseDTO response = paymentService.recordRazorpayFailure(request, userId);
        return ResponseEntity.ok(ApiResponse.success(response.getMessage(), response));
    }

    @PostMapping("/initiate")
    public ResponseEntity<ApiResponse> initiatePayment(@Valid @RequestBody PaymentRequestDTO request) {
        Long userId = getCurrentUserId();
        PaymentResponseDTO response = paymentService.initiatePayment(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment session initiated successfully", response));
    }

    @PostMapping("/process")
    public ResponseEntity<ApiResponse> processPayment(@Valid @RequestBody PaymentProcessDTO request) {
        Long userId = getCurrentUserId();
        PaymentResponseDTO response = paymentService.processPayment(request, userId);
        return ResponseEntity.ok(ApiResponse.success(response.getMessage(), response));
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<ApiResponse> getPaymentStatus(@PathVariable String transactionId) {
        PaymentResponseDTO response = paymentService.getPaymentStatus(transactionId);
        return ResponseEntity.ok(ApiResponse.success("Payment retrieved successfully", response));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse> getPaymentHistory() {
        Long userId = getCurrentUserId();
        List<PaymentResponseDTO> history = paymentService.getPaymentHistory(userId);
        return ResponseEntity.ok(ApiResponse.success("Payment history retrieved successfully", history));
    }
}
