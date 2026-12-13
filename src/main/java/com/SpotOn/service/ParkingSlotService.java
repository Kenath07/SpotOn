package com.SpotOn.service;

import com.SpotOn.model.ParkingLot;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.model.ParkingSlot.SlotStatus;
import com.SpotOn.repository.ParkingSlotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ParkingSlotService {

    @Autowired
    private ParkingSlotRepository parkingSlotRepository;

    @Lazy
    @Autowired
    private ParkingLotService parkingLotService;
    
    @Lazy
    @Autowired
    private ReservationService reservationService;

    public List<ParkingSlot> getAllSlots() {
        return parkingSlotRepository.findAll();
    }

    public List<ParkingSlot> getSlotsByLotId(Long lotId) {
        try {
            System.out.println("SERVICE: getSlotsByLotId() called with lotId: " + lotId);

            if (lotId == null) {
                System.err.println("SERVICE: lotId is null");
                return List.of();
            }

            System.out.println("SERVICE: Calling repository.findByParkingLotId(" + lotId + ")");
            List<ParkingSlot> slots = parkingSlotRepository.findByParkingLotId(lotId);

            System.out.println("SERVICE: Repository returned " + (slots != null ? slots.size() : "null") + " slots");

            if (slots != null && !slots.isEmpty()) {
                System.out.println("SERVICE: First slot details - ID: " + slots.get(0).getId()
                        + ", Number: " + slots.get(0).getSlotNumber()
                        + ", Section: " + slots.get(0).getSlotSection());
            }

            return slots != null ? slots : List.of();

        } catch (Exception e) {
            System.err.println("SERVICE: Error in getSlotsByLotId: " + e.getMessage());
            e.printStackTrace();
            return List.of();
        }
    }

    public Optional<ParkingSlot> getSlotById(Long slotId) {
        return parkingSlotRepository.findById(slotId);
    }

    /**
     * Automatically generate slots for a specific section in a parking lot This
     * is the main automation feature you requested
     */
    public List<ParkingSlot> generateSlotsForSection(Long lotId, SlotSection section, int numberOfSlots, int slotsPerRow) {
        // Validate lot exists
        ParkingLot lot = parkingLotService.getParkingLotById(lotId)
                .orElseThrow(() -> new RuntimeException("Parking lot not found"));

        // Check capacity constraint
        long existingSlots = parkingSlotRepository.countByParkingLotId(lotId);
        if (existingSlots + numberOfSlots > lot.getTotalSlots()) {
            throw new RuntimeException(
                    "Cannot generate " + numberOfSlots + " slots. "
                    + "Lot capacity: " + lot.getTotalSlots() + ", "
                    + "Existing slots: " + existingSlots + ", "
                    + "Available capacity: " + (lot.getTotalSlots() - existingSlots)
            );
        }

        // Allow regenerating sections - remove the section check
        // This allows editing/replacing existing sections
        List<ParkingSlot> generatedSlots = new ArrayList<>();
        
        
        // Calculate rows and columns
        int totalRows = (int) Math.ceil((double) numberOfSlots / slotsPerRow);
        int currentSlotNumber = 1;

        System.out.println("Generating " + numberOfSlots + " slots for " + section.getDisplayName()
                + " in " + totalRows + " rows with " + slotsPerRow + " slots per row");

        for (int row = 1; row <= totalRows; row++) {
            for (int col = 1; col <= slotsPerRow && currentSlotNumber <= numberOfSlots; col++) {
                // Generate unique slot number with lot ID: L1-VIP-R1-C1, L2-VIP-R1-C1, etc.
                String slotNumber = generateSlotNumberWithLot(lotId, section, row, col);

                // Check if slot already exists for this lot and update it, or create new
                Optional<ParkingSlot> existingSlot = parkingSlotRepository.findBySlotNumber(slotNumber);
                ParkingSlot slot;

                if (existingSlot.isPresent()) {
                    // Update existing slot
                    slot = existingSlot.get();
                    slot.setSlotSection(section);
                    slot.setRowNumber(row);
                    slot.setColumnNumber(col);
                    slot.setSlotStatus(SlotStatus.AVAILABLE);
                    slot.setIsActive(true);
                } else {
                    // Create new slot
                    slot = new ParkingSlot(lot, slotNumber, section, row, col);
                    slot.setSlotStatus(SlotStatus.AVAILABLE);
                    slot.setIsActive(true);
                }

                parkingSlotRepository.save(slot);
                generatedSlots.add(slot);
                currentSlotNumber++;
            }
        }

        System.out.println("Successfully generated " + generatedSlots.size() + " slots for " + section.getDisplayName());
        return generatedSlots;
    }

    /**
     * Generate unique slot number with lot ID prefix Format: L1-VIP-R1-C1,
     * L2-A-R1-C1, L3-B-R1-C1
     */
    private String generateSlotNumberWithLot(Long lotId, SlotSection section, int row, int col) {
        return String.format("L%d-%s-R%d-C%d", lotId, section.getPrefix(), row, col);
    }

    /**
     * Replace/regenerate slots for a specific section
     */
    @Transactional
    public List<ParkingSlot> replaceSlotSection(Long lotId, SlotSection section, int numberOfSlots, int slotsPerRow) {
        // First get existing slots in this section for this lot
        List<ParkingSlot> existingSectionSlots = parkingSlotRepository.findByParkingLotIdAndSlotSection(lotId, section);

        // Check if any slots are occupied or reserved before deletion
        long occupiedOrReserved = existingSectionSlots.stream()
                .mapToLong(slot -> (slot.getSlotStatus() == SlotStatus.OCCUPIED
                || slot.getSlotStatus() == SlotStatus.RESERVED) ? 1 : 0)
                .sum();

        if (occupiedOrReserved > 0) {
            throw new RuntimeException(
                    "Cannot replace section. " + occupiedOrReserved + " slots are occupied or reserved."
            );
        }

        // Handle reservations for all slots in this section before deletion
        for (ParkingSlot slot : existingSectionSlots) {
            reservationService.handleReservationsForDeletedSlot(slot.getId(), "Section regeneration - replaced with new slots");
        }

        // Hard delete existing slots in this section
        parkingSlotRepository.deleteAll(existingSectionSlots);

        // Generate new slots
        return generateSlotsForSection(lotId, section, numberOfSlots, slotsPerRow);
    }

    /**
     * Get available lots that can have slots added
     */
    public List<ParkingLot> getAvailableLotsForSlots() {
        return parkingLotService.getActiveParkingLots();
    }

    /**
     * Get slot statistics for a specific lot
     */
    public SlotStatistics getSlotStatistics(Long lotId) {
        long totalSlots = parkingSlotRepository.countByParkingLotId(lotId);
        long availableSlots = parkingSlotRepository.countByParkingLotIdAndStatus(lotId, SlotStatus.AVAILABLE);
        long occupiedSlots = parkingSlotRepository.countByParkingLotIdAndStatus(lotId, SlotStatus.OCCUPIED);
        long reservedSlots = parkingSlotRepository.countByParkingLotIdAndStatus(lotId, SlotStatus.RESERVED);

        long vipSlots = parkingSlotRepository.countByParkingLotIdAndSection(lotId, SlotSection.VIP);
        long blockASlots = parkingSlotRepository.countByParkingLotIdAndSection(lotId, SlotSection.BLOCK_A);
        long blockBSlots = parkingSlotRepository.countByParkingLotIdAndSection(lotId, SlotSection.BLOCK_B);

        return new SlotStatistics(totalSlots, availableSlots, occupiedSlots, reservedSlots,
                vipSlots, blockASlots, blockBSlots);
    }

    /**
     * Update slot status
     */
    public ParkingSlot updateSlotStatus(Long slotId, SlotStatus newStatus) {
        Optional<ParkingSlot> slotOpt = parkingSlotRepository.findById(slotId);
        if (slotOpt.isEmpty()) {
            throw new RuntimeException("Slot not found with ID: " + slotId);
        }

        ParkingSlot slot = slotOpt.get();
        slot.setSlotStatus(newStatus);
        return parkingSlotRepository.save(slot);
    }

    /**
     * Soft delete all slots for a specific lot (when lot is deleted)
     */
    @Transactional
    public void softDeleteSlotsByLotId(Long lotId, String reason) {
        try {
            System.out.println("Soft deleting all slots for lot ID: " + lotId);
            List<ParkingSlot> slots = parkingSlotRepository.findByParkingLotId(lotId);
            for (ParkingSlot slot : slots) {
                slot.softDelete(reason);
                parkingSlotRepository.save(slot);
            }
            System.out.println("Successfully soft deleted " + slots.size() + " slots for lot ID: " + lotId);
        } catch (Exception e) {
            System.err.println("Error soft deleting slots for lot ID " + lotId + ": " + e.getMessage());
            throw new RuntimeException("Failed to soft delete parking slots: " + e.getMessage(), e);
        }
    }

    /**
     * Delete all slots for a specific lot (when lot is deleted) - HARD DELETE for admin cleanup
     */
    @Transactional
    public void deleteSlotsByLotId(Long lotId) {
        try {
            System.out.println("Deleting all slots for lot ID: " + lotId);
            List<ParkingSlot> allLotSlots = parkingSlotRepository.findByParkingLotId(lotId);
            
            // Handle reservations for all slots before deletion
            for (ParkingSlot slot : allLotSlots) {
                reservationService.handleReservationsForDeletedSlot(slot.getId(), "Lot deletion - all slots removed");
            }
            
            // Hard delete all slots
            parkingSlotRepository.deleteByParkingLotId(lotId);
            System.out.println("Successfully deleted " + allLotSlots.size() + " slots for lot ID: " + lotId);
        } catch (Exception e) {
            System.err.println("Error deleting slots for lot ID " + lotId + ": " + e.getMessage());
            throw new RuntimeException("Failed to delete parking slots: " + e.getMessage(), e);
        }
    }

    /**
     * Delete a specific slot
     */
    @Transactional
    public void deleteSlot(Long slotId) {
        Optional<ParkingSlot> slotOpt = parkingSlotRepository.findById(slotId);
        if (slotOpt.isEmpty()) {
            throw new RuntimeException("Slot not found with ID: " + slotId);
        }

        ParkingSlot slot = slotOpt.get();

        // Check if slot is occupied or reserved
        if (slot.getSlotStatus() == SlotStatus.OCCUPIED) {
            throw new RuntimeException("Cannot delete an occupied slot: " + slot.getSlotNumber());
        }
        if (slot.getSlotStatus() == SlotStatus.RESERVED) {

            throw new RuntimeException("Cannot delete a reserved slot: " + slot.getSlotNumber());
        }

        // Handle reservations for this slot - preserve user history
        reservationService.handleReservationsForDeletedSlot(slotId, "Slot decommissioned by administration");

        // Hard delete the slot
        parkingSlotRepository.deleteById(slotId);

        // Update lot's available slots count
        ParkingLot lot = slot.getParkingLot();

        lot.setAvailableSlots(lot.getAvailableSlots() - 1);

        parkingLotService.updateParkingLot(lot.getId(), lot);
    }

    @Transactional
    public void deleteSectionSlots(Long lotId, SlotSection section) {

        List<ParkingSlot> sectionSlots = parkingSlotRepository.findByParkingLotIdAndSlotSection(lotId, section);

        // Check if any slots are occupied or reserved
        long occupiedOrReserved = sectionSlots.stream()
                .mapToLong(slot -> (slot.getSlotStatus() == SlotStatus.OCCUPIED
                || slot.getSlotStatus() == SlotStatus.RESERVED) ? 1 : 0)
                .sum();

        if (occupiedOrReserved > 0) {

            throw new RuntimeException(
                    "Cannot delete section. " + occupiedOrReserved + " slots are occupied or reserved."
            );
        }

        // Handle reservations for all slots in this section before deletion
        for (ParkingSlot slot : sectionSlots) {
            reservationService.handleReservationsForDeletedSlot(slot.getId(), "Section deletion - " + section.name() + " section removed");
        }

        // Hard delete all slots in the section
        parkingSlotRepository.deleteAll(sectionSlots);

        // Update lot's available slots count
        ParkingLot lot = parkingLotService.getParkingLotById(lotId)
                .orElseThrow(() -> new RuntimeException("Parking lot not found"));
        lot.setAvailableSlots(lot.getAvailableSlots() - sectionSlots.size());
        parkingLotService.updateParkingLot(lot.getId(), lot);
    }

    public SlotCapacityInfo getSlotCapacityInfo(Long lotId) {
        try {
            ParkingLot lot = parkingLotService.getParkingLotById(lotId)
                    .orElseThrow(() -> new RuntimeException("Parking lot not found"));

            long totalSlots = parkingSlotRepository.countByParkingLotId(lotId);
            long vipSlots = parkingSlotRepository.countByParkingLotIdAndSection(lotId, SlotSection.VIP);
            long blockASlots = parkingSlotRepository.countByParkingLotIdAndSection(lotId, SlotSection.BLOCK_A);
            long blockBSlots = parkingSlotRepository.countByParkingLotIdAndSection(lotId, SlotSection.BLOCK_B);

            long maxCapacity = lot.getTotalSlots();
            long availableCapacity = maxCapacity - totalSlots;

            System.out.println("SlotCapacityInfo - Max: " + maxCapacity + ", Current: " + totalSlots
                    + ", Available: " + availableCapacity + ", VIP: " + vipSlots
                    + ", A: " + blockASlots + ", B: " + blockBSlots);

            return new SlotCapacityInfo(
                    maxCapacity,
                    totalSlots,
                    availableCapacity,
                    vipSlots,
                    blockASlots,
                    blockBSlots
            );
        } catch (Exception e) {
            System.err.println("Error in getSlotCapacityInfo: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to get capacity info: " + e.getMessage());
        }

    }

    /**
     * Statistics class for slot data
     */
    public static class SlotStatistics {

        private final long totalSlots;
        private final long availableSlots;

        private final long occupiedSlots;

        private final long reservedSlots;
        private final long vipSlots;
        private final long blockASlots;
        private final long blockBSlots;

        public SlotStatistics(long totalSlots, long availableSlots, long occupiedSlots,
                long reservedSlots, long vipSlots, long blockASlots, long blockBSlots) {
            this.totalSlots = totalSlots;
            this.availableSlots = availableSlots;
            this.occupiedSlots = occupiedSlots;
            this.reservedSlots = reservedSlots;
            this.vipSlots = vipSlots;
            this.blockASlots = blockASlots;
            this.blockBSlots = blockBSlots;
        }

        // Getters
        public long getTotalSlots() {
            return totalSlots;
        }

        public long getAvailableSlots() {
            return availableSlots;
        }

        public long getOccupiedSlots() {
            return occupiedSlots;
        }

        public long getReservedSlots() {
            return reservedSlots;
        }

        public long getVipSlots() {
            return vipSlots;
        }

        public long getBlockASlots() {
            return blockASlots;
        }

        public long getBlockBSlots() {
            return blockBSlots;
        }
    }

    // Inner class for capacity information
    public static class SlotCapacityInfo {

        private final long maxCapacity;
        private final long currentSlots;
        private final long availableCapacity;
        private final long vipSlots;
        private final long blockASlots;
        private final long blockBSlots;

        public SlotCapacityInfo(long maxCapacity, long currentSlots, long availableCapacity,
                long vipSlots, long blockASlots, long blockBSlots) {
            this.maxCapacity = maxCapacity;
            this.currentSlots = currentSlots;
            this.availableCapacity = availableCapacity;
            this.vipSlots = vipSlots;
            this.blockASlots = blockASlots;
            this.blockBSlots = blockBSlots;
        }

        // Getters
        public long getMaxCapacity() {
            return maxCapacity;
        }

        public long getCurrentSlots() {
            return currentSlots;
        }

        public long getAvailableCapacity() {
            return availableCapacity;
        }

        public long getVipSlots() {
            return vipSlots;
        }

        public long getBlockASlots() {
            return blockASlots;
        }

        public long getBlockBSlots() {
            return blockBSlots;
        }
    }
}
