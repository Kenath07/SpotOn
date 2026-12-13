package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "lot_pricing",
        uniqueConstraints = @UniqueConstraint(columnNames = {"parking_lot_id", "is_vip_section"}))
public class LotPricing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parking_lot_id", nullable = false)
    @NotNull(message = "Parking lot is required")
    private ParkingLot parkingLot;

    @Column(name = "is_vip_section", nullable = false)
    private boolean vipSection = false;

    @Column(name = "hourly_rate", nullable = false, precision = 10, scale = 2)
    @NotNull(message = "Hourly rate is required")
    @DecimalMin(value = "0.01", message = "Hourly rate must be greater than 0")
    @DecimalMax(value = "999999.99", message = "Hourly rate cannot exceed 999,999.99")
    private BigDecimal hourlyRate;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Constructors
    public LotPricing() {
    }

    public LotPricing(ParkingLot parkingLot, boolean vipSection, BigDecimal hourlyRate) {
        this.parkingLot = parkingLot;
        this.vipSection = vipSection;
        this.hourlyRate = hourlyRate;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ParkingLot getParkingLot() {
        return parkingLot;
    }

    public void setParkingLot(ParkingLot parkingLot) {
        this.parkingLot = parkingLot;
    }

    public boolean isVipSection() {
        return vipSection;
    }

    public void setVipSection(boolean vipSection) {
        this.vipSection = vipSection;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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

    // Helper methods
    public String getSectionType() {
        return vipSection ? "VIP" : "Regular";
    }

    public String getFormattedRate() {
        return String.format("LKR %.2f/hour", hourlyRate);
    }
}
