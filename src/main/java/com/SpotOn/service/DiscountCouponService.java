package com.SpotOn.service;

import com.SpotOn.model.DiscountCoupon;
import com.SpotOn.repository.DiscountCouponRepository;
import com.SpotOn.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class DiscountCouponService {

    private static final Logger logger = LoggerFactory.getLogger(DiscountCouponService.class);

    @Autowired
    private DiscountCouponRepository discountCouponRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailService emailService;

    public List<DiscountCoupon> getAllCoupons() {
        return discountCouponRepository.findAll();
    }

    public Optional<DiscountCoupon> getCouponById(Long id) {
        return discountCouponRepository.findById(id);
    }

    public Optional<DiscountCoupon> getCouponByCode(String couponCode) {
        return discountCouponRepository.findByCouponCodeAndActiveTrue(couponCode.toUpperCase());
    }

    public DiscountCoupon createCoupon(DiscountCoupon discountCoupon) {
        // Check if coupon code already exists
        if (discountCouponRepository.existsByCouponCode(discountCoupon.getCouponCode())) {
            throw new RuntimeException("Coupon code already exists. Please use a different code.");
        }

        // Validate dates
        if (discountCoupon.getValidUntil().isBefore(discountCoupon.getValidFrom())) {
            throw new RuntimeException("Valid until date cannot be before valid from date.");
        }

        return discountCouponRepository.save(discountCoupon);
    }

    public DiscountCoupon createCouponWithNotification(DiscountCoupon discountCoupon, boolean sendEmailToUsers) {
        // Create the coupon first
        DiscountCoupon savedCoupon = createCoupon(discountCoupon);
        
        // Send emails to all users if requested
        if (sendEmailToUsers) {
            try {
                sendDiscountNotificationToAllUsers(savedCoupon);
            } catch (Exception e) {
                // Log the error but don't fail the coupon creation
                System.err.println("Failed to send discount notification emails: " + e.getMessage());
            }
        }
        
        return savedCoupon;
    }

    private void sendDiscountNotificationToAllUsers(DiscountCoupon coupon) {
        // Get all active users
        var users = userRepository.findAll()
                .stream()
                .filter(user -> user.getEmail() != null && !user.getEmail().isEmpty())
                .toList();

        // Send email to all users at once
        try {
            emailService.sendDiscountCodeEmail(coupon, users);
        } catch (Exception e) {
            // Log email failure
            System.err.println("Failed to send discount emails: " + e.getMessage());
        }
    }

    public DiscountCoupon updateCoupon(Long id, DiscountCoupon updatedCoupon) {
        return discountCouponRepository.findById(id)
                .map(coupon -> {
                    // Don't allow changing coupon code if it's been used
                    if (coupon.getTimesUsed() > 0 && !coupon.getCouponCode().equals(updatedCoupon.getCouponCode())) {
                        throw new RuntimeException("Cannot change coupon code for a coupon that has been used.");
                    }

                    // Check if new coupon code already exists (if changed)
                    if (!coupon.getCouponCode().equals(updatedCoupon.getCouponCode())
                            && discountCouponRepository.existsByCouponCode(updatedCoupon.getCouponCode())) {
                        throw new RuntimeException("Coupon code already exists. Please use a different code.");
                    }

                    // Validate dates
                    if (updatedCoupon.getValidUntil().isBefore(updatedCoupon.getValidFrom())) {
                        throw new RuntimeException("Valid until date cannot be before valid from date.");
                    }

                    coupon.setCouponCode(updatedCoupon.getCouponCode());
                    coupon.setDescription(updatedCoupon.getDescription());
                    coupon.setDiscountType(updatedCoupon.getDiscountType());
                    coupon.setDiscountValue(updatedCoupon.getDiscountValue());
                    coupon.setMinimumAmount(updatedCoupon.getMinimumAmount());
                    coupon.setMaximumDiscount(updatedCoupon.getMaximumDiscount());
                    coupon.setUsageLimit(updatedCoupon.getUsageLimit());
                    coupon.setValidFrom(updatedCoupon.getValidFrom());
                    coupon.setValidUntil(updatedCoupon.getValidUntil());
                    coupon.setActive(updatedCoupon.isActive());

                    return discountCouponRepository.save(coupon);
                })
                .orElseThrow(() -> new RuntimeException("Coupon not found with id: " + id));
    }

    public void deleteCoupon(Long id) {
        DiscountCoupon coupon = discountCouponRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Coupon not found with id: " + id));

        // Allow deletion of used coupons - just log the action for audit purposes
        if (coupon.getTimesUsed() > 0) {
            logger.info("Deleting used coupon '{}' (ID: {}) - Times used: {}", 
                coupon.getCouponCode(), id, coupon.getTimesUsed());
        }

        discountCouponRepository.deleteById(id);
        logger.info("Successfully deleted coupon '{}' (ID: {})", coupon.getCouponCode(), id);
    }

    public int deleteAllUsedCoupons() {
        List<DiscountCoupon> usedCoupons = discountCouponRepository.findAll()
                .stream()
                .filter(coupon -> coupon.getTimesUsed() > 0)
                .toList();
        
        int deletedCount = usedCoupons.size();
        
        if (deletedCount > 0) {
            logger.info("Deleting {} used coupons", deletedCount);
            usedCoupons.forEach(coupon -> {
                logger.info("Deleting used coupon '{}' (ID: {}) - Times used: {}", 
                    coupon.getCouponCode(), coupon.getId(), coupon.getTimesUsed());
                discountCouponRepository.deleteById(coupon.getId());
            });
            logger.info("Successfully deleted {} used coupons", deletedCount);
        }
        
        return deletedCount;
    }

    public void toggleCouponStatus(Long id) {
        discountCouponRepository.findById(id)
                .map(coupon -> {
                    coupon.setActive(!coupon.isActive());
                    return discountCouponRepository.save(coupon);
                })
                .orElseThrow(() -> new RuntimeException("Coupon not found with id: " + id));
    }

    public Optional<DiscountCoupon> validateCoupon(String couponCode, BigDecimal amount) {
        try {
            System.out.println("Validating coupon: " + couponCode + " for amount: " + amount);
            
            // Check if couponCode is null or empty
            if (couponCode == null || couponCode.trim().isEmpty()) {
                System.out.println("Coupon code is null or empty");
                return Optional.empty();
            }
            
            // First check if coupon exists and is active
            Optional<DiscountCoupon> couponOpt = discountCouponRepository.findValidCouponByCode(
                    couponCode.toUpperCase(), LocalDate.now());

            if (couponOpt.isEmpty()) {
                System.out.println("Coupon not found or invalid: " + couponCode);
                return Optional.empty();
            }

            DiscountCoupon coupon = couponOpt.get();
            System.out.println("Found coupon: " + coupon.getCouponCode() + ", Active: " + coupon.isActive() + 
                             ", Valid from: " + coupon.getValidFrom() + ", Valid until: " + coupon.getValidUntil() +
                             ", Times used: " + coupon.getTimesUsed() + ", Usage limit: " + coupon.getUsageLimit());

            // Check minimum amount requirement
            if (coupon.getMinimumAmount() != null && amount.compareTo(coupon.getMinimumAmount()) < 0) {
                System.out.println("Amount " + amount + " is below minimum required: " + coupon.getMinimumAmount());
                return Optional.empty();
            }

            System.out.println("Coupon validation successful for: " + couponCode);
            return couponOpt;
        } catch (Exception e) {
            System.err.println("Error validating coupon " + couponCode + ": " + e.getMessage());
            e.printStackTrace();
            return Optional.empty();
        }
    }

    public BigDecimal applyCoupon(String couponCode, BigDecimal amount) {
        Optional<DiscountCoupon> couponOpt = validateCoupon(couponCode, amount);

        if (couponOpt.isEmpty()) {
            throw new RuntimeException("Invalid or expired coupon code.");
        }

        DiscountCoupon coupon = couponOpt.get();
        BigDecimal discount = coupon.calculateDiscount(amount);

        // Increment usage count
        coupon.setTimesUsed(coupon.getTimesUsed() + 1);
        discountCouponRepository.save(coupon);

        return discount;
    }

    // Method to increment usage count for already validated coupon (used after payment completion)
    public void incrementCouponUsage(Long couponId) {
        DiscountCoupon coupon = discountCouponRepository.findById(couponId)
                .orElseThrow(() -> new RuntimeException("Coupon not found with id: " + couponId));
        
        coupon.setTimesUsed(coupon.getTimesUsed() + 1);
        discountCouponRepository.save(coupon);
    }

    public List<DiscountCoupon> getValidCoupons() {
        return discountCouponRepository.findValidCoupons(LocalDate.now());
    }

    public List<DiscountCoupon> getActiveCoupons() {
        return discountCouponRepository.findByActiveTrue();
    }

    public void cleanupExpiredCoupons() {
        List<DiscountCoupon> expiredCoupons = discountCouponRepository.findExpiredCoupons(LocalDate.now());
        for (DiscountCoupon coupon : expiredCoupons) {
            coupon.setActive(false);
        }
        discountCouponRepository.saveAll(expiredCoupons);
    }
}
