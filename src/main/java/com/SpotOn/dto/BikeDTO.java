package com.SpotOn.dto;

import com.SpotOn.model.Bike;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public class BikeDTO extends VehicleDTO {

    @Min(value = 50, message = "Engine capacity must be at least 50cc")
    private Integer engineCapacity;

    private Bike.BikeType bikeType;
    private Boolean hasSidecar = false;
    private BigDecimal fuelCapacity;

    // Constructors
    public BikeDTO() {
        super();
    }

    public BikeDTO(Bike bike) {
        super(bike);
        this.engineCapacity = bike.getEngineCapacity();
        this.bikeType = bike.getBikeType();
        this.hasSidecar = bike.getHasSidecar();
        this.fuelCapacity = bike.getFuelCapacity();
    }

    // Getters and Setters
    public Integer getEngineCapacity() {
        return engineCapacity;
    }

    public void setEngineCapacity(Integer engineCapacity) {
        this.engineCapacity = engineCapacity;
    }

    public Bike.BikeType getBikeType() {
        return bikeType;
    }

    public void setBikeType(Bike.BikeType bikeType) {
        this.bikeType = bikeType;
    }

    public Boolean getHasSidecar() {
        return hasSidecar;
    }

    public void setHasSidecar(Boolean hasSidecar) {
        this.hasSidecar = hasSidecar;
    }

    public BigDecimal getFuelCapacity() {
        return fuelCapacity;
    }

    public void setFuelCapacity(BigDecimal fuelCapacity) {
        this.fuelCapacity = fuelCapacity;
    }

    // Helper methods
    public String getBikeTypeDisplayName() {
        return bikeType != null ? bikeType.getDisplayName() : "Unknown";
    }

    public String getEngineCapacityDisplay() {
        return engineCapacity != null ? engineCapacity + "cc" : "Unknown";
    }
}
