package com.auth.backend.dto;

import com.auth.backend.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class PaymentRequestDTO {

    @NotBlank(message = "Order ID is required")
    private String orderId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.00", message = "Amount must be at least ₹1.00")
    private BigDecimal amount;

    private String currency = "INR";

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    private String itemDescription;

    public PaymentRequestDTO() {}

    public PaymentRequestDTO(String orderId, BigDecimal amount, String currency, PaymentMethod paymentMethod, String itemDescription) {
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency != null ? currency : "INR";
        this.paymentMethod = paymentMethod;
        this.itemDescription = itemDescription;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String orderId;
        private BigDecimal amount;
        private String currency = "INR";
        private PaymentMethod paymentMethod;
        private String itemDescription;

        public Builder orderId(String orderId) { this.orderId = orderId; return this; }
        public Builder amount(BigDecimal amount) { this.amount = amount; return this; }
        public Builder currency(String currency) { this.currency = currency; return this; }
        public Builder paymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; return this; }
        public Builder itemDescription(String itemDescription) { this.itemDescription = itemDescription; return this; }

        public PaymentRequestDTO build() {
            return new PaymentRequestDTO(orderId, amount, currency, paymentMethod, itemDescription);
        }
    }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getItemDescription() { return itemDescription; }
    public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }
}
