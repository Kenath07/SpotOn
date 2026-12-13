package com.SpotOn.dto;

import com.SpotOn.model.Jeep;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public class JeepDTO extends VehicleDTO {

    private Jeep.DriveType driveType;

    @DecimalMin(value = "100.0", message = "Ground clearance must be at least 100mm")
    private BigDecimal groundClearance;

    private BigDecimal towingCapacity;
    private Boolean hasWinch = false;

    // Constructors
    public JeepDTO() {
        super();
    }

    public JeepDTO(Jeep jeep) {
        super(jeep);
        this.driveType = jeep.getDriveType();
        this.groundClearance = jeep.getGroundClearance();
        this.towingCapacity = jeep.getTowingCapacity();
        this.hasWinch = jeep.getHasWinch();
    }

    // Getters and Setters
    public Jeep.DriveType getDriveType() {
        return driveType;
    }

    public void setDriveType(Jeep.DriveType driveType) {
        this.driveType = driveType;
    }

    public BigDecimal getGroundClearance() {
        return groundClearance;
    }

    public void setGroundClearance(BigDecimal groundClearance) {
        this.groundClearance = groundClearance;
    }

    public BigDecimal getTowingCapacity() {
        return towingCapacity;
    }

    public void setTowingCapacity(BigDecimal towingCapacity) {
        this.towingCapacity = towingCapacity;
    }

    public Boolean getHasWinch() {
        return hasWinch;
    }

    public void setHasWinch(Boolean hasWinch) {
        this.hasWinch = hasWinch;
    }

    // Helper methods
    public String getDriveTypeDisplayName() {
        return driveType != null ? driveType.getDisplayName() : "Unknown";
    }

    public String getGroundClearanceDisplay() {
        return groundClearance != null ? groundClearance + "mm" : "Unknown";
    }

    public String getTowingCapacityDisplay() {
        return towingCapacity != null ? towingCapacity + "kg" : "Unknown";
    }
}
