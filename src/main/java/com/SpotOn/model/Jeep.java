package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

@Entity
@Table(name = "jeeps")
@DiscriminatorValue("JEEP")
public class Jeep extends Vehicle {

    @Enumerated(EnumType.STRING)
    @Column(name = "drive_type")
    private DriveType driveType;

    @DecimalMin(value = "100.0", message = "Ground clearance must be at least 100mm")
    @Column(name = "ground_clearance", precision = 5, scale = 2)
    private BigDecimal groundClearance;

    @Column(name = "towing_capacity", precision = 8, scale = 2)
    private BigDecimal towingCapacity;

    @Column(name = "has_winch")
    private Boolean hasWinch = false;

    // Enums
    public enum DriveType {
        TWO_WD("2WD"),
        FOUR_WD("4WD"),
        AWD("AWD");

        private final String displayName;

        DriveType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public Jeep() {
        super();
    }

    public Jeep(User user, String licensePlate, String brand, String model, String color, Integer yearManufactured) {
        super(user, licensePlate, brand, model, color, yearManufactured);
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.JEEP;
    }

    // Getters and Setters
    public DriveType getDriveType() {
        return driveType;
    }

    public void setDriveType(DriveType driveType) {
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

    @Override
    public String toString() {
        return String.format("Jeep{%s, driveType=%s, groundClearance=%smm, hasWinch=%s}",
                super.toString(), driveType, groundClearance, hasWinch);
    }
}
