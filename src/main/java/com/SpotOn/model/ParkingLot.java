package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDateTime;

@Entity
@Table(name = "parking_lots")
public class ParkingLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Lot name is required")
    @Column(name = "lot_name")
    private String lotName;

    @NotBlank(message = "Location is required")
    private String location;

    @NotBlank(message = "Floor level is required")
    @Column(name = "floor_level")
    private String floorLevel;

    private String description;

    @NotNull(message = "Total slots is required")
    @PositiveOrZero(message = "Total slots must be zero or positive")
    @Column(name = "total_slots")
    private Integer totalSlots;

    @Column(name = "available_slots")
    private Integer availableSlots;

    @Enumerated(EnumType.STRING)
    @Column(name = "lot_status")
    private LotStatus lotStatus = LotStatus.AVAILABLE;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    @Column(name = "is_deleted")
    private Boolean isDeleted = false;
    
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    
    @Column(name = "deleted_reason")
    private String deletedReason;

    // Enums
    public enum LotStatus {
        AVAILABLE("Available"),
        UNDER_MAINTENANCE("Under Maintenance"),
        TEMPORARILY_UNAVAILABLE("Temporarily Unavailable");

        private final String displayName;

        LotStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public ParkingLot() {
    }

    public ParkingLot(String lotName, String location, String floorLevel, String description, Integer totalSlots) {
        this.lotName = lotName;
        this.location = location;
        this.floorLevel = floorLevel;
        this.description = description;
        this.totalSlots = totalSlots;
        this.availableSlots = totalSlots; // Initially all slots are available
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLotName() {
        return lotName;
    }

    public void setLotName(String lotName) {
        this.lotName = lotName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getFloorLevel() {
        return floorLevel;
    }

    public void setFloorLevel(String floorLevel) {
        this.floorLevel = floorLevel;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getTotalSlots() {
        return totalSlots;
    }

    public void setTotalSlots(Integer totalSlots) {
        this.totalSlots = totalSlots;
    }

    public Integer getAvailableSlots() {
        return availableSlots;
    }

    public void setAvailableSlots(Integer availableSlots) {
        this.availableSlots = availableSlots;
    }

    public LotStatus getLotStatus() {
        return lotStatus;
    }

    public void setLotStatus(LotStatus lotStatus) {
        this.lotStatus = lotStatus;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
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
    
    public Boolean getIsDeleted() {
        return isDeleted;
    }
    
    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }
    
    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }
    
    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
    
    public String getDeletedReason() {
        return deletedReason;
    }
    
    public void setDeletedReason(String deletedReason) {
        this.deletedReason = deletedReason;
    }
    
    // Helper method for soft delete
    public void softDelete(String reason) {
        this.isDeleted = true;
        this.deletedAt = LocalDateTime.now();
        this.deletedReason = reason;
        this.isActive = false;
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
        System.out.println("UPDATING ParkingLot ID: " + this.id + ", Name: " + this.lotName + ", Active: " + this.isActive);
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        System.out.println("CREATING ParkingLot Name: " + this.lotName + ", Active: " + this.isActive);
    }
}
