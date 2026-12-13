package com.SpotOn.dto;

import com.SpotOn.model.Van;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public class VanDTO extends VehicleDTO {

    @DecimalMin(value = "1.0", message = "Cargo capacity must be at least 1 cubic meter")
    private BigDecimal cargoCapacity;

    @DecimalMin(value = "500.0", message = "Max payload must be at least 500kg")
    private BigDecimal maxPayload;

    @Min(value = 2, message = "Number of seats must be at least 2")
    private Integer numberOfSeats = 2;

    private Boolean hasSlidingDoor = false;
    private Van.VanType vanType;

    // Constructors
    public VanDTO() {
        super();
    }

    public VanDTO(Van van) {
        super(van);
        this.cargoCapacity = van.getCargoCapacity();
        this.maxPayload = van.getMaxPayload();
        this.numberOfSeats = van.getNumberOfSeats();
        this.hasSlidingDoor = van.getHasSlidingDoor();
        this.vanType = van.getVanType();
    }

    // Getters and Setters
    public BigDecimal getCargoCapacity() {
        return cargoCapacity;
    }

    public void setCargoCapacity(BigDecimal cargoCapacity) {
        this.cargoCapacity = cargoCapacity;
    }

    public BigDecimal getMaxPayload() {
        return maxPayload;
    }

    public void setMaxPayload(BigDecimal maxPayload) {
        this.maxPayload = maxPayload;
    }

    public Integer getNumberOfSeats() {
        return numberOfSeats;
    }

    public void setNumberOfSeats(Integer numberOfSeats) {
        this.numberOfSeats = numberOfSeats;
    }

    public Boolean getHasSlidingDoor() {
        return hasSlidingDoor;
    }

    public void setHasSlidingDoor(Boolean hasSlidingDoor) {
        this.hasSlidingDoor = hasSlidingDoor;
    }

    public Van.VanType getVanType() {
        return vanType;
    }

    public void setVanType(Van.VanType vanType) {
        this.vanType = vanType;
    }

    // Helper methods
    public String getVanTypeDisplayName() {
        return vanType != null ? vanType.getDisplayName() : "Unknown";
    }

    public String getCargoCapacityDisplay() {
        return cargoCapacity != null ? cargoCapacity + "m³" : "Unknown";
    }

    public String getMaxPayloadDisplay() {
        return maxPayload != null ? maxPayload + "kg" : "Unknown";
    }
}
