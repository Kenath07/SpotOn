package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Entity
@Table(name = "parking_slots")
public class ParkingSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Parking lot is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lot_id", referencedColumnName = "id")
    private ParkingLot parkingLot;

    @NotBlank(message = "Slot number is required")
    @Column(name = "slot_number", unique = true)
    private String slotNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "slot_section")
    private SlotSection slotSection;

    @Enumerated(EnumType.STRING)
    @Column(name = "slot_type")
    private SlotType slotType = SlotType.REGULAR;

    @Enumerated(EnumType.STRING)
    @Column(name = "slot_status")
    private SlotStatus slotStatus = SlotStatus.AVAILABLE;

    @Column(name = "slot_row")
    private Integer rowNumber;

    @Column(name = "slot_column")
    private Integer columnNumber;

    @Column(name = "is_active")
    private Boolean isActive = true;

    // Blocking mechanism for reservation process
    @Column(name = "is_blocked")
    private Boolean isBlocked = false;

    @Column(name = "blocked_until")
    private LocalDateTime blockedUntil;

    @Column(name = "blocked_by_user_id")
    private Long blockedByUserId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "is_deleted")
    private Boolean isDeleted = false;
    
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    
    @Column(name = "deleted_reason")
    private String deletedReason;

    // Enums
    public enum SlotSection {
        VIP("VIP Section", "VIP"),
        BLOCK_A("Block A", "A"),
        BLOCK_B("Block B", "B");

        private final String displayName;
        private final String prefix;

        SlotSection(String displayName, String prefix) {
            this.displayName = displayName;
            this.prefix = prefix;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getPrefix() {
            return prefix;
        }
    }

    public enum SlotType {
        REGULAR("Regular Vehicle"),
        DISABLED("Disabled Access"),
        ELECTRIC("Electric Vehicle"),
        LARGE("Large Vehicle");

        private final String displayName;

        SlotType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum SlotStatus {
        AVAILABLE("Available"),
        OCCUPIED("Occupied"),
        RESERVED("Reserved"),
        BLOCKED("Temporarily Blocked"),
        MAINTENANCE("Under Maintenance"),
        OUT_OF_ORDER("Out of Order");

        private final String displayName;

        SlotStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public ParkingSlot() {
    }

    public ParkingSlot(ParkingLot parkingLot, String slotNumber, SlotSection slotSection,
            Integer rowNumber, Integer columnNumber) {
        this.parkingLot = parkingLot;
        this.slotNumber = slotNumber;
        this.slotSection = slotSection;
        this.rowNumber = rowNumber;
        this.columnNumber = columnNumber;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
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

    public String getSlotNumber() {
        return slotNumber;
    }

    public void setSlotNumber(String slotNumber) {
        this.slotNumber = slotNumber;
    }

    public SlotSection getSlotSection() {
        return slotSection;
    }

    public void setSlotSection(SlotSection slotSection) {
        this.slotSection = slotSection;
    }

    public SlotType getSlotType() {
        return slotType;
    }

    public void setSlotType(SlotType slotType) {
        this.slotType = slotType;
    }

    public SlotStatus getSlotStatus() {
        return slotStatus;
    }

    public void setSlotStatus(SlotStatus slotStatus) {
        this.slotStatus = slotStatus;
    }

    public Integer getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(Integer rowNumber) {
        this.rowNumber = rowNumber;
    }

    public Integer getColumnNumber() {
        return columnNumber;
    }

    public void setColumnNumber(Integer columnNumber) {
        this.columnNumber = columnNumber;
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
        this.slotStatus = SlotStatus.OUT_OF_ORDER;
    }

    public Boolean getIsBlocked() {
        return isBlocked;
    }

    public void setIsBlocked(Boolean isBlocked) {
        this.isBlocked = isBlocked;
    }

    public LocalDateTime getBlockedUntil() {
        return blockedUntil;
    }

    public void setBlockedUntil(LocalDateTime blockedUntil) {
        this.blockedUntil = blockedUntil;
    }

    public Long getBlockedByUserId() {
        return blockedByUserId;
    }

    public void setBlockedByUserId(Long blockedByUserId) {
        this.blockedByUserId = blockedByUserId;
    }

    // Helper methods for blocking
    public boolean isAvailableForReservation() {
        if (!isActive || slotStatus != SlotStatus.AVAILABLE) {
            return false;
        }

        if (isBlocked != null && isBlocked) {
            if (blockedUntil != null && LocalDateTime.now().isAfter(blockedUntil)) {
                // Block has expired, should be cleaned up
                return true;
            }
            return false;
        }

        return true;
    }

    // User-aware availability check - allows the blocking user to proceed
    public boolean isAvailableForReservation(Long userId) {
        if (!isActive) {
            return false;
        }

        // If slot is not available (occupied, etc) but not blocked, it's unavailable
        if (slotStatus != SlotStatus.AVAILABLE && slotStatus != SlotStatus.BLOCKED) {
            return false;
        }

        // If slot is blocked
        if (isBlocked != null && isBlocked) {
            // Check if block has expired
            if (blockedUntil != null && LocalDateTime.now().isAfter(blockedUntil)) {
                // Block has expired, should be cleaned up
                return true;
            }

            // If blocked by the same user, allow them to proceed
            if (blockedByUserId != null && blockedByUserId.equals(userId)) {
                return true;
            }

            // Blocked by someone else, not available
            return false;
        }

        // Slot is available and not blocked
        return slotStatus == SlotStatus.AVAILABLE;
    }

    public void blockSlot(Long userId, int minutes) {
        this.isBlocked = true;
        this.blockedByUserId = userId;
        this.blockedUntil = LocalDateTime.now().plusMinutes(minutes);
        this.slotStatus = SlotStatus.BLOCKED;
    }

    public void unblockSlot() {
        this.isBlocked = false;
        this.blockedByUserId = null;
        this.blockedUntil = null;
        this.slotStatus = SlotStatus.AVAILABLE;
    }

    public boolean isBlockExpired() {
        return isBlocked != null && isBlocked
                && blockedUntil != null && LocalDateTime.now().isAfter(blockedUntil);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
