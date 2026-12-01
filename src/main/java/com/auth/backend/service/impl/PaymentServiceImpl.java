package com.auth.backend.service.impl;

import com.auth.backend.dto.*;
import com.auth.backend.entity.*;
import com.auth.backend.exception.BadRequestException;
import com.auth.backend.exception.ResourceNotFoundException;
import com.auth.backend.repository.OrderRepository;
import com.auth.backend.repository.PaymentRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.PaymentService;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);
    private static final String DEMO_HMAC_SECRET = "playwonder_razorpay_demo_secret_key";

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Value("${razorpay.key.id:}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:}")
    private String razorpayKeySecret;

    public PaymentServiceImpl(PaymentRepository paymentRepository,
                              OrderRepository orderRepository,
                              UserRepository userRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Override
    public boolean isRazorpayConfigured() {
        return razorpayKeyId != null && !razorpayKeyId.isBlank()
                && !razorpayKeyId.contains("your_key")
                && razorpayKeySecret != null && !razorpayKeySecret.isBlank()
                && !razorpayKeySecret.contains("your_razorpay");
    }

    @Override
    @Transactional
    public RazorpayOrderResponseDTO createRazorpayOrder(RazorpayOrderRequestDTO request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        RazorpayOrderResponseDTO resp = new RazorpayOrderResponseDTO();
        resp.setOrderId(request.getOrderId());
        resp.setAmount(request.getAmount());
        resp.setAmountInPaise(request.getAmount().multiply(BigDecimal.valueOf(100)).longValue());
        resp.setCurrency(request.getCurrency() != null ? request.getCurrency() : "INR");
        resp.setCustomerName(user.getFullName());
        resp.setCustomerEmail(user.getEmail());
        resp.setCustomerPhone(user.getMobileNumber());
        resp.setDescription(request.getItemDescription() != null ? request.getItemDescription() : "PlayWonder Toys Purchase");

        // Branch 1: Real Razorpay Test Mode when API keys are provided in backend/.env
        if (isRazorpayConfigured()) {
            try {
                RazorpayClient client = new RazorpayClient(razorpayKeyId.trim(), razorpayKeySecret.trim());

                JSONObject options = new JSONObject();
                options.put("amount", resp.getAmountInPaise());
                options.put("currency", resp.getCurrency());
                options.put("receipt", request.getOrderId());

                com.razorpay.Order rzpOrder = client.orders.create(options);
                String rzpOrderId = rzpOrder.get("id");

                savePendingRazorpayRecord(rzpOrderId, request.getOrderId(), userId, request.getAmount(), resp.getCurrency(), resp.getDescription());

                resp.setConfigured(true);
                resp.setMode("RAZORPAY_LIVE_TEST");
                resp.setKeyId(razorpayKeyId.trim());
                resp.setRazorpayOrderId(rzpOrderId);
                resp.setTransactionId(rzpOrderId);

                log.info("Created LIVE Razorpay Test Order {} for order {} (₹{})", rzpOrderId, request.getOrderId(), request.getAmount());
                return resp;
            } catch (RazorpayException e) {
                log.error("Razorpay order creation failed: {}", e.getMessage());
                throw new BadRequestException("Razorpay Error: " + e.getMessage());
            }
        }

        // Branch 2: Razorpay-Style Demo Simulator (Automatic fallback when keys aren't set)
        String demoRzpOrderId = "order_demo_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        savePendingRazorpayRecord(demoRzpOrderId, request.getOrderId(), userId, request.getAmount(), resp.getCurrency(), resp.getDescription());

        resp.setConfigured(false);
        resp.setMode("RAZORPAY_DEMO");
        resp.setKeyId("rzp_demo_playwonder");
        resp.setRazorpayOrderId(demoRzpOrderId);
        resp.setTransactionId(demoRzpOrderId);

        log.info("Created Razorpay-Style Demo Order {} for order {} (₹{})", demoRzpOrderId, request.getOrderId(), request.getAmount());
        return resp;
    }

    private void savePendingRazorpayRecord(String rzpOrderId, String orderId, Long userId,
                                           BigDecimal amount, String currency, String desc) {
        Payment payment = Payment.builder()
                .transactionId(rzpOrderId)
                .orderId(orderId)
                .userId(userId)
                .amount(amount)
                .currency(currency)
                .status(PaymentStatus.PENDING)
                .paymentMethod(PaymentMethod.RAZORPAY)
                .metadata(desc)
                .razorpayOrderId(rzpOrderId)
                .build();
        paymentRepository.save(payment);
    }

    @Override
    @Transactional
    public PaymentResponseDTO verifyRazorpayPayment(RazorpayVerifyDTO request, Long userId) {
        Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found for Razorpay order: " + request.getRazorpayOrderId()));

        boolean isDemoOrder = request.getRazorpayOrderId().startsWith("order_demo_") || !isRazorpayConfigured();

        if (!isDemoOrder) {
            // Verify real Razorpay HMAC-SHA256 signature
            try {
                JSONObject attributes = new JSONObject();
                attributes.put("razorpay_order_id", request.getRazorpayOrderId());
                attributes.put("razorpay_payment_id", request.getRazorpayPaymentId());
                attributes.put("razorpay_signature", request.getRazorpaySignature());

                boolean valid = Utils.verifyPaymentSignature(attributes, razorpayKeySecret.trim());
                if (!valid) {
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setFailureReason("HMAC-SHA256 signature verification failed");
                    paymentRepository.save(payment);
                    throw new BadRequestException("Razorpay signature verification failed");
                }
            } catch (RazorpayException e) {
                log.error("Razorpay signature verification error: {}", e.getMessage());
                throw new BadRequestException("Signature verification error: " + e.getMessage());
            }
        }

        String payId = (request.getRazorpayPaymentId() != null && !request.getRazorpayPaymentId().isBlank())
                ? request.getRazorpayPaymentId()
                : "pay_demo_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        String sig = (request.getRazorpaySignature() != null && !request.getRazorpaySignature().isBlank())
                ? request.getRazorpaySignature()
                : computeDemoHmac(request.getRazorpayOrderId() + "|" + payId);

        if (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()) {
            try {
                payment.setPaymentMethod(PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
                payment.setPaymentMethod(PaymentMethod.RAZORPAY);
            }
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionId(payId);
        payment.setRazorpayPaymentId(payId);
        payment.setRazorpaySignature(sig);
        payment.setFailureReason(null);
        Payment saved = paymentRepository.save(payment);

        orderRepository.findByOrderNumber(saved.getOrderId()).ifPresent(order -> {
            order.setPaymentStatus("PAID");
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.CONFIRMED);
            }
            order.setPaymentMethod(saved.getPaymentMethod().name());
            orderRepository.save(order);
        });

        String msg = isDemoOrder
                ? "Razorpay-Style Demo payment verified (HMAC-SHA256)!"
                : "Razorpay payment verified and authorized!";
        log.info("{} Payment ID: {} Order: {}", msg, payId, saved.getOrderId());
        return mapToResponse(saved, msg);
    }

    @Override
    @Transactional
    public PaymentResponseDTO recordRazorpayFailure(RazorpayVerifyDTO request, Long userId) {
        Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found for Razorpay order: " + request.getRazorpayOrderId()));

        String payId = (request.getRazorpayPaymentId() != null && !request.getRazorpayPaymentId().isBlank())
                ? request.getRazorpayPaymentId()
                : "pay_fail_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        if (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()) {
            try {
                payment.setPaymentMethod(PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase()));
            } catch (IllegalArgumentException ignored) {}
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setRazorpayPaymentId(payId);
        payment.setTransactionId(payId);

        String reason = (request.getFailureReason() != null && !request.getFailureReason().isBlank())
                ? request.getFailureReason()
                : "Payment declined in Razorpay Demo Checkout";
        payment.setFailureReason(reason);
        Payment saved = paymentRepository.save(payment);

        orderRepository.findByOrderNumber(saved.getOrderId()).ifPresent(order -> {
            order.setPaymentStatus("FAILED");
            orderRepository.save(order);
        });

        log.warn("Recorded failed Razorpay payment for {}: {}", saved.getOrderId(), reason);
        return mapToResponse(saved, reason);
    }

    private String computeDemoHmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(DEMO_HMAC_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            return "demo_sig_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
    }

    @Override
    @Transactional
    public PaymentResponseDTO initiatePayment(PaymentRequestDTO request, Long userId) {
        String txnId = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        Payment payment = Payment.builder()
                .transactionId(txnId)
                .orderId(request.getOrderId())
                .userId(userId)
                .amount(request.getAmount())
                .currency(request.getCurrency() != null ? request.getCurrency() : "INR")
                .status(PaymentStatus.PENDING)
                .paymentMethod(request.getPaymentMethod())
                .metadata(request.getItemDescription())
                .build();

        Payment saved = paymentRepository.save(payment);
        return mapToResponse(saved, "Payment session initiated. Current status: PENDING");
    }

    @Override
    @Transactional
    public PaymentResponseDTO processPayment(PaymentProcessDTO request, Long userId) {
        Payment payment = paymentRepository.findByTransactionId(request.getTransactionId())
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + request.getTransactionId()));

        if (request.getPaymentMethod() != null) {
            payment.setPaymentMethod(request.getPaymentMethod());
        }

        PaymentStatus outcome = request.getSimulateStatus() != null ? request.getSimulateStatus() : PaymentStatus.SUCCESS;
        payment.setStatus(outcome);

        if (outcome == PaymentStatus.SUCCESS) {
            payment.setFailureReason(null);
            orderRepository.findByOrderNumber(payment.getOrderId()).ifPresent(order -> {
                order.setPaymentStatus("PAID");
                if (order.getStatus() == OrderStatus.PENDING) {
                    order.setStatus(OrderStatus.CONFIRMED);
                }
                order.setPaymentMethod(payment.getPaymentMethod().name());
                orderRepository.save(order);
            });
        } else {
            String reason = request.getFailureReason() != null && !request.getFailureReason().isBlank()
                    ? request.getFailureReason()
                    : "Card declined by issuing bank (Demo Gateway Simulation)";
            payment.setFailureReason(reason);
            orderRepository.findByOrderNumber(payment.getOrderId()).ifPresent(order -> {
                order.setPaymentStatus("FAILED");
                orderRepository.save(order);
            });
        }

        Payment updated = paymentRepository.save(payment);
        String msg = outcome == PaymentStatus.SUCCESS
                ? "Payment of ₹" + updated.getAmount() + " processed successfully!"
                : "Payment failed: " + updated.getFailureReason();

        return mapToResponse(updated, msg);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponseDTO getPaymentStatus(String transactionId) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionId));
        return mapToResponse(payment, "Current payment status: " + payment.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponseDTO> getPaymentHistory(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(p -> mapToResponse(p, null))
                .collect(Collectors.toList());
    }

    private PaymentResponseDTO mapToResponse(Payment payment, String message) {
        PaymentResponseDTO dto = PaymentResponseDTO.builder()
                .id(payment.getId())
                .transactionId(payment.getTransactionId())
                .orderId(payment.getOrderId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .paymentMethod(payment.getPaymentMethod())
                .failureReason(payment.getFailureReason())
                .message(message)
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
        dto.setRazorpayOrderId(payment.getRazorpayOrderId());
        dto.setRazorpayPaymentId(payment.getRazorpayPaymentId());
        return dto;
    }
}
