package com.SpotOn.repository;

import com.SpotOn.model.ParkingSlot;
import com.SpotOn.model.ParkingSlot.SlotSection;
import com.SpotOn.model.ParkingSlot.SlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {

    List<ParkingSlot> findByParkingLotId(Long lotId);

    List<ParkingSlot> findByParkingLotIdAndSlotSection(Long lotId, SlotSection section);

    List<ParkingSlot> findBySlotStatus(SlotStatus status);

    Optional<ParkingSlot> findBySlotNumber(String slotNumber);

    @Query("SELECT COUNT(s) FROM ParkingSlot s WHERE s.parkingLot.id = :lotId")
    long countByParkingLotId(@Param("lotId") Long lotId);

    @Query("SELECT COUNT(s) FROM ParkingSlot s WHERE s.parkingLot.id = :lotId AND s.slotSection = :section")
    long countByParkingLotIdAndSection(@Param("lotId") Long lotId, @Param("section") SlotSection section);

    @Query("SELECT COUNT(s) FROM ParkingSlot s WHERE s.parkingLot.id = :lotId AND s.slotStatus = :status")
    long countByParkingLotIdAndStatus(@Param("lotId") Long lotId, @Param("status") SlotStatus status);

    @Query("SELECT s FROM ParkingSlot s WHERE s.parkingLot.id = :lotId ORDER BY s.slotSection, s.rowNumber, s.columnNumber")
    List<ParkingSlot> findByParkingLotIdOrderBySectionAndPosition(@Param("lotId") Long lotId);

    boolean existsBySlotNumber(String slotNumber);

    void deleteByParkingLotId(Long lotId);

    // Find slots with expired blocks
    List<ParkingSlot> findByIsBlockedTrueAndBlockedUntilBefore(LocalDateTime dateTime);

    // Find all blocked slots
    List<ParkingSlot> findByIsBlockedTrue();

    // Find slots by status with expired blocks
    List<ParkingSlot> findBySlotStatusAndBlockedUntilBefore(SlotStatus status, LocalDateTime dateTime);
}
