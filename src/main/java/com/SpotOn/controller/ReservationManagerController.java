package com.SpotOn.controller;

import com.SpotOn.dto.CreateReservationDTO;
import com.SpotOn.dto.ReservationDTO;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.User;
import com.SpotOn.model.Vehicle;
import com.SpotOn.repository.ParkingLotRepository;
import com.SpotOn.repository.ParkingSlotRepository;
import com.SpotOn.repository.UserRepository;
import com.SpotOn.repository.VehicleRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/reservation-manager")
public class ReservationManagerController {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationPdfService reservationPdfService;

    @Autowired
    private ParkingSlotRepository parkingSlotRepository;

    @Autowired
    private ParkingLotRepository parkingLotRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    // Dashboard - Get overview of all parking lots and slots
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        try {
            System.out.println("Loading reservation manager dashboard...");
            
            List<ParkingLot> lots = parkingLotRepository.findByIsActiveTrue();
            System.out.println("Found " + lots.size() + " active parking lots");
            
            List<ReservationDTO> todaysReservations = reservationService.getTodaysReservations();
            System.out.println("Found " + todaysReservations.size() + " today's reservations");
            
            List<ReservationDTO> ongoingReservations = reservationService.getOngoingReservations();
            System.out.println("Found " + ongoingReservations.size() + " ongoing reservations");

            Map<String, Object> dashboard = Map.of(
                    "parkingLots", lots,
                    "todaysReservations", todaysReservations,
                    "ongoingReservations", ongoingReservations,
                    "totalReservationsToday", todaysReservations.size(),
                    "activeReservations", ongoingReservations.size()
            );

            System.out.println("Dashboard loaded successfully");
            return ResponseEntity.ok(dashboard);
        } catch (Exception e) {
            System.err.println("Error loading dashboard: " + e.getMessage());
            e.printStackTrace();
            
            // Return error details for debugging
            return ResponseEntity.status(500).body(Map.of(
                    "error", "Error loading dashboard",
                    "message", e.getMessage() != null ? e.getMessage() : "Unknown error",
                    "type", e.getClass().getSimpleName()
            ));
        }
    }

    // Get all parking lots with detailed slot information
    @GetMapping("/lots")
    public ResponseEntity<List<Map<String, Object>>> getAllLotsWithSlots() {
        List<ParkingLot> lots = parkingLotRepository.findByIsActiveTrue();

        List<Map<String, Object>> lotsData = lots.stream()
                .map(lot -> {
                    List<ParkingSlot> slots = parkingSlotRepository.findByParkingLotId(lot.getId());
                    long availableSlots = slots.stream()
                            .filter(slot -> slot.getSlotStatus() == ParkingSlot.SlotStatus.AVAILABLE)
                            .count();
                    long occupiedSlots = slots.stream()
                            .filter(slot -> slot.getSlotStatus() == ParkingSlot.SlotStatus.OCCUPIED)
                            .count();
                    long reservedSlots = slots.stream()
                            .filter(slot -> slot.getSlotStatus() == ParkingSlot.SlotStatus.RESERVED)
                            .count();
                    long blockedSlots = slots.stream()
                            .filter(slot -> Boolean.TRUE.equals(slot.getIsBlocked()))
                            .count();

                    Map<String, Object> lotData = Map.of(
                            "lot", lot,
                            "totalSlots", slots.size(),
                            "availableSlots", availableSlots,
                            "occupiedSlots", occupiedSlots,
                            "reservedSlots", reservedSlots,
                            "blockedSlots", blockedSlots,
                            "slots", slots
                    );
                    return lotData;
                })
                .toList();

        return ResponseEntity.ok(lotsData);
    }

    // Get detailed slot view for a specific lot (like client view)
    @GetMapping("/lots/{lotId}/slots")
    public ResponseEntity<List<Map<String, Object>>> getLotSlotsDetailed(@PathVariable Long lotId) {
        List<ParkingSlot> slots = parkingSlotRepository.findByParkingLotId(lotId);

        List<Map<String, Object>> slotData = slots.stream()
                .map(slot -> {
                    // Use a HashMap: Map.of rejects null values, and blockedUntil is
                    // null for every slot that is not blocked.
                    Map<String, Object> slotInfo = new java.util.HashMap<>();
                    slotInfo.put("id", slot.getId());
                    slotInfo.put("slotNumber", slot.getSlotNumber());
                    slotInfo.put("slotSection", slot.getSlotSection() != null
                            ? slot.getSlotSection().getDisplayName() : "General");
                    slotInfo.put("slotType", slot.getSlotType() != null
                            ? slot.getSlotType().getDisplayName() : "Regular");
                    slotInfo.put("status", slot.getSlotStatus() != null
                            ? slot.getSlotStatus().getDisplayName() : "Unknown");
                    slotInfo.put("isAvailable", slot.isAvailableForReservation());
                    slotInfo.put("isBlocked", Boolean.TRUE.equals(slot.getIsBlocked()));
                    slotInfo.put("blockedUntil", slot.getBlockedUntil());
                    slotInfo.put("rowNumber", slot.getRowNumber());
                    slotInfo.put("columnNumber", slot.getColumnNumber());
                    return slotInfo;
                })
                .toList();

        return ResponseEntity.ok(slotData);
    }

    // Get all reservations with filters
    @GetMapping("/reservations")
    public ResponseEntity<List<ReservationDTO>> getAllReservations(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String date) {

        if ("today".equals(date)) {
            return ResponseEntity.ok(reservationService.getTodaysReservations());
        } else if ("ongoing".equals(status)) {
            return ResponseEntity.ok(reservationService.getOngoingReservations());
        } else {
            return ResponseEntity.ok(reservationService.getAllReservations());
        }
    }

    // Get all users for reservation creation
    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }

    // Search users by phone number
    @GetMapping("/users/search")
    public ResponseEntity<List<User>> searchUsersByPhone(@RequestParam String phone) {
        List<User> users = userRepository.findByPhoneNumberContaining(phone);
        return ResponseEntity.ok(users);
    }

    // Get specific user details
    @GetMapping("/users/{userId}")
    public ResponseEntity<User> getUserDetails(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(user);
    }

    // Get vehicle details
    @GetMapping("/vehicles/{vehicleId}")
    public ResponseEntity<Vehicle> getVehicleDetails(@PathVariable Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));
        return ResponseEntity.ok(vehicle);
    }

    // Get user's vehicles
    @GetMapping("/users/{userId}/vehicles")
    public ResponseEntity<List<Vehicle>> getUserVehicles(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Vehicle> vehicles = vehicleRepository.findByUserAndIsActiveTrue(user);
        return ResponseEntity.ok(vehicles);
    }

    // Create reservation for a client (admin-created reservation)
    @PostMapping("/reservations")
    public ResponseEntity<Map<String, Object>> createReservationForClient(
            @Valid @RequestBody CreateReservationDTO createReservationDTO,
            HttpSession session) {

        try {
            // Check if admin is authenticated
            Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
            String adminRole = (String) session.getAttribute("adminRole");
            String adminUsername = (String) session.getAttribute("adminUsername");
            
            if (isAdmin == null || !isAdmin || !"RESERVATION_MANAGER".equals(adminRole)) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "Admin not authenticated"));
            }

            // Set as admin-created reservation
            createReservationDTO.setAdminCreated(true);

            // Pass a special admin ID (0 or -1) since admins don't have user IDs
            Long adminId = -1L; // Special identifier for admin-created reservations

            ReservationDTO reservation = reservationService.createReservation(createReservationDTO, adminId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Reservation created successfully for client",
                    "reservation", reservation
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Confirm reservation (same as client but for admin)
    @PostMapping("/reservations/{reservationId}/confirm")
    public ResponseEntity<Map<String, Object>> confirmReservation(@PathVariable Long reservationId) {
        try {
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

    // Cancel reservation (admin can cancel any reservation)
    @PostMapping("/reservations/{reservationId}/cancel")
    public ResponseEntity<Map<String, Object>> cancelReservation(@PathVariable Long reservationId) {
        try {
            // For admin cancellation, use the reservation owner's ID
            ReservationDTO reservation = reservationService.getReservationById(reservationId);
            reservationService.cancelReservation(reservationId, reservation.getUserId());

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

    // Get reservation details
    @GetMapping("/reservations/{reservationId}")
    public ResponseEntity<ReservationDTO> getReservationDetails(@PathVariable Long reservationId) {
        try {
            ReservationDTO reservation = reservationService.getReservationById(reservationId);
            return ResponseEntity.ok(reservation);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Manual cleanup operations
    @PostMapping("/cleanup/expired-blocks")
    public ResponseEntity<Map<String, Object>> cleanupExpiredBlocks() {
        try {
            reservationService.cleanupExpiredBlocks();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Expired blocks cleaned up successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/cleanup/no-show-reservations")
    public ResponseEntity<Map<String, Object>> cleanupNoShowReservations() {
        try {
            reservationService.autoCancelNoShowReservations();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "No-show reservations processed successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // Get reservation statistics
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getReservationStatistics() {
        List<ReservationDTO> allReservations = reservationService.getAllReservations();
        List<ReservationDTO> todaysReservations = reservationService.getTodaysReservations();
        List<ReservationDTO> ongoingReservations = reservationService.getOngoingReservations();

        long completedToday = todaysReservations.stream()
                .filter(r -> r.getStatus().toString().equals("COMPLETED"))
                .count();

        Map<String, Object> stats = Map.of(
                "totalReservations", allReservations.size(),
                "todaysReservations", todaysReservations.size(),
                "ongoingReservations", ongoingReservations.size(),
                "completedToday", completedToday,
                "timestamp", LocalDateTime.now()
        );

        return ResponseEntity.ok(stats);
    }

    // Block/Unblock slots manually
    @PostMapping("/slots/{slotId}/block")
    public ResponseEntity<Map<String, Object>> blockSlot(@PathVariable Long slotId, HttpSession session) {
        // Check if admin is authenticated
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String adminRole = (String) session.getAttribute("adminRole");
        
        if (isAdmin == null || !isAdmin || !"RESERVATION_MANAGER".equals(adminRole)) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Admin not authenticated"));
        }

        // Use special admin ID for slot blocking
        Long adminId = -1L; // Special identifier for admin operations
        boolean success = reservationService.blockSlotTemporarily(slotId, adminId);

        return ResponseEntity.ok(Map.of(
                "success", success,
                "message", success ? "Slot blocked temporarily" : "Slot not available for blocking"
        ));
    }

    @PostMapping("/slots/{slotId}/unblock")
    public ResponseEntity<Map<String, Object>> unblockSlot(@PathVariable Long slotId) {
        try {
            ParkingSlot slot = parkingSlotRepository.findById(slotId)
                    .orElseThrow(() -> new RuntimeException("Slot not found"));

            slot.unblockSlot();
            parkingSlotRepository.save(slot);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Slot unblocked successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    // ===== RESERVATION PDF DOWNLOAD ENDPOINTS =====

    private boolean isReservationManager(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        String adminRole = (String) session.getAttribute("adminRole");
        return isAdmin != null && isAdmin && "RESERVATION_MANAGER".equals(adminRole);
    }

    @GetMapping("/pdf/reservation/{id}")
    public ResponseEntity<byte[]> downloadReservationPdf(@PathVariable Long id, HttpSession session) {
        if (!isReservationManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = reservationPdfService.generateSingleReservationPdf(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Reservation_" + id + "_Details.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Reservation PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/pdf/daily")
    public ResponseEntity<byte[]> downloadDailyReservationsPdf(HttpSession session) {
        if (!isReservationManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = reservationPdfService.generateDailyReservationsPdf();
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Daily_Reservations_" + date + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Daily Reservation PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/pdf/weekly")
    public ResponseEntity<byte[]> downloadWeeklyReservationsPdf(HttpSession session) {
        if (!isReservationManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = reservationPdfService.generateWeeklyReservationsPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Weekly_Reservations_Report.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Weekly Reservation PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/pdf/monthly")
    public ResponseEntity<byte[]> downloadMonthlyReservationsPdf(HttpSession session) {
        if (!isReservationManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = reservationPdfService.generateMonthlyReservationsPdf();
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Monthly_Reservations_" + month + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Monthly Reservation PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/pdf/custom")
    public ResponseEntity<byte[]> downloadCustomDateRangeReservationsPdf(
            @RequestParam String startDate,
            @RequestParam String endDate,
            HttpSession session) {
        if (!isReservationManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
            LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
            byte[] pdfBytes = reservationPdfService.generateCustomDateRangeReservationsPdf(start, end);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "SpotOn_Reservations_" + startDate + "_to_" + endDate + ".pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Custom Reservation PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/pdf/all")
    public ResponseEntity<byte[]> downloadAllReservationsPdf(HttpSession session) {
        if (!isReservationManager(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            byte[] pdfBytes = reservationPdfService.generateAllReservationsPdf();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "SpotOn_Complete_Reservation_History.pdf");
            headers.setContentLength(pdfBytes.length);
            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("All Reservations PDF Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
