package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

@Entity
@Table(name = "vans")
@DiscriminatorValue("VAN")
public class Van extends Vehicle {

    @DecimalMin(value = "1.0", message = "Cargo capacity must be at least 1 cubic meter")
    @Column(name = "cargo_capacity", precision = 8, scale = 2)
    private BigDecimal cargoCapacity;

    @DecimalMin(value = "500.0", message = "Max payload must be at least 500kg")
    @Column(name = "max_payload", precision = 8, scale = 2)
    private BigDecimal maxPayload;

    @Min(value = 2, message = "Number of seats must be at least 2")
    @Column(name = "number_of_seats")
    private Integer numberOfSeats = 2;

    @Column(name = "has_sliding_door")
    private Boolean hasSlidingDoor = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "van_type")
    private VanType vanType;

    // Enums
    public enum VanType {
        CARGO("Cargo Van"),
        PASSENGER("Passenger Van"),
        MINIVAN("Minivan"),
        PANEL("Panel Van");

        private final String displayName;

        VanType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public Van() {
        super();
    }

    public Van(User user, String licensePlate, String brand, String model, String color, Integer yearManufactured) {
        super(user, licensePlate, brand, model, color, yearManufactured);
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.VAN;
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

    public VanType getVanType() {
        return vanType;
    }

    public void setVanType(VanType vanType) {
        this.vanType = vanType;
    }

    @Override
    public String toString() {
        return String.format("Van{%s, vanType=%s, seats=%d, cargoCapacity=%sm³}",
                super.toString(), vanType, numberOfSeats, cargoCapacity);
    }
}
