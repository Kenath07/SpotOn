package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id", nullable = false)
    @NotNull(message = "Reservation is required")
    private Reservation reservation;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @NotNull(message = "User is required")
    private User user;
    
    @Column(name = "payment_code", unique = true, nullable = false)
    @NotBlank(message = "Payment code is required")
    private String paymentCode;
    
    @Column(name = "total_amount", precision = 10, scale = 2, nullable = false)
    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.00", message = "Total amount cannot be negative")
    private BigDecimal totalAmount;
    
    @Column(name = "discount_amount", precision = 10, scale = 2)
    @DecimalMin(value = "0.00", message = "Discount amount cannot be negative")
    private BigDecimal discountAmount = BigDecimal.ZERO;
    
    @Column(name = "final_amount", precision = 10, scale = 2, nullable = false)
    @NotNull(message = "Final amount is required")
    @DecimalMin(value = "0.00", message = "Final amount cannot be negative")
    private BigDecimal finalAmount;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discount_coupon_id")
    private DiscountCoupon discountCoupon;
    
    @Column(name = "discount_code_used")
    private String discountCodeUsed;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;
    
    @Column(name = "transaction_id")
    private String transactionId;
    
    @Column(name = "payment_gateway_response", columnDefinition = "TEXT")
    private String paymentGatewayResponse;
    
    @Column(name = "loyalty_points_used")
    private Long loyaltyPointsUsed = 0L;
    
    @Column(name = "loyalty_points_discount", precision = 10, scale = 2)
    private BigDecimal loyaltyPointsDiscount = BigDecimal.ZERO;

    @Column(name = "refund_amount", precision = 10, scale = 2)
    private BigDecimal refundAmount = BigDecimal.ZERO;
    
    @Column(name = "payment_processed_at")
    private LocalDateTime paymentProcessedAt;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    // Enums
    public enum PaymentStatus {
        PENDING("Pending"),
        PROCESSING("Processing"),
        COMPLETED("Completed"),
        FAILED("Failed"),
        CANCELLED("Cancelled"),
        REFUNDED("Refunded");
        
        private final String displayName;
        
        PaymentStatus(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    public enum PaymentMethod {
        CREDIT_CARD("Credit Card"),
        DEBIT_CARD("Debit Card"),
        DIGITAL_WALLET("Digital Wallet"),
        BANK_TRANSFER("Bank Transfer"),
        MOBILE_PAYMENT("Mobile Payment"),
        CASH("Cash"),
        LOYALTY_POINTS("Loyalty Points");
        
        private final String displayName;
        
        PaymentMethod(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    // Constructors
    public Payment() {}
    
    public Payment(Reservation reservation, User user, BigDecimal totalAmount, PaymentMethod paymentMethod) {
        this.reservation = reservation;
        this.user = user;
        this.totalAmount = totalAmount;
        this.finalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.paymentCode = generatePaymentCode();
        this.transactionId = generateTransactionId();
    }
    
    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        if (paymentCode == null || paymentCode.trim().isEmpty()) {
            paymentCode = generatePaymentCode();
        }
        if (transactionId == null || transactionId.trim().isEmpty()) {
            transactionId = generateTransactionId();
        }
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Helper methods
    private String generatePaymentCode() {
        return "PAY-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000);
    }
    
    private String generateTransactionId() {
        return "TXN-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }
    
    public void applyDiscount(DiscountCoupon coupon) {
        if (coupon != null && coupon.isValid()) {
            this.discountCoupon = coupon;
            this.discountCodeUsed = coupon.getCouponCode();
            this.discountAmount = coupon.calculateDiscount(this.totalAmount);
            this.finalAmount = this.totalAmount.subtract(this.discountAmount);
        }
    }
    
    public boolean isPaid() {
        return paymentStatus == PaymentStatus.COMPLETED;
    }
    
    public boolean isPending() {
        return paymentStatus == PaymentStatus.PENDING || paymentStatus == PaymentStatus.PROCESSING;
    }
    
    public boolean canBeRefunded() {
        return paymentStatus == PaymentStatus.COMPLETED;
    }
    
    public boolean isLoyaltyPayment() {
        return loyaltyPointsUsed != null && loyaltyPointsUsed > 0;
    }
    
    public boolean isFullLoyaltyPayment() {
        return paymentMethod == PaymentMethod.LOYALTY_POINTS;
    }
    
    public void applyLoyaltyDiscount(Long pointsUsed, BigDecimal discount) {
        this.loyaltyPointsUsed = pointsUsed;
        this.loyaltyPointsDiscount = discount;
        this.finalAmount = this.totalAmount
                .subtract(this.discountAmount != null ? this.discountAmount : BigDecimal.ZERO)
                .subtract(discount);
        if (this.finalAmount.compareTo(BigDecimal.ZERO) < 0) {
            this.finalAmount = BigDecimal.ZERO;
        }
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Reservation getReservation() {
        return reservation;
    }
    
    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }
    
    public User getUser() {
        return user;
    }
    
    public void setUser(User user) {
        this.user = user;
    }
    
    public String getPaymentCode() {
        return paymentCode;
    }
    
    public void setPaymentCode(String paymentCode) {
        this.paymentCode = paymentCode;
    }
    
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }
    
    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }
    
    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }
    
    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }
    
    public BigDecimal getFinalAmount() {
        return finalAmount;
    }
    
    public void setFinalAmount(BigDecimal finalAmount) {
        this.finalAmount = finalAmount;
    }
    
    public DiscountCoupon getDiscountCoupon() {
        return discountCoupon;
    }
    
    public void setDiscountCoupon(DiscountCoupon discountCoupon) {
        this.discountCoupon = discountCoupon;
    }
    
    public String getDiscountCodeUsed() {
        return discountCodeUsed;
    }
    
    public void setDiscountCodeUsed(String discountCodeUsed) {
        this.discountCodeUsed = discountCodeUsed;
    }
    
    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }
    
    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }
    
    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }
    
    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
    
    public String getTransactionId() {
        return transactionId;
    }
    
    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }
    
    public String getPaymentGatewayResponse() {
        return paymentGatewayResponse;
    }
    
    public void setPaymentGatewayResponse(String paymentGatewayResponse) {
        this.paymentGatewayResponse = paymentGatewayResponse;
    }
    
    public LocalDateTime getPaymentProcessedAt() {
        return paymentProcessedAt;
    }
    
    public void setPaymentProcessedAt(LocalDateTime paymentProcessedAt) {
        this.paymentProcessedAt = paymentProcessedAt;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public Long getLoyaltyPointsUsed() {
        return loyaltyPointsUsed;
    }
    
    public void setLoyaltyPointsUsed(Long loyaltyPointsUsed) {
        this.loyaltyPointsUsed = loyaltyPointsUsed;
    }
    
    public BigDecimal getLoyaltyPointsDiscount() {
        return loyaltyPointsDiscount;
    }
    
    public void setLoyaltyPointsDiscount(BigDecimal loyaltyPointsDiscount) {
        this.loyaltyPointsDiscount = loyaltyPointsDiscount;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }
}