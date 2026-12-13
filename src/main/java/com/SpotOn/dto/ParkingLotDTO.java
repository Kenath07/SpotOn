package com.SpotOn.dto;

import com.SpotOn.model.ParkingLot;

public class ParkingLotDTO {

    private Long id;
    private String lotName;
    private String location;
    private String floorLevel;
    private String description;
    private Integer totalSlots;
    private Integer availableSlots;
    private boolean isActive;

    // Default constructor
    public ParkingLotDTO() {
    }

    // Constructor from ParkingLot entity
    public ParkingLotDTO(ParkingLot lot) {
        this.id = lot.getId();
        this.lotName = lot.getLotName();
        this.location = lot.getLocation();
        this.floorLevel = lot.getFloorLevel();
        this.description = lot.getDescription();
        this.totalSlots = lot.getTotalSlots();
        this.availableSlots = lot.getAvailableSlots();
        this.isActive = lot.getIsActive() != null ? lot.getIsActive() : false;
    }

    // Getters and setters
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

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
}
