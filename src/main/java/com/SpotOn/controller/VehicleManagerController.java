package com.SpotOn.controller;

import com.SpotOn.model.Vehicle;
import com.SpotOn.repository.VehicleRepository;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Vehicle Manager module: dashboard numbers and the vehicle records page.
 */
@Controller
@RequestMapping("/admin/vehicle-manager")
public class VehicleManagerController {

    private static final Logger logger = LoggerFactory.getLogger(VehicleManagerController.class);

    @Autowired
    private VehicleRepository vehicleRepository;

    private boolean isVehicleManager(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String role = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "VEHICLE_MANAGER".equals(role);
    }

    private List<Vehicle> allVehicles() {
        List<Vehicle> vehicles = vehicleRepository.findAll();
        vehicles.sort(Comparator.comparing(Vehicle::getId).reversed());
        return vehicles;
    }

    private Map<String, Long> countByType(List<Vehicle> vehicles) {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("CAR", 0L);
        counts.put("BIKE", 0L);
        counts.put("JEEP", 0L);
        counts.put("VAN", 0L);
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getVehicleType() != null) {
                counts.merge(vehicle.getVehicleType().name(), 1L, Long::sum);
            }
        }
        return counts;
    }

    @GetMapping({"", "/dashboard"})
    public String dashboard(HttpSession session, Model model) {
        if (!isVehicleManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<Vehicle> vehicles = allVehicles();
            long active = vehicles.stream().filter(v -> Boolean.TRUE.equals(v.getIsActive())).count();

            model.addAttribute("totalVehicles", vehicles.size());
            model.addAttribute("activeVehicles", active);
            model.addAttribute("typeCounts", countByType(vehicles));
            model.addAttribute("recentVehicles", vehicles.stream().limit(5).toList());
        } catch (Exception e) {
            logger.error("Error loading vehicle manager dashboard: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Error loading dashboard data: " + e.getMessage());
        }

        return "admin/vehicle-manager/dashboard";
    }

    @GetMapping("/vehicles")
    public String vehicles(HttpSession session, Model model,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String search) {
        if (!isVehicleManager(session)) {
            return "redirect:/admin/login";
        }

        try {
            List<Vehicle> vehicles = allVehicles();

            if (type != null && !type.isBlank() && !"ALL".equalsIgnoreCase(type)) {
                String wanted = type.toUpperCase(Locale.ROOT);
                vehicles = vehicles.stream()
                        .filter(v -> v.getVehicleType() != null && v.getVehicleType().name().equals(wanted))
                        .toList();
            }

            if (search != null && !search.isBlank()) {
                String term = search.trim().toLowerCase(Locale.ROOT);
                vehicles = vehicles.stream()
                        .filter(v -> contains(v.getLicensePlate(), term)
                        || contains(v.getBrand(), term)
                        || contains(v.getModel(), term)
                        || (v.getUser() != null && (contains(v.getUser().getFullName(), term)
                        || contains(v.getUser().getEmail(), term))))
                        .toList();
            }

            model.addAttribute("vehicles", vehicles);
            model.addAttribute("typeCounts", countByType(allVehicles()));
            model.addAttribute("selectedType", type != null ? type : "ALL");
            model.addAttribute("search", search != null ? search : "");
        } catch (Exception e) {
            logger.error("Error loading vehicle records: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Error loading vehicle records: " + e.getMessage());
            model.addAttribute("vehicles", new ArrayList<Vehicle>());
        }

        return "admin/vehicle-manager/vehicles";
    }

    private boolean contains(String value, String term) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(term);
    }
}
