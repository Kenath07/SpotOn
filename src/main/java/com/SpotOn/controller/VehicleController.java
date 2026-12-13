package com.SpotOn.controller;

import com.SpotOn.dto.*;
import com.SpotOn.model.*;
import com.SpotOn.service.UserService;
import com.SpotOn.service.VehicleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/client/vehicles")
public class VehicleController {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private UserService userService;

    /**
     * Display vehicles page
     */
    @GetMapping
    public String vehiclesPage(HttpSession session, Model model) {
        User user = getCurrentUser(session);
        if (user == null) {
            return "redirect:/login";
        }

        List<Vehicle> vehicles = vehicleService.getUserVehicles(user.getId());
        List<VehicleDTO> vehicleDTOs = vehicles.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("vehicles", vehicleDTOs);
        model.addAttribute("user", user);
        model.addAttribute("vehicleTypes", Vehicle.VehicleType.values());

        return "client/vehicles";
    }

    /**
     * API: Get all vehicles for current user
     */
    @GetMapping("/api")
    @ResponseBody
    public ResponseEntity<List<VehicleDTO>> getUserVehicles(HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<Vehicle> vehicles = vehicleService.getUserVehicles(user.getId());
        List<VehicleDTO> vehicleDTOs = vehicles.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(vehicleDTOs);
    }

    /**
     * API: Get vehicle by ID
     */
    @GetMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<VehicleDTO> getVehicle(@PathVariable Long id, HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Optional<Vehicle> vehicle = vehicleService.getVehicleById(id);
        if (vehicle.isEmpty() || !vehicle.get().getUser().getId().equals(user.getId())) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(convertToDTO(vehicle.get()));
    }

