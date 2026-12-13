package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

@Entity
@Table(name = "cars")
@DiscriminatorValue("CAR")
public class Car extends Vehicle {

    @Min(value = 2, message = "Number of doors must be at least 2")
    @Column(name = "number_of_doors")
    private Integer numberOfDoors = 4;

    @Enumerated(EnumType.STRING)
    @Column(name = "engine_type")
    private EngineType engineType;

    @Enumerated(EnumType.STRING)
    @Column(name = "transmission_type")
    private TransmissionType transmissionType;

    @Column(name = "fuel_capacity", precision = 5, scale = 2)
    private BigDecimal fuelCapacity;

    // Enums
    public enum EngineType {
        PETROL("Petrol"),
        DIESEL("Diesel"),
        HYBRID("Hybrid"),
        ELECTRIC("Electric");

        private final String displayName;

        EngineType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum TransmissionType {
        MANUAL("Manual"),
        AUTOMATIC("Automatic");

        private final String displayName;

        TransmissionType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public Car() {
        super();
    }

    public Car(User user, String licensePlate, String brand, String model, String color, Integer yearManufactured) {
        super(user, licensePlate, brand, model, color, yearManufactured);
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.CAR;
    }

    // Getters and Setters
    public Integer getNumberOfDoors() {
        return numberOfDoors;
    }

    public void setNumberOfDoors(Integer numberOfDoors) {
        this.numberOfDoors = numberOfDoors;
    }

    public EngineType getEngineType() {
        return engineType;
    }

    public void setEngineType(EngineType engineType) {
        this.engineType = engineType;
    }

    public TransmissionType getTransmissionType() {
        return transmissionType;
    }

    public void setTransmissionType(TransmissionType transmissionType) {
        this.transmissionType = transmissionType;
    }

    public BigDecimal getFuelCapacity() {
        return fuelCapacity;
    }

    public void setFuelCapacity(BigDecimal fuelCapacity) {
        this.fuelCapacity = fuelCapacity;
    }

    @Override
    public String toString() {
        return String.format("Car{%s, doors=%d, engine=%s, transmission=%s}",
                super.toString(), numberOfDoors, engineType, transmissionType);
    }
}
