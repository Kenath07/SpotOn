package com.SpotOn.repository;

import com.SpotOn.model.LotPricing;
import com.SpotOn.model.ParkingLot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LotPricingRepository extends JpaRepository<LotPricing, Long> {

    List<LotPricing> findByParkingLotAndActiveTrue(ParkingLot parkingLot);

    Optional<LotPricing> findByParkingLotAndVipSectionAndActiveTrue(ParkingLot parkingLot, boolean vipSection);

    @Query("SELECT lp FROM LotPricing lp WHERE lp.parkingLot.id = :lotId AND lp.vipSection = :vipSection AND lp.active = true")
    Optional<LotPricing> findActivePricingByLotAndSection(@Param("lotId") Long lotId, @Param("vipSection") boolean vipSection);

    List<LotPricing> findByActiveTrue();

    boolean existsByParkingLotAndVipSection(ParkingLot parkingLot, boolean vipSection);

    @Query("SELECT lp FROM LotPricing lp WHERE lp.parkingLot = :parkingLot AND lp.vipSection = :vipSection")
    Optional<LotPricing> findByParkingLotAndVipSection(@Param("parkingLot") ParkingLot parkingLot, @Param("vipSection") boolean vipSection);

    List<LotPricing> findByParkingLotId(Long parkingLotId);

    @Modifying
    @Query("DELETE FROM LotPricing lp WHERE lp.parkingLot.id = :lotId")
    void deleteByParkingLotId(@Param("lotId") Long lotId);

    boolean existsByParkingLotId(Long parkingLotId);
}
