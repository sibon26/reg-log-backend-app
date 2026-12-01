package com.auth.backend.dto;

import com.auth.backend.entity.PaymentMethod;
import com.auth.backend.entity.PaymentStatus;
import jakarta.validation.constraints.NotBlank;

public class PaymentProcessDTO {

    @NotBlank(message = "Transaction ID is required")
    private String transactionId;

    private PaymentStatus simulateStatus;

    private PaymentMethod paymentMethod;

    private String testCardNumber;

    private String upiId;

    private String failureReason;

    public PaymentProcessDTO() {}

    public PaymentProcessDTO(String transactionId, PaymentStatus simulateStatus, PaymentMethod paymentMethod,
                             String testCardNumber, String upiId, String failureReason) {
        this.transactionId = transactionId;
        this.simulateStatus = simulateStatus;
        this.paymentMethod = paymentMethod;
        this.testCardNumber = testCardNumber;
        this.upiId = upiId;
        this.failureReason = failureReason;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String transactionId;
        private PaymentStatus simulateStatus;
        private PaymentMethod paymentMethod;
        private String testCardNumber;
        private String upiId;
        private String failureReason;

        public Builder transactionId(String transactionId) { this.transactionId = transactionId; return this; }
        public Builder simulateStatus(PaymentStatus simulateStatus) { this.simulateStatus = simulateStatus; return this; }
        public Builder paymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; return this; }
        public Builder testCardNumber(String testCardNumber) { this.testCardNumber = testCardNumber; return this; }
        public Builder upiId(String upiId) { this.upiId = upiId; return this; }
        public Builder failureReason(String failureReason) { this.failureReason = failureReason; return this; }

        public PaymentProcessDTO build() {
            return new PaymentProcessDTO(transactionId, simulateStatus, paymentMethod, testCardNumber, upiId, failureReason);
        }
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public PaymentStatus getSimulateStatus() { return simulateStatus; }
    public void setSimulateStatus(PaymentStatus simulateStatus) { this.simulateStatus = simulateStatus; }

    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getTestCardNumber() { return testCardNumber; }
    public void setTestCardNumber(String testCardNumber) { this.testCardNumber = testCardNumber; }

    public String getUpiId() { return upiId; }
    public void setUpiId(String upiId) { this.upiId = upiId; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
