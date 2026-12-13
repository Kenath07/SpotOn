package com.SpotOn.repository;

import com.SpotOn.model.DiscountCoupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DiscountCouponRepository extends JpaRepository<DiscountCoupon, Long> {

    Optional<DiscountCoupon> findByCouponCodeAndActiveTrue(String couponCode);

    List<DiscountCoupon> findByActiveTrue();

    @Query("SELECT dc FROM DiscountCoupon dc WHERE dc.active = true AND dc.validFrom <= :today AND dc.validUntil >= :today AND (dc.usageLimit IS NULL OR dc.timesUsed < dc.usageLimit)")
    List<DiscountCoupon> findValidCoupons(@Param("today") LocalDate today);

    @Query("SELECT dc FROM DiscountCoupon dc WHERE dc.couponCode = :couponCode AND dc.active = true AND dc.validFrom <= :today AND dc.validUntil >= :today AND (dc.usageLimit IS NULL OR dc.timesUsed < dc.usageLimit)")
    Optional<DiscountCoupon> findValidCouponByCode(@Param("couponCode") String couponCode, @Param("today") LocalDate today);

    boolean existsByCouponCode(String couponCode);

    @Query("SELECT dc FROM DiscountCoupon dc WHERE dc.validUntil < :today")
    List<DiscountCoupon> findExpiredCoupons(@Param("today") LocalDate today);

    @Query("SELECT dc FROM DiscountCoupon dc WHERE dc.usageLimit IS NOT NULL AND dc.timesUsed >= dc.usageLimit")
    List<DiscountCoupon> findUsedUpCoupons();
}
