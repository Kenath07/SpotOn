package com.SpotOn.dto;

public class PayHerePaymentRequestDTO {
    private String orderId;
    private Double amount;
    private String itemsDescription;
    private String customerFirstName;
    private String customerLastName;
    private String customerEmail;
    private String customerPhone;

    // Constructors
    public PayHerePaymentRequestDTO() {}

    public PayHerePaymentRequestDTO(String orderId, Double amount, String itemsDescription, 
                                    String customerFirstName, String customerLastName, 
                                    String customerEmail, String customerPhone) {
        this.orderId = orderId;
        this.amount = amount;
        this.itemsDescription = itemsDescription;
        this.customerFirstName = customerFirstName;
        this.customerLastName = customerLastName;
        this.customerEmail = customerEmail;
        this.customerPhone = customerPhone;
    }

    // Getters & Setters
    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getItemsDescription() {
        return itemsDescription;
    }

    public void setItemsDescription(String itemsDescription) {
        this.itemsDescription = itemsDescription;
    }

    public String getCustomerFirstName() {
        return customerFirstName;
    }

    public void setCustomerFirstName(String customerFirstName) {
        this.customerFirstName = customerFirstName;
    }

    public String getCustomerLastName() {
        return customerLastName;
    }

    public void setCustomerLastName(String customerLastName) {
        this.customerLastName = customerLastName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }
}
