package com.SpotOn.service;

import com.SpotOn.model.*;
import com.SpotOn.repository.UserRepository;
import com.SpotOn.repository.VehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class VehicleService {

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Get all active vehicles for a specific user
     */
    public List<Vehicle> getUserVehicles(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        return vehicleRepository.findByUserAndIsActiveTrue(user);
    }

    /**
     * Get all active vehicles for a specific user by username
     */
    public List<Vehicle> getUserVehiclesByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found with username: " + username));
        return vehicleRepository.findByUserAndIsActiveTrue(user);
    }

    /**
     * Get vehicle by ID
     */
    public Optional<Vehicle> getVehicleById(Long vehicleId) {
        return vehicleRepository.findByIdWithUser(vehicleId);
    }

    /**
     * Check if user owns the vehicle
     */
    public boolean isVehicleOwnedByUser(Long vehicleId, Long userId) {
        Optional<Vehicle> vehicle = vehicleRepository.findById(vehicleId);
        return vehicle.isPresent()
                && vehicle.get().getIsActive();
    }

    /**
     * Add a new car
     */
    public Car addCar(Long userId, String licensePlate, String brand, String model, String color,
            Integer yearManufactured, Integer numberOfDoors, Car.EngineType engineType,
            Car.TransmissionType transmissionType) {

        validateLicensePlate(licensePlate);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        Car car = new Car(user, licensePlate, brand, model, color, yearManufactured);
        car.setNumberOfDoors(numberOfDoors);
        car.setEngineType(engineType);
        car.setTransmissionType(transmissionType);

        return vehicleRepository.save(car);
    }

    /**
     * Add a new bike
     */
    public Bike addBike(Long userId, String licensePlate, String brand, String model, String color,
            Integer yearManufactured, Integer engineCapacity, Bike.BikeType bikeType,
            Boolean hasSidecar) {

        validateLicensePlate(licensePlate);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        Bike bike = new Bike(user, licensePlate, brand, model, color, yearManufactured);
        bike.setEngineCapacity(engineCapacity);
        bike.setBikeType(bikeType);
        bike.setHasSidecar(hasSidecar);

        return vehicleRepository.save(bike);
    }

    /**
     * Add a new jeep
     */
    public Jeep addJeep(Long userId, String licensePlate, String brand, String model, String color,
            Integer yearManufactured, Jeep.DriveType driveType, Boolean hasWinch) {

        validateLicensePlate(licensePlate);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        Jeep jeep = new Jeep(user, licensePlate, brand, model, color, yearManufactured);
        jeep.setDriveType(driveType);
        jeep.setHasWinch(hasWinch);

        return vehicleRepository.save(jeep);
    }

    /**
     * Add a new van
     */
    public Van addVan(Long userId, String licensePlate, String brand, String model, String color,
            Integer yearManufactured, Integer numberOfSeats, Van.VanType vanType,
            Boolean hasSlidingDoor) {

        validateLicensePlate(licensePlate);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        Van van = new Van(user, licensePlate, brand, model, color, yearManufactured);
        van.setNumberOfSeats(numberOfSeats);
        van.setVanType(vanType);
        van.setHasSlidingDoor(hasSlidingDoor);

        return vehicleRepository.save(van);
    }

    /**
     * Update vehicle basic information
     */
    public Vehicle updateVehicle(Long vehicleId, Long userId, String brand, String model, String color,
            Integer yearManufactured) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with id: " + vehicleId));

        if (!vehicle.getUser().getId().equals(userId)) {
            throw new RuntimeException("You don't have permission to update this vehicle");
        }

        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setColor(color);
        vehicle.setYearManufactured(yearManufactured);

        return vehicleRepository.save(vehicle);
    }
    
    /**
     * Update vehicle with all details including type-specific fields
     */
    public Vehicle updateVehicleWithDetails(Long vehicleId, Long userId, String brand, String model, String color,
            Integer yearManufactured, java.util.Map<String, Object> specificFields) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with id: " + vehicleId));

        if (!vehicle.getUser().getId().equals(userId)) {
            throw new RuntimeException("You don't have permission to update this vehicle");
        }

        // Update common fields
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setColor(color);
        vehicle.setYearManufactured(yearManufactured);
        
        // Update vehicle-specific fields based on type
        if (vehicle instanceof Car) {
            Car car = (Car) vehicle;
            if (specificFields.containsKey("numberOfDoors") && specificFields.get("numberOfDoors") != null) {
                car.setNumberOfDoors((Integer) specificFields.get("numberOfDoors"));
            }
            if (specificFields.containsKey("engineType") && specificFields.get("engineType") != null) {
                car.setEngineType(Car.EngineType.valueOf((String) specificFields.get("engineType")));
            }
            if (specificFields.containsKey("transmissionType") && specificFields.get("transmissionType") != null) {
                car.setTransmissionType(Car.TransmissionType.valueOf((String) specificFields.get("transmissionType")));
            }
        } else if (vehicle instanceof Bike) {
            Bike bike = (Bike) vehicle;
            if (specificFields.containsKey("engineCapacity") && specificFields.get("engineCapacity") != null) {
                bike.setEngineCapacity((Integer) specificFields.get("engineCapacity"));
            }
            if (specificFields.containsKey("bikeType") && specificFields.get("bikeType") != null) {
                bike.setBikeType(Bike.BikeType.valueOf((String) specificFields.get("bikeType")));
            }
            if (specificFields.containsKey("hasSidecar")) {
                bike.setHasSidecar((Boolean) specificFields.get("hasSidecar"));
            }
        } else if (vehicle instanceof Jeep) {
            Jeep jeep = (Jeep) vehicle;
            if (specificFields.containsKey("driveType") && specificFields.get("driveType") != null) {
                jeep.setDriveType(Jeep.DriveType.valueOf((String) specificFields.get("driveType")));
            }
            if (specificFields.containsKey("groundClearance") && specificFields.get("groundClearance") != null) {
                Object value = specificFields.get("groundClearance");
                BigDecimal bigDecimalValue = value instanceof Integer ? 
                    BigDecimal.valueOf(((Integer) value).doubleValue()) : 
                    BigDecimal.valueOf((Double) value);
                jeep.setGroundClearance(bigDecimalValue);
            }
            if (specificFields.containsKey("towingCapacity") && specificFields.get("towingCapacity") != null) {
                Object value = specificFields.get("towingCapacity");
                BigDecimal bigDecimalValue = value instanceof Integer ? 
                    BigDecimal.valueOf(((Integer) value).doubleValue()) : 
                    BigDecimal.valueOf((Double) value);
                jeep.setTowingCapacity(bigDecimalValue);
            }
            if (specificFields.containsKey("hasWinch")) {
                jeep.setHasWinch((Boolean) specificFields.get("hasWinch"));
            }
        } else if (vehicle instanceof Van) {
            Van van = (Van) vehicle;
            if (specificFields.containsKey("vanType") && specificFields.get("vanType") != null) {
                van.setVanType(Van.VanType.valueOf((String) specificFields.get("vanType")));
            }
            if (specificFields.containsKey("numberOfSeats") && specificFields.get("numberOfSeats") != null) {
                van.setNumberOfSeats((Integer) specificFields.get("numberOfSeats"));
            }
            if (specificFields.containsKey("cargoCapacity") && specificFields.get("cargoCapacity") != null) {
                Object value = specificFields.get("cargoCapacity");
                BigDecimal bigDecimalValue = value instanceof Integer ? 
                    BigDecimal.valueOf(((Integer) value).doubleValue()) : 
                    BigDecimal.valueOf((Double) value);
                van.setCargoCapacity(bigDecimalValue);
            }
            if (specificFields.containsKey("maxPayload") && specificFields.get("maxPayload") != null) {
                Object value = specificFields.get("maxPayload");
                BigDecimal bigDecimalValue = value instanceof Integer ? 
                    BigDecimal.valueOf(((Integer) value).doubleValue()) : 
                    BigDecimal.valueOf((Double) value);
                van.setMaxPayload(bigDecimalValue);
            }
            if (specificFields.containsKey("hasSlidingDoor")) {
                van.setHasSlidingDoor((Boolean) specificFields.get("hasSlidingDoor"));
            }
        }

        return vehicleRepository.save(vehicle);
    }

    /**
     * Hard delete vehicle (completely remove from database)
     */
    public void deleteVehicle(Long vehicleId, Long userId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found with id: " + vehicleId));

        if (!vehicle.getUser().getId().equals(userId)) {
            throw new RuntimeException("You don't have permission to delete this vehicle");
        }

        // Hard delete - completely remove from database
        vehicleRepository.delete(vehicle);
    }

    /**
     * Get vehicles by type for a user
     */
    public List<Vehicle> getUserVehiclesByType(Long userId, Vehicle.VehicleType vehicleType) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        return vehicleRepository.findByUserAndVehicleType(user, vehicleType);
    }

    /**
     * Count total vehicles for a user
     */
    public long countUserVehicles(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        return vehicleRepository.countByUserAndIsActiveTrue(user);
    }

    /**
     * Search vehicles by brand or model
     */
    public List<Vehicle> searchUserVehicles(Long userId, String searchTerm) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        List<Vehicle> brandResults = vehicleRepository.findByUserAndBrandContainingIgnoreCaseAndIsActiveTrue(user, searchTerm);
        List<Vehicle> modelResults = vehicleRepository.findByUserAndModelContainingIgnoreCaseAndIsActiveTrue(user, searchTerm);

        // Combine results without duplicates
        brandResults.addAll(modelResults);
        return brandResults.stream().distinct().toList();
    }

    /**
     * Get all vehicle types enum values
     */
    public Vehicle.VehicleType[] getAllVehicleTypes() {
        return Vehicle.VehicleType.values();
    }

    /**
     * Validate license plate uniqueness
     */
    private void validateLicensePlate(String licensePlate) {
        if (vehicleRepository.existsByLicensePlate(licensePlate)) {
            throw new RuntimeException("A vehicle with license plate '" + licensePlate + "' already exists");
        }
    }

    /**
     * Get vehicle by license plate
     */
    public Optional<Vehicle> getVehicleByLicensePlate(String licensePlate) {
        return vehicleRepository.findByLicensePlateAndIsActiveTrue(licensePlate);
    }

    /**
     * Check if license plate exists
     */
    public boolean isLicensePlateExists(String licensePlate) {
        return vehicleRepository.existsByLicensePlate(licensePlate);
    }
}
