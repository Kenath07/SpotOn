package com.SpotOn.service;

import com.SpotOn.dto.CreateReservationDTO;
import com.SpotOn.dto.ReservationDTO;
import com.SpotOn.model.*;
import com.SpotOn.model.Reservation.ReservationStatus;
import com.SpotOn.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ParkingSlotRepository parkingSlotRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LotPricingRepository lotPricingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    // Create a new reservation
    public ReservationDTO createReservation(CreateReservationDTO createReservationDTO, Long currentUserId) {
        try {
            // Validate slot availability
            ParkingSlot slot = parkingSlotRepository.findById(createReservationDTO.getParkingSlotId())
                    .orElseThrow(() -> new RuntimeException("Parking slot not found"));

            // Use user-aware availability check - allows the current user to proceed if
            // they blocked it
            if (!slot.isAvailableForReservation(currentUserId)) {
                throw new RuntimeException("Parking slot is not available for reservation");
            }

            // Check for conflicting reservations
            List<Reservation> conflicts = reservationRepository.findConflictingReservations(
                    slot.getId(),
                    createReservationDTO.getStartTime(),
                    createReservationDTO.getEndTime());

            if (!conflicts.isEmpty()) {
                throw new RuntimeException("Slot is already reserved for the specified time period");
            }

            // Get user (either current user or client user for admin-created reservations)
            Long targetUserId = createReservationDTO.isAdminCreated()
                    ? createReservationDTO.getClientUserId()
                    : currentUserId;

            User user = userRepository.findById(targetUserId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Validate vehicle ownership
            Vehicle vehicle = vehicleRepository.findById(createReservationDTO.getVehicleId())
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            if (!vehicle.getUser().getId().equals(targetUserId)) {
                throw new RuntimeException("Vehicle does not belong to the user");
            }

            // Get pricing for the lot
            boolean isVip = slot.getSlotSection() == ParkingSlot.SlotSection.VIP;
            LotPricing pricing = lotPricingRepository.findActivePricingByLotAndSection(
                    slot.getParkingLot().getId(), isVip)
                    .orElseThrow(() -> new RuntimeException("Pricing not found for this parking lot"));

            // If slot is not already blocked by this user, block it temporarily
            if (slot.getIsBlocked() == null || !slot.getIsBlocked()
                    || !currentUserId.equals(slot.getBlockedByUserId())) {
                slot.blockSlot(currentUserId, 5);
                parkingSlotRepository.save(slot);
            }

            // Create reservation
            Reservation reservation = new Reservation(user, slot, vehicle,
                    createReservationDTO.getStartTime(), pricing.getHourlyRate(), isVip);

            reservation.setEndTime(createReservationDTO.getEndTime());
            reservation.setNotes(createReservationDTO.getNotes());
            reservation.setCreatedByAdmin(createReservationDTO.isAdminCreated());
            if (createReservationDTO.isAdminCreated()) {
                reservation.setAdminUserId(currentUserId);
            }

            // Generate unique codes
            String reservationCode = generateReservationCode();
            reservation.setReservationCode(reservationCode);

            // Generate QR code before saving (method will handle null ID gracefully)
            String qrCode = generateQRCode(reservation);
            reservation.setQrCode(qrCode);

            // Calculate estimated cost
            if (createReservationDTO.getEndTime() != null) {
                reservation.setEstimatedCost(reservation.calculateEstimatedCost(createReservationDTO.getEndTime()));
            }

            // Set status to confirmed
            reservation.setStatus(ReservationStatus.CONFIRMED);

            // Save reservation with QR code
            reservation = reservationRepository.save(reservation);

            // Update slot status
            slot.unblockSlot(); // Remove temporary block
            slot.setSlotStatus(ParkingSlot.SlotStatus.RESERVED); // Set to reserved
            parkingSlotRepository.save(slot);

            System.out.println("Created reservation with QR code: " + qrCode);
            System.out.println("Reservation ID: " + reservation.getId());
            return convertToDTO(reservation);

        } catch (Exception e) {
            System.err.println("Error creating reservation: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    // Block slot temporarily during reservation process
    public boolean blockSlotTemporarily(Long slotId, Long userId) {
        try {
            // First clean up any expired blocks
            cleanupExpiredBlocks();

            Optional<ParkingSlot> slotOpt = parkingSlotRepository.findById(slotId);
            if (slotOpt.isPresent()) {
                ParkingSlot slot = slotOpt.get();
                if (slot.isAvailableForReservation()) {
                    slot.blockSlot(userId, 5); // 5-minute block
                    parkingSlotRepository.save(slot);
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            // Log the error but don't let blocking failures prevent the flow
            System.err.println("Error blocking slot " + slotId + ": " + e.getMessage());
            return false;
        }
    }

    // Clean up expired slot blocks
    @Async
    public void cleanupExpiredBlocks() {
        try {
            LocalDateTime now = LocalDateTime.now();

            // Try both methods to ensure we catch all expired blocks
            List<ParkingSlot> expiredBlocks1 = parkingSlotRepository.findByIsBlockedTrueAndBlockedUntilBefore(now);
            List<ParkingSlot> expiredBlocks2 = parkingSlotRepository.findBySlotStatusAndBlockedUntilBefore(
                    ParkingSlot.SlotStatus.BLOCKED, now);

            // Combine and deduplicate
            Set<Long> processedIds = new HashSet<>();
            List<ParkingSlot> allExpiredBlocks = new ArrayList<>();

            for (ParkingSlot slot : expiredBlocks1) {
                if (!processedIds.contains(slot.getId())) {
                    allExpiredBlocks.add(slot);
                    processedIds.add(slot.getId());
                }
            }

            for (ParkingSlot slot : expiredBlocks2) {
                if (!processedIds.contains(slot.getId())) {
                    allExpiredBlocks.add(slot);
                    processedIds.add(slot.getId());
                }
            }

            for (ParkingSlot slot : allExpiredBlocks) {
                System.out.println("Unblocking expired slot: " + slot.getId() +
                        " (was blocked until: " + slot.getBlockedUntil() +
                        ", current time: " + now + ")");
                slot.unblockSlot();
                parkingSlotRepository.save(slot);
            }

            if (!allExpiredBlocks.isEmpty()) {
                System.out.println("Cleaned up " + allExpiredBlocks.size() + " expired slot blocks at: " + now);
            } else {
                System.out.println("No expired blocks found at: " + now);
            }
        } catch (Exception e) {
            System.err.println("Error cleaning up expired blocks: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Confirm reservation and update slot status
    public ReservationDTO confirmReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Reservation not found"));

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new RuntimeException("Only pending reservations can be confirmed");
        }

        // Update slot status to reserved
        ParkingSlot slot = reservation.getParkingSlot();
        slot.unblockSlot(); // Remove temporary block
        slot.setSlotStatus(ParkingSlot.SlotStatus.RESERVED);
        parkingSlotRepository.save(slot);

        // Update reservation status
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation = reservationRepository.save(reservation);

        return convertToDTO(reservation);
    }

    // Cancel reservation
    public void cancelReservation(Long reservationId, Long userId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Reservation not found"));

        // Check if user can cancel this reservation
        if (!reservation.getUser().getId().equals(userId) && !reservation.isCreatedByAdmin()) {
            throw new RuntimeException("You can only cancel your own reservations");
        }

        if (!reservation.isCancellable()) {
            throw new RuntimeException("This reservation cannot be cancelled");
        }

        // Update reservation status
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservationRepository.save(reservation);

        // Make slot available again
        ParkingSlot slot = reservation.getParkingSlot();
        slot.setSlotStatus(ParkingSlot.SlotStatus.AVAILABLE);
        parkingSlotRepository.save(slot);
    }

    // Update/Edit reservation (reschedule before QR scan)
    public ReservationDTO updateReservation(Long reservationId, com.SpotOn.dto.UpdateReservationDTO updateDTO,
            Long userId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Reservation not found"));

        // Check if user owns this reservation
        if (!reservation.getUser().getId().equals(userId)) {
            throw new RuntimeException("You can only edit your own reservations");
        }

        // Only allow updates for PENDING or CONFIRMED reservations (before QR scan)
        if (reservation.getStatus() != ReservationStatus.PENDING &&
                reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new RuntimeException("Reservation cannot be edited after it has started or been completed");
        }

        // Validate vehicle ownership if changing vehicle
        if (!updateDTO.getVehicleId().equals(reservation.getVehicle().getId())) {
            Vehicle newVehicle = vehicleRepository.findById(updateDTO.getVehicleId())
                    .orElseThrow(() -> new RuntimeException("Vehicle not found"));

            if (!newVehicle.getUser().getId().equals(userId)) {
                throw new RuntimeException("Vehicle does not belong to you");
            }

            reservation.setVehicle(newVehicle);
        }

        // Check if time is being changed
        boolean timeChanged = !updateDTO.getStartTime().equals(reservation.getStartTime()) ||
                (updateDTO.getEndTime() != null && !updateDTO.getEndTime().equals(reservation.getEndTime()));

        if (timeChanged) {
            // Validate new time doesn't conflict with other reservations for the same slot
            List<Reservation> conflicts = reservationRepository.findConflictingReservations(
                    reservation.getParkingSlot().getId(),
                    updateDTO.getStartTime(),
                    updateDTO.getEndTime());

            // Remove current reservation from conflicts
            conflicts = conflicts.stream()
                    .filter(r -> !r.getId().equals(reservationId))
                    .collect(Collectors.toList());

            if (!conflicts.isEmpty()) {
                throw new RuntimeException("The selected time slot conflicts with another reservation");
            }

            // Update times
            reservation.setStartTime(updateDTO.getStartTime());
            reservation.setEndTime(updateDTO.getEndTime());

            // Recalculate estimated cost
            if (updateDTO.getEndTime() != null) {
                BigDecimal newEstimatedCost = reservation.calculateEstimatedCost(updateDTO.getEndTime());
                reservation.setEstimatedCost(newEstimatedCost);
            }
        }

        // Update notes if provided
        if (updateDTO.getNotes() != null) {
            reservation.setNotes(updateDTO.getNotes());
        }

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    // Start reservation via QR scan
    public ReservationDTO startReservation(String qrCode, LocalDateTime startTime) {
        Reservation reservation = reservationRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new RuntimeException("Invalid QR code"));

        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new RuntimeException("Reservation is not in confirmed status");
        }

        // Update reservation
        reservation.setActualStartTime(startTime);
        reservation.setStatus(ReservationStatus.IN_PROGRESS);

        // Update slot status
        ParkingSlot slot = reservation.getParkingSlot();
        slot.setSlotStatus(ParkingSlot.SlotStatus.OCCUPIED);
        parkingSlotRepository.save(slot);

        reservation = reservationRepository.save(reservation);
        return convertToDTO(reservation);
    }

    // End reservation via QR scan
    public ReservationDTO endReservation(String qrCode, LocalDateTime endTime) {
        Reservation reservation = reservationRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new RuntimeException("Invalid QR code"));

        if (reservation.getStatus() != ReservationStatus.IN_PROGRESS) {
            throw new RuntimeException("Reservation is not in progress");
        }

        // Calculate final cost
        reservation.setActualEndTime(endTime);
        BigDecimal finalCost = reservation.calculateFinalCost();
        reservation.setFinalCost(finalCost);
        reservation.setStatus(ReservationStatus.COMPLETED);

        // Make slot available
        ParkingSlot slot = reservation.getParkingSlot();
        slot.setSlotStatus(ParkingSlot.SlotStatus.AVAILABLE);
        parkingSlotRepository.save(slot);

        reservation = reservationRepository.save(reservation);

        // Automatically create a PENDING payment when session ends
        if (!paymentRepository.existsByReservationId(reservation.getId())) {
            try {
                Payment pendingPayment = new Payment(
                        reservation,
                        reservation.getUser(),
                        finalCost,
                        Payment.PaymentMethod.CREDIT_CARD);
                pendingPayment.setPaymentStatus(Payment.PaymentStatus.PENDING);
                paymentRepository.save(pendingPayment);
                System.out.println("Auto-created PENDING payment for reservation: " + reservation.getId()
                        + ", Amount: " + finalCost);
            } catch (Exception e) {
                System.err.println("Failed to auto-create payment for reservation "
                        + reservation.getId() + ": " + e.getMessage());
            }
        }

        return convertToDTO(reservation);
    }

    // Auto-cancel no-show reservations
    @Async
    public void autoCancelNoShowReservations() {
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(30);
        List<Reservation> noShowReservations = reservationRepository.findReservationsForAutoCancellation(cutoffTime);

        for (Reservation reservation : noShowReservations) {
            reservation.setStatus(ReservationStatus.NO_SHOW);

            // Make slot available
            ParkingSlot slot = reservation.getParkingSlot();
            slot.setSlotStatus(ParkingSlot.SlotStatus.AVAILABLE);
            parkingSlotRepository.save(slot);
        }

        if (!noShowReservations.isEmpty()) {
            reservationRepository.saveAll(noShowReservations);
        }
    }

    // Auto-complete expired reservations and free up slots
    @Async
    public void autoCompleteExpiredReservations() {
        try {
            LocalDateTime now = LocalDateTime.now();

            // Find confirmed reservations that have passed their end time
            List<Reservation> expiredReservations = reservationRepository.findByStatusAndEndTimeBefore(
                    ReservationStatus.CONFIRMED, now);

            for (Reservation reservation : expiredReservations) {
                // Only auto-complete if not already started
                if (reservation.getActualStartTime() == null) {
                    reservation.setStatus(ReservationStatus.COMPLETED);
                    reservation.setActualEndTime(now);
                    reservation.setFinalCost(reservation.getEstimatedCost());

                    // Make slot available again
                    ParkingSlot slot = reservation.getParkingSlot();
                    slot.setSlotStatus(ParkingSlot.SlotStatus.AVAILABLE);
                    parkingSlotRepository.save(slot);

                    System.out.println("Auto-completed expired reservation: " + reservation.getId());
                }
            }

            if (!expiredReservations.isEmpty()) {
                reservationRepository.saveAll(expiredReservations);
                System.out.println("Auto-completed " + expiredReservations.size() + " expired reservations");
            }

        } catch (Exception e) {
            System.err.println("Error auto-completing expired reservations: " + e.getMessage());
        }
    }

    // Get user's reservations
    public List<ReservationDTO> getUserReservations(Long userId) {
        List<Reservation> reservations = reservationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return reservations.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    // Get active reservations by user
    public List<ReservationDTO> getActiveUserReservations(Long userId) {
        List<Reservation> reservations = reservationRepository.findActiveReservationsByUserId(userId);
        return reservations.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    // Get reservation by ID
    public ReservationDTO getReservationById(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Reservation not found"));
        return convertToDTO(reservation);
    }

    // Get reservation entity by ID (for internal use)
    public Reservation getReservationEntityById(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Reservation not found"));
    }

    // Get reservation by QR code
    public ReservationDTO getReservationByQRCode(String qrCode) {
        Reservation reservation = reservationRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new RuntimeException("Reservation not found"));
        return convertToDTO(reservation);
    }

    // Admin methods
    public List<ReservationDTO> getAllReservations() {
        List<Reservation> reservations = reservationRepository.findAll();
        return reservations.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    public List<ReservationDTO> getTodaysReservations() {
        List<Reservation> reservations = reservationRepository.findTodaysReservations(LocalDateTime.now());
        return reservations.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    public List<ReservationDTO> getOngoingReservations() {
        List<Reservation> reservations = reservationRepository.findOngoingReservations();
        return reservations.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    // Helper methods
    private String generateReservationCode() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        String randomPart = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "RES-" + timestamp + "-" + randomPart;
    }

    private String generateQRCode(Reservation reservation) {
        // Generate a unique QR code that includes reservation info
        String reservationCode = reservation.getReservationCode();
        if (reservationCode == null) {
            // If no reservation code yet, generate a temporary one
            reservationCode = "TEMP-" + System.currentTimeMillis();
        }

        Long reservationId = reservation.getId();
        if (reservationId == null) {
            // If not persisted yet, use current timestamp
            reservationId = System.currentTimeMillis();
        }

        String qrData = String.format("SpotOn-%s-%d-%s",
                reservationCode,
                reservationId,
                UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        System.out.println("Generated QR code: " + qrData);
        return qrData;
    }

    @Transactional
    public void manuallyUnblockExpiredSlots() {
        try {
            LocalDateTime now = LocalDateTime.now();
            System.out.println("Manual cleanup started at: " + now);

            // Find all blocked slots that should be unblocked
            List<ParkingSlot> blockedSlots = parkingSlotRepository.findBySlotStatus(ParkingSlot.SlotStatus.BLOCKED);

            int unblocked = 0;
            for (ParkingSlot slot : blockedSlots) {
                if (slot.getBlockedUntil() != null && now.isAfter(slot.getBlockedUntil())) {
                    System.out.println("Manually unblocking slot " + slot.getId() +
                            " (blocked until: " + slot.getBlockedUntil() +
                            ", current time: " + now + ")");
                    slot.unblockSlot();
                    parkingSlotRepository.save(slot);
                    unblocked++;
                }
            }

            System.out.println("Manual cleanup completed. Unblocked " + unblocked + " slots.");
        } catch (Exception e) {
            System.err.println("Error in manual cleanup: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Transactional
    public void handleReservationsForDeletedLot(Long lotId, String reason) {
        // Find all reservations for slots in this parking lot
        List<Reservation> reservations = reservationRepository.findAll().stream()
                .filter(reservation -> reservation.getParkingSlot() != null &&
                        reservation.getParkingSlot().getParkingLot() != null &&
                        reservation.getParkingSlot().getParkingLot().getId().equals(lotId))
                .collect(Collectors.toList());

        System.out.println("Found " + reservations.size() + " reservations for parking lot " + lotId);

        // Update reservations to preserve user history instead of deleting
        for (Reservation reservation : reservations) {
            switch (reservation.getStatus()) {
                case PENDING:
                case CONFIRMED:
                    // Cancel future reservations and update status
                    reservation.setStatus(ReservationStatus.LOCATION_UNAVAILABLE);
                    reservation.setNotes((reservation.getNotes() != null ? reservation.getNotes() + " " : "") +
                            "[Location removed: " + reason + " - Cancelled on "
                            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "]");
                    break;
                case IN_PROGRESS:
                    // End current sessions
                    reservation.setActualEndTime(LocalDateTime.now());
                    reservation.setStatus(ReservationStatus.LOCATION_UNAVAILABLE);
                    reservation.setNotes((reservation.getNotes() != null ? reservation.getNotes() + " " : "") +
                            "[Location removed: " + reason + " - Session ended on "
                            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "]");
                    break;
                case COMPLETED:
                case CANCELLED:
                case NO_SHOW:
                case LOCATION_UNAVAILABLE:
                    // Keep historical records as is, just add a note
                    reservation.setNotes((reservation.getNotes() != null ? reservation.getNotes() + " " : "") +
                            "[Historical record - Location was removed: " + reason + "]");
                    break;
            }

            System.out.println("Updated reservation " + reservation.getId() +
                    " (status: " + reservation.getStatus() +
                    ") due to parking lot deletion - preserving user history");
            reservationRepository.save(reservation);
        }

        System.out.println(
                "Successfully preserved " + reservations.size() + " reservation records for parking lot " + lotId);
    }

    @Transactional
    public void handleReservationsForDeletedSlot(Long slotId, String reason) {
        // Find all reservations for this specific slot
        List<Reservation> reservations = reservationRepository.findByParkingSlotIdOrderByStartTimeDesc(slotId);

        System.out.println("Found " + reservations.size() + " reservations for parking slot " + slotId);

        // Update reservations to preserve user history instead of deleting
        for (Reservation reservation : reservations) {
            switch (reservation.getStatus()) {
                case PENDING:
                case CONFIRMED:
                    // Cancel future reservations and update status
                    reservation.setStatus(ReservationStatus.LOCATION_UNAVAILABLE);
                    reservation.setNotes((reservation.getNotes() != null ? reservation.getNotes() + " " : "") +
                            "[Slot removed: " + reason + " - Cancelled on "
                            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "]");
                    break;
                case IN_PROGRESS:
                    // End current sessions
                    reservation.setActualEndTime(LocalDateTime.now());
                    reservation.setStatus(ReservationStatus.LOCATION_UNAVAILABLE);
                    reservation.setNotes((reservation.getNotes() != null ? reservation.getNotes() + " " : "") +
                            "[Slot removed: " + reason + " - Session ended on "
                            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "]");
                    break;
                case COMPLETED:
                case CANCELLED:
                case NO_SHOW:
                case LOCATION_UNAVAILABLE:
                    // Keep historical records as is, just add a note
                    reservation.setNotes((reservation.getNotes() != null ? reservation.getNotes() + " " : "") +
                            "[Historical record - Slot was removed: " + reason + "]");
                    break;
            }

            System.out.println("Updated reservation " + reservation.getId() +
                    " (status: " + reservation.getStatus() +
                    ") due to parking slot deletion - preserving user history");
            reservationRepository.save(reservation);
        }

        System.out.println(
                "Successfully preserved " + reservations.size() + " reservation records for parking slot " + slotId);
    }

    private ReservationDTO convertToDTO(Reservation reservation) {
        ReservationDTO dto = new ReservationDTO();
        dto.setId(reservation.getId());
        dto.setUserId(reservation.getUser().getId());
        dto.setUserName(reservation.getUser().getFullName());
        dto.setUserPhone(reservation.getUser().getPhoneNumber());

        // Handle deleted parking slots/lots gracefully
        if (reservation.getParkingSlot() != null) {
            dto.setParkingSlotId(reservation.getParkingSlot().getId());

            // Check if slot is soft deleted
            boolean slotDeleted = reservation.getParkingSlot().getIsDeleted() != null &&
                    reservation.getParkingSlot().getIsDeleted();

            if (slotDeleted) {
                dto.setSlotNumber("[REMOVED] " + reservation.getParkingSlot().getSlotNumber());
            } else {
                dto.setSlotNumber(reservation.getParkingSlot().getSlotNumber());
            }

            // Handle parking lot information
            if (reservation.getParkingSlot().getParkingLot() != null) {
                ParkingLot lot = reservation.getParkingSlot().getParkingLot();
                boolean lotDeleted = lot.getIsDeleted() != null && lot.getIsDeleted();

                if (lotDeleted) {
                    dto.setSlotLocation("[LOCATION REMOVED] " + lot.getLocation() + " - " + lot.getFloorLevel());
                } else {
                    dto.setSlotLocation(lot.getLocation() + " - " + lot.getFloorLevel());
                }
            } else {
                dto.setSlotLocation("[Location information unavailable]");
            }
        } else {
            dto.setParkingSlotId(null);
            dto.setSlotNumber("[Slot information unavailable]");
            dto.setSlotLocation("[Location information unavailable]");
        }

        dto.setVehicleId(reservation.getVehicle().getId());
        dto.setVehicleLicensePlate(reservation.getVehicle().getLicensePlate());
        dto.setVehicleBrand(reservation.getVehicle().getBrand());
        dto.setVehicleModel(reservation.getVehicle().getModel());
        dto.setReservationCode(reservation.getReservationCode());

        // Ensure QR code is always present
        String qrCode = reservation.getQrCode();
        if (qrCode == null || qrCode.trim().isEmpty()) {
            qrCode = generateQRCode(reservation);
            reservation.setQrCode(qrCode);
            reservationRepository.save(reservation);
        }
        dto.setQrCode(qrCode);

        dto.setStatus(reservation.getStatus());
        dto.setStartTime(reservation.getStartTime());
        dto.setEndTime(reservation.getEndTime());
        dto.setActualStartTime(reservation.getActualStartTime());
        dto.setActualEndTime(reservation.getActualEndTime());
        dto.setEstimatedCost(reservation.getEstimatedCost());
        dto.setFinalCost(reservation.getFinalCost());
        dto.setHourlyRate(reservation.getHourlyRate());
        dto.setVipSection(reservation.isVipSection());
        dto.setNotes(reservation.getNotes());
        dto.setCreatedByAdmin(reservation.isCreatedByAdmin());
        dto.setAdminUserId(reservation.getAdminUserId());
        dto.setCreatedAt(reservation.getCreatedAt());
        dto.setUpdatedAt(reservation.getUpdatedAt());

        // Set payment status
        Optional<Payment> paymentOpt = paymentRepository.findByReservationId(reservation.getId());
        if (paymentOpt.isPresent()) {
            dto.setPaymentStatus(paymentOpt.get().getPaymentStatus().toString());
        } else {
            dto.setPaymentStatus(null);
        }

        return dto;
    }
}
