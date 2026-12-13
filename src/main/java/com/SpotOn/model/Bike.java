package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

@Entity
@Table(name = "bikes")
@DiscriminatorValue("BIKE")
public class Bike extends Vehicle {

    @Min(value = 50, message = "Engine capacity must be at least 50cc")
    @Column(name = "engine_capacity")
    private Integer engineCapacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "bike_type")
    private BikeType bikeType;

    @Column(name = "has_sidecar")
    private Boolean hasSidecar = false;

    @Column(name = "fuel_capacity", precision = 5, scale = 2)
    private BigDecimal fuelCapacity;

    // Enums
    public enum BikeType {
        SPORT("Sport"),
        CRUISER("Cruiser"),
        TOURING("Touring"),
        SCOOTER("Scooter"),
        DIRT("Dirt Bike"),
        STANDARD("Standard");

        private final String displayName;

        BikeType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public Bike() {
        super();
    }

    public Bike(User user, String licensePlate, String brand, String model, String color, Integer yearManufactured) {
        super(user, licensePlate, brand, model, color, yearManufactured);
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.BIKE;
    }

    // Getters and Setters
    public Integer getEngineCapacity() {
        return engineCapacity;
    }

    public void setEngineCapacity(Integer engineCapacity) {
        this.engineCapacity = engineCapacity;
    }

    public BikeType getBikeType() {
        return bikeType;
    }

    public void setBikeType(BikeType bikeType) {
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

    @Override
    public String toString() {
        return String.format("Bike{%s, engineCapacity=%dcc, type=%s, hasSidecar=%s}",
                super.toString(), engineCapacity, bikeType, hasSidecar);
    }
}
