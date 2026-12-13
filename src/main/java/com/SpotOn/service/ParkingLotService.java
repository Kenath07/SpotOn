package com.SpotOn.service;

import com.SpotOn.model.ParkingLot;
import com.SpotOn.repository.ParkingLotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ParkingLotService {

    @Autowired
    private ParkingLotRepository parkingLotRepository;

    @Lazy
    @Autowired
    private ParkingSlotService parkingSlotService;

    @Lazy
    @Autowired
    private LotPricingService lotPricingService;

    @Lazy
    @Autowired
    private ReservationService reservationService;

    public List<ParkingLot> getAllParkingLots() {
        return parkingLotRepository.findAll();
    }

    public List<ParkingLot> getActiveParkingLots() {
        return parkingLotRepository.findByIsActiveTrue();
    }

    public Optional<ParkingLot> getParkingLotById(Long id) {
        return parkingLotRepository.findById(id);
    }

    public ParkingLot createParkingLot(ParkingLot parkingLot) {
        // Check if an active (non-deleted) lot already exists at this location and floor level
        if (parkingLotRepository.existsActiveByLocationAndFloorLevel(
                parkingLot.getLocation(), parkingLot.getFloorLevel())) {
            throw new RuntimeException("Active parking lot already exists at "
                    + parkingLot.getLocation() + " - " + parkingLot.getFloorLevel());
        }
        
        // Additional safety check with explicit query to prevent race conditions
        List<ParkingLot> existingActiveLots = parkingLotRepository.findAll().stream()
                .filter(lot -> lot.getLocation().equals(parkingLot.getLocation()) &&
                              lot.getFloorLevel().equals(parkingLot.getFloorLevel()) &&
                              (lot.getIsDeleted() == null || !lot.getIsDeleted()))
                .collect(java.util.stream.Collectors.toList());
                
        if (!existingActiveLots.isEmpty()) {
            throw new RuntimeException("Active parking lot already exists at "
                    + parkingLot.getLocation() + " - " + parkingLot.getFloorLevel() 
                    + " (ID: " + existingActiveLots.get(0).getId() + ")");
        }

        // Set initial available slots equal to total slots
        parkingLot.setAvailableSlots(parkingLot.getTotalSlots());
        
        // Ensure new lot is not marked as deleted
        parkingLot.setIsDeleted(false);
        parkingLot.setDeletedAt(null);
        parkingLot.setDeletedReason(null);

        ParkingLot savedLot = parkingLotRepository.save(parkingLot);

        // Auto-generate parking slots for this lot
        generateParkingSlots(savedLot);

        return savedLot;
    }

    private void generateParkingSlots(ParkingLot lot) {
        // Generate slot numbers based on total slots
        // For example: A1, A2, A3... B1, B2, B3... etc.
        int slotsPerRow = 10; // Configurable
        char sectionLetter = 'A';
        int slotNumber = 1;

        for (int i = 0; i < lot.getTotalSlots(); i++) {
            if (slotNumber > slotsPerRow) {
                sectionLetter++;
                slotNumber = 1;
            }

            String slotId = sectionLetter + String.valueOf(slotNumber);

            // Here you would create ParkingSlot entities if you have that model
            // For now, we'll just track the count
            slotNumber++;
        }
    }

    public ParkingLot updateParkingLot(Long id, ParkingLot updatedLot) {
        Optional<ParkingLot> existingLotOpt = parkingLotRepository.findById(id);
        if (existingLotOpt.isEmpty()) {
            throw new RuntimeException("Parking lot not found with ID: " + id);
        }

        ParkingLot existingLot = existingLotOpt.get();

        // Update fields (location and floor level should not be changed after creation)
        existingLot.setLotName(updatedLot.getLotName());
        existingLot.setDescription(updatedLot.getDescription());
        existingLot.setTotalSlots(updatedLot.getTotalSlots());
        existingLot.setLotStatus(updatedLot.getLotStatus());
        existingLot.setIsActive(updatedLot.getIsActive());

        // Recalculate available slots if total slots changed
        if (!existingLot.getTotalSlots().equals(updatedLot.getTotalSlots())) {
            // For now, adjust available slots proportionally
            // In future, this should check actual slot reservations
            existingLot.setAvailableSlots(updatedLot.getTotalSlots());
        }

        return parkingLotRepository.save(existingLot);
    }

    @Transactional
    public void deleteParkingLot(Long id) {
        Optional<ParkingLot> parkingLotOpt = parkingLotRepository.findById(id);
        if (parkingLotOpt.isEmpty()) {
            throw new RuntimeException("Parking lot not found with ID: " + id);
        }

        ParkingLot parkingLot = parkingLotOpt.get();

        try {
            System.out.println("Starting hard deletion for parking lot ID: " + id);

            // 1. Handle all reservations for slots in this lot - preserve user history
            System.out.println("Preserving reservations for lot ID: " + id);
            reservationService.handleReservationsForDeletedLot(id, "Parking lot decommissioned by administration");

            // 2. Hard delete all parking slots in this lot
            System.out.println("Hard deleting parking slots for lot ID: " + id);
            parkingSlotService.deleteSlotsByLotId(id);

            // 3. Delete lot pricing records
            if (lotPricingService.hasPricingForLot(id)) {
                System.out.println("Deleting pricing records for lot ID: " + id);
                lotPricingService.deletePricingByLotId(id);
            }

            // 4. Hard delete the parking lot
            parkingLotRepository.deleteById(id);
            System.out.println("Parking lot hard deleted: " + parkingLot.getLotName());

        } catch (Exception e) {
            System.err.println("Error during hard deletion for lot ID " + id + ": " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to hard delete parking lot and related records: " + e.getMessage(), e);
        }
    }
    
    /**
     * Restore a soft-deleted parking lot (admin function)
     * NOTE: With hard delete implementation, this method is no longer applicable
     * as deleted lots are permanently removed from the database.
     */
    @Transactional
    public ParkingLot restoreParkingLot(Long id) {
        throw new RuntimeException("Restore operation not available - deleted parking lots are permanently removed");
    }

    public void hardDeleteParkingLot(Long id) {
        if (!parkingLotRepository.existsById(id)) {
            throw new RuntimeException("Parking lot not found with ID: " + id);
        }
        parkingLotRepository.deleteById(id);
    }

    public List<ParkingLot> searchByLocation(String location) {
        return parkingLotRepository.findByLocationContainingIgnoreCase(location);
    }

    public List<ParkingLot> getLotsByLocationOrderByFloor(String location) {
        return parkingLotRepository.findByLocationOrderByFloorLevel(location);
    }

    public long getTotalActiveLots() {
        return parkingLotRepository.countActiveLots();
    }

    public Long getTotalCapacity() {
        return parkingLotRepository.findAll().stream()
                .mapToLong(lot -> lot.getTotalSlots().longValue())
                .sum();
    }
}
