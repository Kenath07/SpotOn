package com.SpotOn.controller;

import com.SpotOn.dto.CreateReservationDTO;
import com.SpotOn.dto.ReservationDTO;
import com.SpotOn.dto.UpdateReservationDTO;
import com.SpotOn.model.*;
import com.SpotOn.repository.*;
import com.SpotOn.service.ReservationPdfService;
import com.SpotOn.service.ReservationService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/client/reservations")
public class ClientReservationController {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationPdfService reservationPdfService;

    @Autowired
    private ParkingSlotRepository parkingSlotRepository;

    @Autowired
    private ParkingLotRepository parkingLotRepository;

    @Autowired
    private LotPricingRepository lotPricingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    // Get all parking lots with slots availability
    @GetMapping("/lots")
    public ResponseEntity<List<ParkingLot>> getAllParkingLots() {
        List<ParkingLot> lots = parkingLotRepository.findByIsActiveTrue();
        return ResponseEntity.ok(lots);
    }

    // Get available slots for a specific lot
    @GetMapping("/lots/{lotId}/slots")
    public ResponseEntity<List<Map<String, Object>>> getAvailableSlots(@PathVariable Long lotId, HttpSession session) {
        Long currentUserId = getUserId(session); // Get current user for availability check

        List<ParkingSlot> slots = parkingSlotRepository.findByParkingLotId(lotId);
        // Filter for active slots
        slots = slots.stream().filter(slot -> Boolean.TRUE.equals(slot.getIsActive())).toList();

        List<Map<String, Object>> slotData = slots.stream()
                .map(slot -> {
                    Map<String, Object> slotInfo = new java.util.HashMap<>();
                    slotInfo.put("id", slot.getId());
                    slotInfo.put("slotNumber", slot.getSlotNumber() != null ? slot.getSlotNumber() : "");
                    // Return enum name for frontend filtering, display name for UI
                    slotInfo.put("slotSection", slot.getSlotSection() != null ? slot.getSlotSection().name() : "GENERAL");
                    slotInfo.put("slotSectionDisplay", slot.getSlotSection() != null ? slot.getSlotSection().getDisplayName() : "General");
                    slotInfo.put("slotType", slot.getSlotType() != null ? slot.getSlotType().getDisplayName() : "Regular");
                    slotInfo.put("slotStatus", slot.getSlotStatus() != null ? slot.getSlotStatus().name() : "UNKNOWN");
                    slotInfo.put("status", slot.getSlotStatus() != null ? slot.getSlotStatus().getDisplayName() : "Unknown");

                    // Use user-aware availability check if user is logged in
                    boolean isAvailable = currentUserId != null
                            ? slot.isAvailableForReservation(currentUserId)
                            : slot.isAvailableForReservation();
                    slotInfo.put("isAvailable", isAvailable);

                    slotInfo.put("rowNumber", slot.getRowNumber() != null ? slot.getRowNumber() : 0);
                    slotInfo.put("columnNumber", slot.getColumnNumber() != null ? slot.getColumnNumber() : 0);
                    slotInfo.put("isBlocked", Boolean.TRUE.equals(slot.getIsBlocked()));
                    slotInfo.put("blockedUntil", slot.getBlockedUntil());
                    slotInfo.put("blockedByUserId", slot.getBlockedByUserId());

                    // Add flag to indicate if current user blocked this slot
                    slotInfo.put("blockedByCurrentUser",
                            Boolean.TRUE.equals(slot.getIsBlocked())
                            && currentUserId != null
                            && currentUserId.equals(slot.getBlockedByUserId()));

                    // Get pricing information
                    boolean isVip = slot.getSlotSection() == ParkingSlot.SlotSection.VIP;
                    LotPricing pricing = lotPricingRepository.findActivePricingByLotAndSection(
                            slot.getParkingLot().getId(), isVip).orElse(null);
                    slotInfo.put("hourlyRate", pricing != null ? pricing.getHourlyRate() : BigDecimal.ZERO);
                    slotInfo.put("isVip", isVip);
                    slotInfo.put("lotLocation", slot.getParkingLot().getLocation());
                    slotInfo.put("lotFloor", slot.getParkingLot().getFloorLevel());

                    return slotInfo;
                })
                .toList();
        return ResponseEntity.ok(slotData);
    }