    /**
     * API: Add a new car
     */
    @PostMapping("/api/car")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addCar(@RequestBody CarDTO carDTO,
            HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Please log in"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            // Set the user ID and vehicle type automatically
            carDTO.setUserId(user.getId());
            carDTO.setVehicleType(Vehicle.VehicleType.CAR);

            Car car = vehicleService.addCar(
                    user.getId(),
                    carDTO.getLicensePlate(),
                    carDTO.getBrand(),
                    carDTO.getModel(),
                    carDTO.getColor(),
                    carDTO.getYearManufactured(),
                    carDTO.getNumberOfDoors(),
                    carDTO.getEngineType(),
                    carDTO.getTransmissionType()
            );

            response.put("success", true);
            response.put("message", "Car added successfully");
            response.put("vehicle", new CarDTO(car));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Add a new bike
     */
    @PostMapping("/api/bike")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addBike(@RequestBody BikeDTO bikeDTO,
            HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Please log in"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            // Set the user ID and vehicle type automatically
            bikeDTO.setUserId(user.getId());
            bikeDTO.setVehicleType(Vehicle.VehicleType.BIKE);

            Bike bike = vehicleService.addBike(
                    user.getId(),
                    bikeDTO.getLicensePlate(),
                    bikeDTO.getBrand(),
                    bikeDTO.getModel(),
                    bikeDTO.getColor(),
                    bikeDTO.getYearManufactured(),
                    bikeDTO.getEngineCapacity(),
                    bikeDTO.getBikeType(),
                    bikeDTO.getHasSidecar()
            );

            response.put("success", true);
            response.put("message", "Bike added successfully");
            response.put("vehicle", new BikeDTO(bike));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Add a new jeep
     */
    @PostMapping("/api/jeep")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addJeep(@RequestBody JeepDTO jeepDTO,
            HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Please log in"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            // Set the user ID and vehicle type automatically
            jeepDTO.setUserId(user.getId());
            jeepDTO.setVehicleType(Vehicle.VehicleType.JEEP);

            Jeep jeep = vehicleService.addJeep(
                    user.getId(),
                    jeepDTO.getLicensePlate(),
                    jeepDTO.getBrand(),
                    jeepDTO.getModel(),
                    jeepDTO.getColor(),
                    jeepDTO.getYearManufactured(),
                    jeepDTO.getDriveType(),
                    jeepDTO.getHasWinch()
            );

            response.put("success", true);
            response.put("message", "Jeep added successfully");
            response.put("vehicle", new JeepDTO(jeep));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Add a new van
     */
    @PostMapping("/api/van")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addVan(@RequestBody VanDTO vanDTO,
            HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Please log in"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            // Set the user ID and vehicle type automatically
            vanDTO.setUserId(user.getId());
            vanDTO.setVehicleType(Vehicle.VehicleType.VAN);

            Van van = vehicleService.addVan(
                    user.getId(),
                    vanDTO.getLicensePlate(),
                    vanDTO.getBrand(),
                    vanDTO.getModel(),
                    vanDTO.getColor(),
                    vanDTO.getYearManufactured(),
                    vanDTO.getNumberOfSeats(),
                    vanDTO.getVanType(),
                    vanDTO.getHasSlidingDoor()
            );

            response.put("success", true);
            response.put("message", "Van added successfully");
            response.put("vehicle", new VanDTO(van));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Update vehicle
     */
    @PutMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateVehicle(@PathVariable Long id,
            @RequestBody Map<String, Object> vehicleData,
            HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Please log in"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            // Extract common fields
            String brand = (String) vehicleData.get("brand");
            String model = (String) vehicleData.get("model");
            String color = (String) vehicleData.get("color");
            Integer yearManufactured = vehicleData.get("yearManufactured") != null ? 
                (Integer) vehicleData.get("yearManufactured") : null;
            
            // Extract vehicle-specific fields
            Map<String, Object> specificFields = new HashMap<>();
            
            // Check which fields are present and add them to specificFields
            if (vehicleData.containsKey("numberOfDoors")) {
                specificFields.put("numberOfDoors", vehicleData.get("numberOfDoors"));
            }
            if (vehicleData.containsKey("engineType")) {
                specificFields.put("engineType", vehicleData.get("engineType"));
            }
            if (vehicleData.containsKey("transmissionType")) {
                specificFields.put("transmissionType", vehicleData.get("transmissionType"));
            }
            if (vehicleData.containsKey("engineCapacity")) {
                specificFields.put("engineCapacity", vehicleData.get("engineCapacity"));
            }
            if (vehicleData.containsKey("bikeType")) {
                specificFields.put("bikeType", vehicleData.get("bikeType"));
            }
            if (vehicleData.containsKey("hasSidecar")) {
                specificFields.put("hasSidecar", vehicleData.get("hasSidecar"));
            }
            if (vehicleData.containsKey("driveType")) {
                specificFields.put("driveType", vehicleData.get("driveType"));
            }
            if (vehicleData.containsKey("groundClearance")) {
                specificFields.put("groundClearance", vehicleData.get("groundClearance"));
            }
            if (vehicleData.containsKey("towingCapacity")) {
                specificFields.put("towingCapacity", vehicleData.get("towingCapacity"));
            }
            if (vehicleData.containsKey("hasWinch")) {
                specificFields.put("hasWinch", vehicleData.get("hasWinch"));
            }
            if (vehicleData.containsKey("vanType")) {
                specificFields.put("vanType", vehicleData.get("vanType"));
            }
            if (vehicleData.containsKey("numberOfSeats")) {
                specificFields.put("numberOfSeats", vehicleData.get("numberOfSeats"));
            }
            if (vehicleData.containsKey("cargoCapacity")) {
                specificFields.put("cargoCapacity", vehicleData.get("cargoCapacity"));
            }
            if (vehicleData.containsKey("maxPayload")) {
                specificFields.put("maxPayload", vehicleData.get("maxPayload"));
            }
            if (vehicleData.containsKey("hasSlidingDoor")) {
                specificFields.put("hasSlidingDoor", vehicleData.get("hasSlidingDoor"));
            }

            Vehicle vehicle = vehicleService.updateVehicleWithDetails(
                    id,
                    user.getId(),
                    brand,
                    model,
                    color,
                    yearManufactured,
                    specificFields
            );

            response.put("success", true);
            response.put("message", "Vehicle updated successfully");
            response.put("vehicle", convertToDTO(vehicle));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Delete vehicle
     */
    @DeleteMapping("/api/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteVehicle(@PathVariable Long id,
            HttpSession session) {
        User user = getCurrentUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Please log in"));
        }

        Map<String, Object> response = new HashMap<>();
        try {
            vehicleService.deleteVehicle(id, user.getId());
            response.put("success", true);
            response.put("message", "Vehicle deleted successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * API: Check license plate availability
     */
    @GetMapping("/api/check-license-plate/{licensePlate}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> checkLicensePlate(@PathVariable String licensePlate) {
        Map<String, Object> response = new HashMap<>();
        boolean exists = vehicleService.isLicensePlateExists(licensePlate);

        response.put("exists", exists);
        response.put("available", !exists);
        response.put("message", exists ? "License plate already exists" : "License plate is available");

        return ResponseEntity.ok(response);
    }

    /**
     * API: Get vehicle types and their enum options
     */
    @GetMapping("/api/vehicle-types")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getVehicleTypes() {
        Map<String, Object> response = new HashMap<>();

        response.put("vehicleTypes", Vehicle.VehicleType.values());
        response.put("carEngineTypes", Car.EngineType.values());
        response.put("carTransmissionTypes", Car.TransmissionType.values());
        response.put("bikeTypes", Bike.BikeType.values());
        response.put("jeepDriveTypes", Jeep.DriveType.values());
        response.put("vanTypes", Van.VanType.values());

        return ResponseEntity.ok(response);
    }

    /**
     * Helper method to get current user from session
     */
    private User getCurrentUser(HttpSession session) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        return loggedInUser;
    }

    /**
     * Helper method to convert Vehicle entity to appropriate DTO
     */
    private VehicleDTO convertToDTO(Vehicle vehicle) {
        switch (vehicle.getVehicleType()) {
            case CAR:
                return new CarDTO((Car) vehicle);
            case BIKE:
                return new BikeDTO((Bike) vehicle);
            case JEEP:
                return new JeepDTO((Jeep) vehicle);
            case VAN:
                return new VanDTO((Van) vehicle);
            default:
                return new VehicleDTO(vehicle);
        }
    }
}
