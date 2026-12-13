package com.SpotOn.repository;

import com.SpotOn.model.Reservation;
import com.SpotOn.model.Reservation.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // Find reservations by user
    List<Reservation> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Find active reservations by user
    @Query("SELECT r FROM Reservation r WHERE r.user.id = :userId AND r.status IN ('CONFIRMED', 'IN_PROGRESS') ORDER BY r.startTime ASC")
    List<Reservation> findActiveReservationsByUserId(@Param("userId") Long userId);

    // Find by QR code
    Optional<Reservation> findByQrCode(String qrCode);

    // Find by reservation code
    Optional<Reservation> findByReservationCode(String reservationCode);

    // Find reservations by parking slot
    List<Reservation> findByParkingSlotIdOrderByStartTimeDesc(Long parkingSlotId);

    // Find active reservations by parking slot
    @Query("SELECT r FROM Reservation r WHERE r.parkingSlot.id = :slotId AND r.status IN ('CONFIRMED', 'IN_PROGRESS')")
    List<Reservation> findActiveReservationsBySlotId(@Param("slotId") Long slotId);

    // Find reservations that need auto-cancellation (no-show after 30 minutes)
    @Query("SELECT r FROM Reservation r WHERE r.status = 'CONFIRMED' AND r.startTime < :cutoffTime AND r.actualStartTime IS NULL")
    List<Reservation> findReservationsForAutoCancellation(@Param("cutoffTime") LocalDateTime cutoffTime);

    // Find reservations by status
    List<Reservation> findByStatusOrderByStartTimeDesc(ReservationStatus status);

    // Find reservations within date range
    @Query("SELECT r FROM Reservation r WHERE r.startTime >= :startDate AND r.startTime <= :endDate ORDER BY r.startTime ASC")
    List<Reservation> findReservationsByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Find reservations by parking lot
    @Query("SELECT r FROM Reservation r WHERE r.parkingSlot.parkingLot.id = :lotId ORDER BY r.startTime DESC")
    List<Reservation> findByParkingLotId(@Param("lotId") Long lotId);

    // Check for conflicting reservations in a time slot
    @Query("SELECT r FROM Reservation r WHERE r.parkingSlot.id = :slotId AND r.status IN ('CONFIRMED', 'IN_PROGRESS') AND "
            + "((r.startTime <= :startTime AND r.endTime > :startTime) OR "
            + "(r.startTime < :endTime AND r.endTime >= :endTime) OR "
            + "(r.startTime >= :startTime AND r.endTime <= :endTime))")
    List<Reservation> findConflictingReservations(@Param("slotId") Long slotId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Update reservation status
    @Modifying
    @Query("UPDATE Reservation r SET r.status = :status, r.updatedAt = :updatedAt WHERE r.id = :id")
    int updateReservationStatus(@Param("id") Long id, @Param("status") ReservationStatus status, @Param("updatedAt") LocalDateTime updatedAt);

    // Update actual start time
    @Modifying
    @Query("UPDATE Reservation r SET r.actualStartTime = :startTime, r.status = 'IN_PROGRESS', r.updatedAt = :updatedAt WHERE r.id = :id")
    int updateActualStartTime(@Param("id") Long id, @Param("startTime") LocalDateTime startTime, @Param("updatedAt") LocalDateTime updatedAt);

    // Update actual end time and final cost
    @Modifying
    @Query("UPDATE Reservation r SET r.actualEndTime = :endTime, r.finalCost = :finalCost, r.status = 'COMPLETED', r.updatedAt = :updatedAt WHERE r.id = :id")
    int updateActualEndTimeAndCost(@Param("id") Long id, @Param("endTime") LocalDateTime endTime,
            @Param("finalCost") java.math.BigDecimal finalCost, @Param("updatedAt") LocalDateTime updatedAt);

    // Get daily revenue
    @Query("SELECT COALESCE(SUM(r.finalCost), 0) FROM Reservation r WHERE r.status = 'COMPLETED' AND DATE(r.actualEndTime) = DATE(:date)")
    java.math.BigDecimal getDailyRevenue(@Param("date") LocalDateTime date);

    // Get monthly revenue
    @Query("SELECT COALESCE(SUM(r.finalCost), 0) FROM Reservation r WHERE r.status = 'COMPLETED' AND YEAR(r.actualEndTime) = YEAR(:date) AND MONTH(r.actualEndTime) = MONTH(:date)")
    java.math.BigDecimal getMonthlyRevenue(@Param("date") LocalDateTime date);

    // Count reservations by status
    @Query("SELECT COUNT(r) FROM Reservation r WHERE r.status = :status")
    long countByStatus(@Param("status") ReservationStatus status);

    // Find today's reservations - Fixed query for better database compatibility
    @Query("SELECT r FROM Reservation r WHERE CAST(r.startTime AS date) = CAST(:today AS date) ORDER BY r.startTime ASC")
    List<Reservation> findTodaysReservations(@Param("today") LocalDateTime today);

    // Find upcoming reservations (next 24 hours)
    @Query("SELECT r FROM Reservation r WHERE r.status = 'CONFIRMED' AND r.startTime BETWEEN :now AND :next24Hours ORDER BY r.startTime ASC")
    List<Reservation> findUpcomingReservations(@Param("now") LocalDateTime now, @Param("next24Hours") LocalDateTime next24Hours);

    // Find ongoing reservations
    @Query("SELECT r FROM Reservation r WHERE r.status = 'IN_PROGRESS' ORDER BY r.actualStartTime ASC")
    List<Reservation> findOngoingReservations();

    // Admin queries - reservations created by admin
    @Query("SELECT r FROM Reservation r WHERE r.createdByAdmin = true ORDER BY r.createdAt DESC")
    List<Reservation> findAdminCreatedReservations();

    // Find reservations by status and end time (for auto-completion)
    List<Reservation> findByStatusAndEndTimeBefore(ReservationStatus status, LocalDateTime endTime);
}
