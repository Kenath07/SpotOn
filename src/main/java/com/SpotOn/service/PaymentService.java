package com.SpotOn.service;

import com.SpotOn.model.DiscountCoupon;
import com.SpotOn.model.Payment;
import com.SpotOn.model.Payment.PaymentMethod;
import com.SpotOn.model.Payment.PaymentStatus;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.repository.PaymentRepository;
import com.SpotOn.repository.ReservationRepository;
import com.SpotOn.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private ReservationRepository reservationRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private DiscountCouponService discountCouponService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private LoyaltyManagerService loyaltyManagerService;

    // Create payment for reservation
    @Transactional
    public Payment createPaymentForReservation(Long reservationId, Long userId) {
        try {
            // Check if payment already exists
            Optional<Payment> existingPayment = paymentRepository.findByReservationId(reservationId);
            if (existingPayment.isPresent()) {
                logger.info("Payment already exists for reservation ID: {}", reservationId);
                return existingPayment.get();
            }

            // Get reservation and user
            Reservation reservation = reservationRepository.findById(reservationId)
                    .orElseThrow(() -> new RuntimeException("Reservation not found with ID: " + reservationId));
            
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

            // Calculate total amount from reservation
            BigDecimal totalAmount = reservation.getFinalCost() != null ? 
                    reservation.getFinalCost() : reservation.getEstimatedCost();
            
            if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new RuntimeException("Invalid payment amount for reservation: " + reservationId);
            }

            // Create payment with default method (can be changed during checkout)
            Payment payment = new Payment(reservation, user, totalAmount, PaymentMethod.CREDIT_CARD);
            payment.setPaymentStatus(PaymentStatus.PENDING);
            
            Payment savedPayment = paymentRepository.save(payment);
            logger.info("Created payment for reservation {}: Payment ID {}, Amount: {}", 
                    reservationId, savedPayment.getId(), totalAmount);
            
            return savedPayment;

        } catch (Exception e) {
            logger.error("Error creating payment for reservation {}: {}", reservationId, e.getMessage(), e);
            throw new RuntimeException("Failed to create payment: " + e.getMessage(), e);
        }
    }

    // Process payment with discount and loyalty points
    @Transactional
    public Payment processPayment(Long paymentId, PaymentMethod paymentMethod, String discountCode, Long loyaltyPointsUsed) {
        try {
            Payment payment = paymentRepository.findById(paymentId)
                    .orElseThrow(() -> new RuntimeException("Payment not found with ID: " + paymentId));

            // Do not charge a completed payment a second time
            if (payment.getPaymentStatus() == PaymentStatus.COMPLETED) {
                throw new RuntimeException("This payment is already completed");
            }

            // Set payment method
            payment.setPaymentMethod(paymentMethod);
            payment.setPaymentStatus(PaymentStatus.PROCESSING);
            payment.setPaymentProcessedAt(LocalDateTime.now());

            // Apply discount if provided
            if (discountCode != null && !discountCode.trim().isEmpty()) {
                Optional<DiscountCoupon> couponOpt = discountCouponService.validateCoupon(discountCode, payment.getTotalAmount());
                if (couponOpt.isPresent()) {
                    payment.applyDiscount(couponOpt.get());
                    // Increment coupon usage
                    discountCouponService.incrementCouponUsage(couponOpt.get().getId());
                    logger.info("Applied discount {} to payment {}: Discount amount: {}", 
                            discountCode, paymentId, payment.getDiscountAmount());
                } else {
                    logger.warn("Invalid discount code provided: {}", discountCode);
                    throw new RuntimeException("Invalid or expired discount code: " + discountCode);
                }
            }

            // Apply loyalty points if provided
            if (loyaltyPointsUsed != null && loyaltyPointsUsed > 0) {
                BigDecimal discountPerPoint = new BigDecimal("20"); // LKR 20 per point
                BigDecimal loyaltyDiscount = discountPerPoint.multiply(BigDecimal.valueOf(loyaltyPointsUsed));
                
                // Cap the loyalty discount to the remaining amount after coupon discount
                BigDecimal remainingAmount = payment.getFinalAmount();
                if (loyaltyDiscount.compareTo(remainingAmount) > 0) {
                    loyaltyDiscount = remainingAmount;
                }
                
                payment.applyLoyaltyDiscount(loyaltyPointsUsed, loyaltyDiscount);
                
                // Deduct loyalty points from user's account
                try {
                    loyaltyManagerService.usePointsForBooking(payment.getUser().getId(), loyaltyPointsUsed);
                    logger.info("Deducted {} loyalty points for payment {}, discount: LKR {}", 
                            loyaltyPointsUsed, paymentId, loyaltyDiscount);
                } catch (Exception e) {
                    logger.error("Failed to deduct loyalty points: {}", e.getMessage());
                    throw new RuntimeException("Failed to apply loyalty points: " + e.getMessage());
                }
                
                // If fully paid by loyalty points, set method to LOYALTY_POINTS
                if (payment.getFinalAmount().compareTo(BigDecimal.ZERO) == 0) {
                    payment.setPaymentMethod(PaymentMethod.LOYALTY_POINTS);
                }
            }

            // If fully paid by loyalty points, skip payment gateway
            if (payment.getPaymentMethod() == PaymentMethod.LOYALTY_POINTS 
                    || payment.getFinalAmount().compareTo(BigDecimal.ZERO) == 0) {
                payment.setPaymentStatus(PaymentStatus.COMPLETED);
                payment.setPaymentGatewayResponse("Fully paid with loyalty points - no gateway processing required");
                logger.info("Payment {} completed via loyalty points. Points used: {}", paymentId, loyaltyPointsUsed);
                
                // Send payment confirmation email
                try {
                    emailService.sendPaymentConfirmationEmail(payment);
                } catch (Exception emailError) {
                    logger.error("Failed to send payment confirmation email for payment {}: {}", 
                            paymentId, emailError.getMessage());
                }
                
                return paymentRepository.save(payment);
            }

            // Simulate payment gateway processing (replace with actual gateway integration)
            boolean paymentSuccess = simulatePaymentGateway(payment);
            
            if (paymentSuccess) {
                payment.setPaymentStatus(PaymentStatus.COMPLETED);
                payment.setPaymentGatewayResponse("Payment completed successfully");
                
                // Send payment confirmation email
                try {
                    emailService.sendPaymentConfirmationEmail(payment);
                } catch (Exception emailError) {
                    logger.error("Failed to send payment confirmation email for payment {}: {}", 
                            paymentId, emailError.getMessage());
                    // Don't fail the payment process if email fails
                }
                
                logger.info("Payment {} completed successfully. Amount: {}", paymentId, payment.getFinalAmount());
            } else {
                payment.setPaymentStatus(PaymentStatus.FAILED);
                payment.setPaymentGatewayResponse("Payment failed - gateway error");
                logger.error("Payment {} failed during gateway processing", paymentId);
            }

            return paymentRepository.save(payment);

        } catch (Exception e) {
            logger.error("Error processing payment {}: {}", paymentId, e.getMessage(), e);
            
            // Update payment status to failed if it exists
            try {
                Payment payment = paymentRepository.findById(paymentId).orElse(null);
                // Never overwrite a completed payment (for example when a second
                // charge attempt is rejected with "This payment is already completed").
                if (payment != null && payment.getPaymentStatus() != PaymentStatus.COMPLETED) {
                    payment.setPaymentStatus(PaymentStatus.FAILED);
                    payment.setPaymentGatewayResponse("Payment failed: " + e.getMessage());
                    paymentRepository.save(payment);
                }
            } catch (Exception updateError) {
                logger.error("Failed to update payment status to failed: {}", updateError.getMessage());
            }
            
            throw new RuntimeException("Payment processing failed: " + e.getMessage(), e);
        }
    }

    // Overloaded method for backward compatibility
    @Transactional
    public Payment processPayment(Long paymentId, PaymentMethod paymentMethod, String discountCode) {
        return processPayment(paymentId, paymentMethod, discountCode, null);
    }

    // Simulate payment gateway (replace with real implementation)
    private boolean simulatePaymentGateway(Payment payment) {
        try {
            // Simulate processing delay
            Thread.sleep(1000);
            
            // Simulate 95% success rate
            return Math.random() > 0.05;
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // Get payment by ID
    @Transactional(readOnly = true)
    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));
    }

    // Get payment by reservation ID
    @Transactional(readOnly = true)
    public Optional<Payment> getPaymentByReservationId(Long reservationId) {
        return paymentRepository.findByReservationId(reservationId);
    }

    // Get payments by user
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByUserId(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    // Analytics methods
    @Transactional(readOnly = true)
    public BigDecimal getTotalRevenue() {
        return paymentRepository.getTotalRevenue();
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalActualRevenue() {
        return paymentRepository.getTotalActualRevenue();
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalLoyaltyDiscount() {
        return paymentRepository.getTotalLoyaltyDiscount();
    }

    @Transactional(readOnly = true)
    public Long getLoyaltyPaymentCount() {
        return paymentRepository.getLoyaltyPaymentCount();
    }

    @Transactional(readOnly = true)
    public BigDecimal getDailyRevenue() {
        return paymentRepository.getDailyRevenue(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public BigDecimal getMonthlyRevenue(LocalDateTime date) {
        return paymentRepository.getMonthlyRevenue(date);
    }

    @Transactional(readOnly = true)
    public BigDecimal getWeeklyRevenue() {
        LocalDateTime oneWeekAgo = LocalDateTime.now().minusWeeks(1);
        return paymentRepository.getWeeklyRevenue(oneWeekAgo);
    }

    @Transactional(readOnly = true)
    public List<Object[]> getDailyRevenueForPeriod(int days) {
        return paymentRepository.getDailyRevenueForPeriod(days);
    }

    @Transactional(readOnly = true)
    public Long getTotalPaymentCount() {
        return paymentRepository.getTotalPaymentCount();
    }

    @Transactional(readOnly = true)
    public Long getSuccessfulPaymentCount() {
        return paymentRepository.getSuccessfulPaymentCount();
    }

    @Transactional(readOnly = true)
    public Long getFailedPaymentCount() {
        return paymentRepository.getFailedPaymentCount();
    }

    @Transactional(readOnly = true)
    public Long getMonthlyPaymentCount() {
        return paymentRepository.getMonthlyPaymentCount(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalDiscountAmount() {
        return paymentRepository.getTotalDiscountAmount();
    }

    @Transactional(readOnly = true)
    public Long getTotalDiscountUsage() {
        return paymentRepository.getTotalDiscountUsage();
    }

    @Transactional(readOnly = true)
    public List<Object[]> getPaymentMethodStatistics() {
        return paymentRepository.getPaymentMethodStatistics();
    }

    @Transactional(readOnly = true)
    public List<Object[]> getTopSpenders() {
        return paymentRepository.getTopSpenders();
    }

    @Transactional(readOnly = true)
    public List<Payment> getRecentPayments(int limit) {
        return paymentRepository.findRecentPayments(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<Object[]> getDiscountUsageByCode() {
        return paymentRepository.getDiscountUsageByCode();
    }

    // Validate discount code
    @Transactional(readOnly = true)
    public boolean validateDiscountCode(String discountCode, BigDecimal amount) {
        try {
            Optional<DiscountCoupon> couponOpt = discountCouponService.validateCoupon(discountCode, amount);
            return couponOpt.isPresent();
        } catch (Exception e) {
            logger.error("Error validating discount code {}: {}", discountCode, e.getMessage());
            return false;
        }
    }

    // Calculate discount amount
    @Transactional(readOnly = true)
    public BigDecimal calculateDiscountAmount(String discountCode, BigDecimal amount) {
        try {
            Optional<DiscountCoupon> couponOpt = discountCouponService.validateCoupon(discountCode, amount);
            if (couponOpt.isPresent()) {
                return couponOpt.get().calculateDiscount(amount);
            }
            return BigDecimal.ZERO;
        } catch (Exception e) {
            logger.error("Error calculating discount for code {}: {}", discountCode, e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    // Check if payment exists for reservation
    @Transactional(readOnly = true)
    public boolean paymentExistsForReservation(Long reservationId) {
        return paymentRepository.existsByReservationId(reservationId);
    }

    // Find pending payments for completed reservations (for QR end flow)
    @Transactional(readOnly = true)
    public List<Payment> findPendingPaymentsForCompletedReservations() {
        return paymentRepository.findPendingPaymentsForCompletedReservations();
    }

    // ===== Payment History Methods =====

    // Get all payments (full history)
    @Transactional(readOnly = true)
    public List<Payment> getAllPayments() {
        return paymentRepository.findAllPaymentsOrderByCreatedAtDesc();
    }

    // Get payments for a date range
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.findPaymentsByDateRange(startDate, endDate);
    }

    // Get today's payments
    @Transactional(readOnly = true)
    public List<Payment> getTodaysPayments() {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1).minusSeconds(1);
        return paymentRepository.findPaymentsByDateRange(startOfDay, endOfDay);
    }

    // Get this week's payments
    @Transactional(readOnly = true)
    public List<Payment> getThisWeekPayments() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfWeek = now.toLocalDate().with(java.time.DayOfWeek.MONDAY).atStartOfDay();
        LocalDateTime endOfWeek = startOfWeek.plusWeeks(1).minusSeconds(1);
        return paymentRepository.findPaymentsByDateRange(startOfWeek, endOfWeek);
    }

    // Get this month's payments
    @Transactional(readOnly = true)
    public List<Payment> getThisMonthPayments() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();
        LocalDateTime endOfMonth = startOfMonth.plusMonths(1).minusSeconds(1);
        return paymentRepository.findPaymentsByDateRange(startOfMonth, endOfMonth);
    }

    // Search payments by booking ID / payment code / transaction ID
    @Transactional(readOnly = true)
    public List<Payment> searchPayments(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return getAllPayments();
        }
        return paymentRepository.searchPayments(searchTerm.trim());
    }

    // Get unpaid payments
    @Transactional(readOnly = true)
    public List<Payment> getUnpaidPayments() {
        return paymentRepository.findUnpaidPayments();
    }

    // Get revenue for date range
    @Transactional(readOnly = true)
    public BigDecimal getRevenueForDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.getRevenueForDateRange(startDate, endDate);
    }

    // Get payment counts for date range
    @Transactional(readOnly = true)
    public Long countPaymentsForDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.countPaymentsForDateRange(startDate, endDate);
    }

    @Transactional(readOnly = true)
    public Long countSuccessfulPaymentsForDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.countSuccessfulPaymentsForDateRange(startDate, endDate);
    }

    @Transactional(readOnly = true)
    public Long countFailedPaymentsForDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.countFailedPaymentsForDateRange(startDate, endDate);
    }

    @Transactional(readOnly = true)
    public Long countPendingPaymentsForDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.countPendingPaymentsForDateRange(startDate, endDate);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalDiscountForDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return paymentRepository.getTotalDiscountForDateRange(startDate, endDate);
    }

    // Get payment by payment code
    @Transactional(readOnly = true)
    public Optional<Payment> getPaymentByPaymentCode(String paymentCode) {
        return paymentRepository.findByPaymentCode(paymentCode);
    }

    // ===== Cash Collection Methods =====

    // Mark a payment as paid by cash
    @Transactional
    public Payment markAsCashPaid(Long paymentId, String collectedByAdmin) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found with ID: " + paymentId));

        if (payment.getPaymentStatus() == PaymentStatus.COMPLETED) {
            throw new RuntimeException("Payment is already marked as completed");
        }

        payment.setPaymentMethod(PaymentMethod.CASH);
        payment.setPaymentStatus(PaymentStatus.COMPLETED);
        payment.setPaymentProcessedAt(LocalDateTime.now());
        payment.setPaymentGatewayResponse("Cash collected by admin: " + collectedByAdmin);

        Payment savedPayment = paymentRepository.save(payment);
        logger.info("Payment {} marked as CASH PAID by admin: {}. Amount: {}",
                paymentId, collectedByAdmin, savedPayment.getFinalAmount());

        // Send payment confirmation email
        try {
            emailService.sendPaymentConfirmationEmail(savedPayment);
        } catch (Exception emailError) {
            logger.error("Failed to send cash payment confirmation email for payment {}: {}",
                    paymentId, emailError.getMessage());
        }

        return savedPayment;
    }

    // Mark a payment as unpaid / revert to pending
    @Transactional
    public Payment markAsUnpaid(Long paymentId, String adminUsername) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found with ID: " + paymentId));

        if (payment.getPaymentStatus() != PaymentStatus.COMPLETED) {
            throw new RuntimeException("Payment is not in COMPLETED status");
        }

        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setPaymentProcessedAt(null);
        payment.setPaymentGatewayResponse("Reverted to pending by admin: " + adminUsername);

        Payment savedPayment = paymentRepository.save(payment);
        logger.info("Payment {} reverted to PENDING by admin: {}", paymentId, adminUsername);

        return savedPayment;
    }

    // Get all pending payments
    @Transactional(readOnly = true)
    public List<Payment> getAllPendingPayments() {
        return paymentRepository.findAllPendingPayments();
    }

    // Get cash payments
    @Transactional(readOnly = true)
    public List<Payment> getCashPayments() {
        return paymentRepository.findCashPayments();
    }

    // Get today's cash payments
    @Transactional(readOnly = true)
    public List<Payment> getTodaysCashPayments() {
        return paymentRepository.findTodaysCashPayments(LocalDateTime.now());
    }

    // Get today's cash revenue
    @Transactional(readOnly = true)
    public BigDecimal getTodaysCashRevenue() {
        return paymentRepository.getTodaysCashRevenue(LocalDateTime.now());
    }

    // Get total cash revenue
    @Transactional(readOnly = true)
    public BigDecimal getTotalCashRevenue() {
        return paymentRepository.getTotalCashRevenue();
    }

    // Count pending payments
    @Transactional(readOnly = true)
    public Long countPendingPayments() {
        return paymentRepository.countPendingPayments();
    }

    // Count today's cash payments
    @Transactional(readOnly = true)
    public Long countTodaysCashPayments() {
        return paymentRepository.countTodaysCashPayments(LocalDateTime.now());
    }

    // Search pending payments
    @Transactional(readOnly = true)
    public List<Payment> searchPendingPayments(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return getAllPendingPayments();
        }
        return paymentRepository.searchPendingPayments(searchTerm.trim());
    }

    // Get Payment by payment code (for PayHere integration)
    @Transactional(readOnly = true)
    public Payment getPaymentByCode(String paymentCode) {
        return paymentRepository.findByPaymentCode(paymentCode)
                .orElseThrow(() -> new RuntimeException("Payment not found with code: " + paymentCode));
    }

    // Update payment (for PayHere webhook updates)
    @Transactional
    public Payment updatePayment(Payment payment) {
        payment.setUpdatedAt(LocalDateTime.now());
        return paymentRepository.save(payment);
    }
}