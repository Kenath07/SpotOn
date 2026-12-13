package com.SpotOn.repository;

import com.SpotOn.model.Payment;
import com.SpotOn.model.Payment.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    
    // Find payment by reservation ID
    Optional<Payment> findByReservationId(Long reservationId);
    
    // Find payment by user ID
    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    // Find payment by payment code
    Optional<Payment> findByPaymentCode(String paymentCode);
    
    // Find payment by transaction ID
    Optional<Payment> findByTransactionId(String transactionId);
    
    // Find payments by status
    List<Payment> findByPaymentStatus(PaymentStatus status);
    
    // Find payments by payment method
    @Query("SELECT p FROM Payment p WHERE p.paymentMethod = :method ORDER BY p.createdAt DESC")
    List<Payment> findByPaymentMethod(@Param("method") Payment.PaymentMethod method);
    
    // Revenue tracking queries
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED'")
    BigDecimal getTotalRevenue();
    
    // Revenue excluding loyalty-only payments (actual cash income)
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.paymentMethod != 'LOYALTY_POINTS'")
    BigDecimal getTotalActualRevenue();

    // Total loyalty discount amount (not real income)
    @Query("SELECT COALESCE(SUM(p.loyaltyPointsDiscount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.loyaltyPointsUsed > 0")
    BigDecimal getTotalLoyaltyDiscount();

    // Count of loyalty payments
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.loyaltyPointsUsed > 0")
    Long getLoyaltyPaymentCount();
    
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND DATE(p.paymentProcessedAt) = DATE(:date)")
    BigDecimal getDailyRevenue(@Param("date") LocalDateTime date);
    
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND YEAR(p.paymentProcessedAt) = YEAR(:date) AND MONTH(p.paymentProcessedAt) = MONTH(:date)")
    BigDecimal getMonthlyRevenue(@Param("date") LocalDateTime date);
    
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.paymentProcessedAt >= :startDate")
    BigDecimal getWeeklyRevenue(@Param("startDate") LocalDateTime startDate);
    
    // Payment count queries
    @Query("SELECT COUNT(p) FROM Payment p")
    Long getTotalPaymentCount();
    
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus = 'COMPLETED'")
    Long getSuccessfulPaymentCount();
    
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus = 'FAILED'")
    Long getFailedPaymentCount();
    
    @Query("SELECT COUNT(p) FROM Payment p WHERE YEAR(p.createdAt) = YEAR(:date) AND MONTH(p.createdAt) = MONTH(:date)")
    Long getMonthlyPaymentCount(@Param("date") LocalDateTime date);
    
    // Discount analytics queries
    @Query("SELECT COALESCE(SUM(p.discountAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.discountAmount > 0")
    BigDecimal getTotalDiscountAmount();
    
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.discountAmount > 0")
    Long getTotalDiscountUsage();
    
    // Payment method statistics
    @Query("SELECT p.paymentMethod, COUNT(p) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' GROUP BY p.paymentMethod")
    List<Object[]> getPaymentMethodStatistics();
    
    // Top spenders query
    @Query("SELECT p.user.email, p.user.fullName, SUM(p.finalAmount) as totalSpent FROM Payment p WHERE p.paymentStatus = 'COMPLETED' GROUP BY p.user ORDER BY totalSpent DESC")
    List<Object[]> getTopSpenders();
    
    // Recent payments
    @Query("SELECT p FROM Payment p ORDER BY p.createdAt DESC")
    List<Payment> findRecentPayments(org.springframework.data.domain.Pageable pageable);
    
    // Discount usage by code
    @Query("SELECT p.discountCodeUsed, COUNT(p) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.discountCodeUsed IS NOT NULL GROUP BY p.discountCodeUsed")
    List<Object[]> getDiscountUsageByCode();
    
    // Find payments needing processing (for QR end flow)
    @Query("SELECT p FROM Payment p WHERE p.paymentStatus = 'PENDING' AND p.reservation.status = 'COMPLETED'")
    List<Payment> findPendingPaymentsForCompletedReservations();
    
    // Daily revenue for period
    @Query("SELECT DATE(p.createdAt), SUM(p.finalAmount) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.createdAt >= :startDate GROUP BY DATE(p.createdAt) ORDER BY DATE(p.createdAt)")
    List<Object[]> getDailyRevenueForPeriod(@Param("startDate") LocalDateTime startDate);
    
    default List<Object[]> getDailyRevenueForPeriod(int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);
        return getDailyRevenueForPeriod(startDate);
    }
    
    // Check if payment exists for reservation
    boolean existsByReservationId(Long reservationId);

    // ===== Payment History Queries =====

    // Find all payments ordered by date (includes all statuses)
    @Query("SELECT p FROM Payment p ORDER BY p.createdAt DESC")
    List<Payment> findAllPaymentsOrderByCreatedAtDesc();

    // Find payments within a date range
    @Query("SELECT p FROM Payment p WHERE p.createdAt >= :startDate AND p.createdAt <= :endDate ORDER BY p.createdAt DESC")
    List<Payment> findPaymentsByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Search by reservation code (booking ID)
    @Query("SELECT p FROM Payment p WHERE p.reservation.reservationCode LIKE %:reservationCode% ORDER BY p.createdAt DESC")
    List<Payment> findByReservationCode(@Param("reservationCode") String reservationCode);

    // Search by payment code or transaction ID
    @Query("SELECT p FROM Payment p WHERE p.paymentCode LIKE %:searchTerm% OR p.transactionId LIKE %:searchTerm% OR p.reservation.reservationCode LIKE %:searchTerm% ORDER BY p.createdAt DESC")
    List<Payment> searchPayments(@Param("searchTerm") String searchTerm);

    // Find unpaid reservations (reservations that do NOT have a completed payment)
    @Query("SELECT p FROM Payment p WHERE p.paymentStatus != 'COMPLETED' ORDER BY p.createdAt DESC")
    List<Payment> findUnpaidPayments();

    // Revenue for a date range
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.createdAt >= :startDate AND p.createdAt <= :endDate")
    BigDecimal getRevenueForDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Count payments for a date range
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.createdAt >= :startDate AND p.createdAt <= :endDate")
    Long countPaymentsForDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Count successful payments for a date range
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.createdAt >= :startDate AND p.createdAt <= :endDate")
    Long countSuccessfulPaymentsForDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Count failed payments for a date range
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus = 'FAILED' AND p.createdAt >= :startDate AND p.createdAt <= :endDate")
    Long countFailedPaymentsForDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Count pending payments for a date range
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus IN ('PENDING', 'PROCESSING') AND p.createdAt >= :startDate AND p.createdAt <= :endDate")
    Long countPendingPaymentsForDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Total discount for a date range
    @Query("SELECT COALESCE(SUM(p.discountAmount), 0) FROM Payment p WHERE p.paymentStatus = 'COMPLETED' AND p.discountAmount > 0 AND p.createdAt >= :startDate AND p.createdAt <= :endDate")
    BigDecimal getTotalDiscountForDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // ===== Cash Collection Queries =====

    // Find all pending/processing payments (not yet paid)
    @Query("SELECT p FROM Payment p WHERE p.paymentStatus IN ('PENDING', 'PROCESSING') ORDER BY p.createdAt DESC")
    List<Payment> findAllPendingPayments();

    // Find cash payments
    @Query("SELECT p FROM Payment p WHERE p.paymentMethod = 'CASH' ORDER BY p.createdAt DESC")
    List<Payment> findCashPayments();

    // Find cash payments completed today
    @Query("SELECT p FROM Payment p WHERE p.paymentMethod = 'CASH' AND p.paymentStatus = 'COMPLETED' AND DATE(p.paymentProcessedAt) = DATE(:date) ORDER BY p.paymentProcessedAt DESC")
    List<Payment> findTodaysCashPayments(@Param("date") LocalDateTime date);

    // Cash revenue today
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentMethod = 'CASH' AND p.paymentStatus = 'COMPLETED' AND DATE(p.paymentProcessedAt) = DATE(:date)")
    BigDecimal getTodaysCashRevenue(@Param("date") LocalDateTime date);

    // Total cash revenue
    @Query("SELECT COALESCE(SUM(p.finalAmount), 0) FROM Payment p WHERE p.paymentMethod = 'CASH' AND p.paymentStatus = 'COMPLETED'")
    BigDecimal getTotalCashRevenue();

    // Count pending payments
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentStatus IN ('PENDING', 'PROCESSING')")
    Long countPendingPayments();

    // Count cash payments completed today
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.paymentMethod = 'CASH' AND p.paymentStatus = 'COMPLETED' AND DATE(p.paymentProcessedAt) = DATE(:date)")
    Long countTodaysCashPayments(@Param("date") LocalDateTime date);

    // Search pending payments by reservation code, user name, email
    @Query("SELECT p FROM Payment p WHERE p.paymentStatus IN ('PENDING', 'PROCESSING') AND (p.reservation.reservationCode LIKE %:term% OR p.paymentCode LIKE %:term% OR p.user.fullName LIKE %:term% OR p.user.email LIKE %:term%) ORDER BY p.createdAt DESC")
    List<Payment> searchPendingPayments(@Param("term") String term);
}