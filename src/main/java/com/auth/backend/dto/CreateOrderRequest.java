package com.auth.backend.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class CreateOrderRequest {

    private String orderNumber;
    private String shippingAddress;
    private String shippingCity;
    private String shippingPincode;
    private String shippingPhone;
    private String couponCode;
    private String paymentMethod = "CARD";
    private boolean giftWrap = false;
    private String giftMessage;

    @NotEmpty(message = "Order must contain at least one toy")
    private List<OrderLineInput> items;

    public static class OrderLineInput {
        private Long toyId;
        private int quantity = 1;

        public Long getToyId() { return toyId; }
        public void setToyId(Long toyId) { this.toyId = toyId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
    public String getShippingCity() { return shippingCity; }
    public void setShippingCity(String shippingCity) { this.shippingCity = shippingCity; }
    public String getShippingPincode() { return shippingPincode; }
    public void setShippingPincode(String shippingPincode) { this.shippingPincode = shippingPincode; }
    public String getShippingPhone() { return shippingPhone; }
    public void setShippingPhone(String shippingPhone) { this.shippingPhone = shippingPhone; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public boolean isGiftWrap() { return giftWrap; }
    public void setGiftWrap(boolean giftWrap) { this.giftWrap = giftWrap; }
    public String getGiftMessage() { return giftMessage; }
    public void setGiftMessage(String giftMessage) { this.giftMessage = giftMessage; }
    public List<OrderLineInput> getItems() { return items; }
    public void setItems(List<OrderLineInput> items) { this.items = items; }
}