    // Get detailed slot information for popup
    @GetMapping("/slots/{slotId}/info")
    public ResponseEntity<Map<String, Object>> getSlotInfo(@PathVariable Long slotId) {
        ParkingSlot slot = parkingSlotRepository.findById(slotId)
                .orElseThrow(() -> new RuntimeException("Slot not found"));

        // Get pricing information
        boolean isVip = slot.getSlotSection() == ParkingSlot.SlotSection.VIP;
        LotPricing pricing = lotPricingRepository.findActivePricingByLotAndSection(
                slot.getParkingLot().getId(), isVip).orElse(null);

        Map<String, Object> slotInfo = new java.util.HashMap<>();
        slotInfo.put("id", slot.getId());
        slotInfo.put("slotNumber", slot.getSlotNumber());
        slotInfo.put("location", slot.getParkingLot().getLocation());
        slotInfo.put("floor", slot.getParkingLot().getFloorLevel());
        slotInfo.put("section", slot.getSlotSection().getDisplayName());
        slotInfo.put("type", slot.getSlotType().getDisplayName());
        slotInfo.put("status", slot.getSlotStatus().getDisplayName());
        slotInfo.put("isAvailable", slot.isAvailableForReservation());
        slotInfo.put("hourlyRate", pricing != null ? pricing.getHourlyRate() : BigDecimal.ZERO);
        slotInfo.put("isVip", isVip);
        slotInfo.put("description", slot.getParkingLot().getDescription() != null
                ? slot.getParkingLot().getDescription() : "Standard parking slot");

        return ResponseEntity.ok(slotInfo);
    }

