package com.SpotOn.dto;

public class PayHereWebhookResponseDTO {
    private String orderId;
    private String transactionId;
    private String amount;
    private Integer status; // 2 = success, 0 = failed
    private String hash;
    private String merchantId;

    // Constructors
    public PayHereWebhookResponseDTO() {}

    public PayHereWebhookResponseDTO(String orderId, String transactionId, String amount, 
                                     Integer status, String hash, String merchantId) {
        this.orderId = orderId;
        this.transactionId = transactionId;
        this.amount = amount;
        this.status = status;
        this.hash = hash;
        this.merchantId = merchantId;
    }

    // Getters & Setters
    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    /**
     * Check if payment was successful
     */
    public boolean isSuccessful() {
        return status != null && status == 2;
    }
}
