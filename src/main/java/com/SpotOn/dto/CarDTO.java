package com.SpotOn.dto;

import com.SpotOn.model.Car;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public class CarDTO extends VehicleDTO {

    @Min(value = 2, message = "Number of doors must be at least 2")
    private Integer numberOfDoors = 4;

    private Car.EngineType engineType;
    private Car.TransmissionType transmissionType;
    private BigDecimal fuelCapacity;

    // Constructors
    public CarDTO() {
        super();
    }

    public CarDTO(Car car) {
        super(car);
        this.numberOfDoors = car.getNumberOfDoors();
        this.engineType = car.getEngineType();
        this.transmissionType = car.getTransmissionType();
        this.fuelCapacity = car.getFuelCapacity();
    }

    // Getters and Setters
    public Integer getNumberOfDoors() {
        return numberOfDoors;
    }

    public void setNumberOfDoors(Integer numberOfDoors) {
        this.numberOfDoors = numberOfDoors;
    }

    public Car.EngineType getEngineType() {
        return engineType;
    }

    public void setEngineType(Car.EngineType engineType) {
        this.engineType = engineType;
    }

    public Car.TransmissionType getTransmissionType() {
        return transmissionType;
    }

    public void setTransmissionType(Car.TransmissionType transmissionType) {
        this.transmissionType = transmissionType;
    }

    public BigDecimal getFuelCapacity() {
        return fuelCapacity;
    }

    public void setFuelCapacity(BigDecimal fuelCapacity) {
        this.fuelCapacity = fuelCapacity;
    }

    // Helper methods
    public String getEngineTypeDisplayName() {
        return engineType != null ? engineType.getDisplayName() : "Unknown";
    }

    public String getTransmissionTypeDisplayName() {
        return transmissionType != null ? transmissionType.getDisplayName() : "Unknown";
    }
}
