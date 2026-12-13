package com.SpotOn.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CreateReservationDTO {

    @NotNull(message = "Parking slot ID is required")
    private Long parkingSlotId;

    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    @NotNull(message = "Start time is required")
    private LocalDateTime startTime;

    private LocalDateTime endTime;
    private String notes;

    // For admin created reservations
    private Long clientUserId;
    private boolean isAdminCreated = false;

    // Constructors
    public CreateReservationDTO() {
    }

    public CreateReservationDTO(Long parkingSlotId, Long vehicleId, LocalDateTime startTime) {
        this.parkingSlotId = parkingSlotId;
        this.vehicleId = vehicleId;
        this.startTime = startTime;
    }

    // Getters and Setters
    public Long getParkingSlotId() {
        return parkingSlotId;
    }

    public void setParkingSlotId(Long parkingSlotId) {
        this.parkingSlotId = parkingSlotId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Long getClientUserId() {
        return clientUserId;
    }

    public void setClientUserId(Long clientUserId) {
        this.clientUserId = clientUserId;
    }

    public boolean isAdminCreated() {
        return isAdminCreated;
    }

    public void setAdminCreated(boolean isAdminCreated) {
        this.isAdminCreated = isAdminCreated;
    }
}

// DTO for slot selection info
class SlotInfoDTO {

    private Long slotId;
    private String slotNumber;
    private String slotSection;
    private String slotType;
    private String location;
    private String floor;
    private BigDecimal hourlyRate;
    private boolean isVip;
    private boolean isAvailable;

    // Constructors
    public SlotInfoDTO() {
    }

    // Getters and Setters
    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public String getSlotNumber() {
        return slotNumber;
    }

    public void setSlotNumber(String slotNumber) {
        this.slotNumber = slotNumber;
    }

    public String getSlotSection() {
        return slotSection;
    }

    public void setSlotSection(String slotSection) {
        this.slotSection = slotSection;
    }

    public String getSlotType() {
        return slotType;
    }

    public void setSlotType(String slotType) {
        this.slotType = slotType;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getFloor() {
        return floor;
    }

    public void setFloor(String floor) {
        this.floor = floor;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public boolean isVip() {
        return isVip;
    }

    public void setVip(boolean isVip) {
        this.isVip = isVip;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean isAvailable) {
        this.isAvailable = isAvailable;
    }
}

// DTO for QR code scanning
class QRScanDTO {

    @NotNull(message = "QR code is required")
    private String qrCode;

    @NotNull(message = "Action is required")
    private String action; // "START" or "END"

    private LocalDateTime timestamp;

    // Constructors
    public QRScanDTO() {
    }

    public QRScanDTO(String qrCode, String action) {
        this.qrCode = qrCode;
        this.action = action;
        this.timestamp = LocalDateTime.now();
    }

    // Getters and Setters
    public String getQrCode() {
        return qrCode;
    }

    public void setQrCode(String qrCode) {
        this.qrCode = qrCode;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