    // Block slot temporarily during reservation process
    @PostMapping("/slots/{slotId}/block")
    public ResponseEntity<Map<String, Object>> blockSlot(@PathVariable Long slotId, HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "User not authenticated"));
        }

        boolean success = reservationService.blockSlotTemporarily(slotId, userId);

        // HashMap is used because blockedUntil is null when the block fails
        // (Map.of does not accept null values).
        Map<String, Object> response = new java.util.HashMap<>();
        response.put("success", success);
        response.put("message", success ? "Slot blocked temporarily" : "Slot not available");
        response.put("blockedUntil", success ? LocalDateTime.now().plusMinutes(5) : null);

        return ResponseEntity.ok(response);
    }

    // Helper method to get user ID from session
    private Long getUserId(HttpSession session) {
        // Try different session attribute names
        Long userId = (Long) session.getAttribute("userId");
        if (userId != null) {
            return userId;
        }

        User user = (User) session.getAttribute("loggedInUser");
        if (user != null) {
            return user.getId();
        }

        // Try other common session attribute names
        userId = (Long) session.getAttribute("user_id");
        if (userId != null) {
            return userId;
        }

        Object userObj = session.getAttribute("user");
        if (userObj instanceof User) {
            return ((User) userObj).getId();
        }

        return null;
    }

    // Debug endpoint to check session state
    @GetMapping("/debug/session")
    public ResponseEntity<Map<String, Object>> debugSession(HttpSession session) {
        Map<String, Object> sessionInfo = new java.util.HashMap<>();

        // Get all session attributes
        java.util.Enumeration<String> attributeNames = session.getAttributeNames();
        while (attributeNames.hasMoreElements()) {
            String name = attributeNames.nextElement();
            Object value = session.getAttribute(name);
            sessionInfo.put(name, value != null ? value.toString() : "null");
        }

        // Check userId specifically
        Long userId = getUserId(session);
        sessionInfo.put("resolvedUserId", userId);
        sessionInfo.put("sessionId", session.getId());

        return ResponseEntity.ok(sessionInfo);
    }

    // Get user's vehicles for selection
    @GetMapping("/vehicles")
    public ResponseEntity<List<Vehicle>> getUserVehicles(HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        List<Vehicle> vehicles = vehicleRepository.findByUserAndIsActiveTrue(user);
        return ResponseEntity.ok(vehicles);
    }

    // Calculate estimated pricing
    @PostMapping("/calculate-price")
    public ResponseEntity<Map<String, Object>> calculatePrice(@RequestBody Map<String, Object> request) {
        Long slotId = Long.valueOf(request.get("slotId").toString());
        LocalDateTime startTime = LocalDateTime.parse(request.get("startTime").toString());
        LocalDateTime endTime = LocalDateTime.parse(request.get("endTime").toString());

        ParkingSlot slot = parkingSlotRepository.findById(slotId)
                .orElseThrow(() -> new RuntimeException("Slot not found"));

        boolean isVip = slot.getSlotSection() == ParkingSlot.SlotSection.VIP;
        LotPricing pricing = lotPricingRepository.findActivePricingByLotAndSection(
                slot.getParkingLot().getId(), isVip)
                .orElseThrow(() -> new RuntimeException("Pricing not found"));

        // Calculate cost
        long minutes = java.time.Duration.between(startTime, endTime).toMinutes();
        double hours = Math.max(1.0, Math.ceil(minutes / 60.0)); // Minimum 1 hour
        BigDecimal estimatedCost = pricing.getHourlyRate().multiply(BigDecimal.valueOf(hours));

        return ResponseEntity.ok(Map.of(
                "estimatedCost", estimatedCost,
                "hourlyRate", pricing.getHourlyRate(),
                "duration", String.format("%.1f hours", hours),
                "isVip", isVip
        ));
    }

    // Create a reservation
    @PostMapping
    public ResponseEntity<Map<String, Object>> createReservation(
            @Valid @RequestBody CreateReservationDTO createReservationDTO,
            HttpSession session) {

        try {
            Long userId = getUserId(session);
            if (userId == null) {
                // Debug: Print session attributes
                System.out.println("Session attributes: " + java.util.Collections.list(session.getAttributeNames()));
                return ResponseEntity.status(401).body(Map.of(
                        "success", false,
                        "message", "User not authenticated. Please login again."
                ));
            }

            ReservationDTO reservation = reservationService.createReservation(createReservationDTO, userId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Reservation created successfully",
                    "reservation", reservation
            ));
        } catch (Exception e) {
            e.printStackTrace(); // Debug: Print full stack trace
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Confirm a reservation
    @PostMapping("/{reservationId}/confirm")
    public ResponseEntity<Map<String, Object>> confirmReservation(@PathVariable Long reservationId, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "User not authenticated"));
            }

            ReservationDTO reservation = reservationService.confirmReservation(reservationId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Reservation confirmed successfully",
                    "reservation", reservation
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Cancel a reservation
    @PostMapping("/{reservationId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelReservation(@PathVariable Long reservationId, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "User not authenticated"));
            }

            reservationService.cancelReservation(reservationId, userId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Reservation cancelled successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Update/Edit a reservation (reschedule before QR scan)
    @PutMapping("/{reservationId}")
    public ResponseEntity<Map<String, Object>> updateReservation(
            @PathVariable Long reservationId,
            @Valid @RequestBody UpdateReservationDTO updateReservationDTO,
            HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "User not authenticated"));
            }

            ReservationDTO reservation = reservationService.updateReservation(reservationId, updateReservationDTO, userId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Reservation updated successfully",
                    "reservation", reservation
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Get user's reservations
    @GetMapping
    public ResponseEntity<List<ReservationDTO>> getUserReservations(HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }

        List<ReservationDTO> reservations = reservationService.getUserReservations(userId);
        return ResponseEntity.ok(reservations);
    }

    // Get user's active reservations
    @GetMapping("/active")
    public ResponseEntity<List<ReservationDTO>> getActiveReservations(HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }

        List<ReservationDTO> reservations = reservationService.getActiveUserReservations(userId);
        return ResponseEntity.ok(reservations);
    }

    // Get reservation details
    @GetMapping("/{reservationId}")
    public ResponseEntity<ReservationDTO> getReservationDetails(@PathVariable Long reservationId, HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(401).build();
        }

        try {
            ReservationDTO reservation = reservationService.getReservationById(reservationId);

            // Check if user owns this reservation
            if (!reservation.getUserId().equals(userId)) {
                return ResponseEntity.status(403).build();
            }

            return ResponseEntity.ok(reservation);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ===== CLIENT RESERVATION PDF DOWNLOAD ENDPOINT =====

    /**
     * Download PDF for a single reservation (client-side)
     */
    @GetMapping("/{reservationId}/pdf")
    public ResponseEntity<byte[]> downloadReservationPdf(@PathVariable Long reservationId, HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            // Verify the reservation belongs to this user
            ReservationDTO reservation = reservationService.getReservationById(reservationId);
            if (!reservation.getUserId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            byte[] pdfBytes = reservationPdfService.generateSingleReservationPdf(reservationId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "SpotOn_Booking_" + reservation.getReservationCode() + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Client Reservation PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Download PDF report for all of the user's reservations
     */
    @GetMapping("/pdf/all")
    public ResponseEntity<byte[]> downloadAllMyReservationsPdf(HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            byte[] pdfBytes = reservationPdfService.generateUserReservationsPdf(userId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_My_Reservations.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Client All Reservations PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Download PDF report for a filtered list of user's reservations
     */
    @PostMapping("/pdf/filtered")
    public ResponseEntity<byte[]> downloadFilteredReservationsPdf(@RequestBody List<Long> reservationIds, HttpSession session) {
        Long userId = getUserId(session);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (reservationIds == null || reservationIds.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            byte[] pdfBytes = reservationPdfService.generateFilteredReservationsPdf(reservationIds, userId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Filtered_Reservations.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Client Filtered Reservations PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
