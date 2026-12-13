package com.SpotOn.dto;

import com.SpotOn.model.ParkingSlot;

public class ParkingSlotDTO {

    private Long id;
    private String slotNumber;
    private String slotSection;
    private String slotStatus;
    private Integer rowNumber;
    private Integer columnNumber;
    private Long parkingLotId;

    // Default constructor
    public ParkingSlotDTO() {
    }

    // Constructor from ParkingSlot entity
    public ParkingSlotDTO(ParkingSlot slot) {
        this.id = slot.getId();
        this.slotNumber = slot.getSlotNumber();
        this.slotSection = slot.getSlotSection() != null ? slot.getSlotSection().name() : null;
        this.slotStatus = slot.getSlotStatus() != null ? slot.getSlotStatus().name() : null;
        this.rowNumber = slot.getRowNumber();
        this.columnNumber = slot.getColumnNumber();
        this.parkingLotId = slot.getParkingLot() != null ? slot.getParkingLot().getId() : null;
    }

    // Getters and setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getSlotStatus() {
        return slotStatus;
    }

    public void setSlotStatus(String slotStatus) {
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

    public Long getParkingLotId() {
        return parkingLotId;
    }

    public void setParkingLotId(Long parkingLotId) {
        this.parkingLotId = parkingLotId;
    }
}
