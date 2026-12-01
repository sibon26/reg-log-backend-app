package com.auth.backend.service;

import com.auth.backend.dto.*;

import java.util.List;

public interface PaymentService {

    PaymentResponseDTO initiatePayment(PaymentRequestDTO request, Long userId);

    PaymentResponseDTO processPayment(PaymentProcessDTO request, Long userId);

    PaymentResponseDTO getPaymentStatus(String transactionId);

    List<PaymentResponseDTO> getPaymentHistory(Long userId);

    boolean isRazorpayConfigured();

    RazorpayOrderResponseDTO createRazorpayOrder(RazorpayOrderRequestDTO request, Long userId);

    PaymentResponseDTO verifyRazorpayPayment(RazorpayVerifyDTO request, Long userId);

    PaymentResponseDTO recordRazorpayFailure(RazorpayVerifyDTO request, Long userId);
}
