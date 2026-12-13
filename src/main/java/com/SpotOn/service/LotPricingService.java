package com.SpotOn.service;

import com.SpotOn.model.LotPricing;
import com.SpotOn.model.ParkingLot;
import com.SpotOn.repository.LotPricingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class LotPricingService {

    @Autowired
    private LotPricingRepository lotPricingRepository;

    public List<LotPricing> getAllPricings() {
        return lotPricingRepository.findAll();
    }

    public Optional<LotPricing> getPricingById(Long id) {
        return lotPricingRepository.findById(id);
    }

    public LotPricing createPricing(LotPricing lotPricing) {
        // Check if pricing already exists for this lot and section
        if (lotPricingRepository.existsByParkingLotAndVipSection(
                lotPricing.getParkingLot(), lotPricing.isVipSection())) {
            throw new RuntimeException("Pricing already exists for this lot and section. Please update the existing pricing instead.");
        }

        return lotPricingRepository.save(lotPricing);
    }

    public LotPricing updatePricing(Long id, LotPricing updatedPricing) {
        return lotPricingRepository.findById(id)
                .map(pricing -> {
                    pricing.setHourlyRate(updatedPricing.getHourlyRate());
                    pricing.setActive(updatedPricing.isActive());
                    return lotPricingRepository.save(pricing);
                })
                .orElseThrow(() -> new RuntimeException("Pricing not found with id: " + id));
    }

    public void deletePricing(Long id) {
        if (!lotPricingRepository.existsById(id)) {
            throw new RuntimeException("Pricing not found with id: " + id);
        }
        lotPricingRepository.deleteById(id);
    }

    public Optional<BigDecimal> getHourlyRate(Long lotId, boolean isVipSection) {
        return lotPricingRepository.findActivePricingByLotAndSection(lotId, isVipSection)
                .map(LotPricing::getHourlyRate);
    }

    public List<LotPricing> getPricingsByLot(ParkingLot parkingLot) {
        return lotPricingRepository.findByParkingLotAndActiveTrue(parkingLot);
    }

    public Optional<LotPricing> getPricingByLotAndSection(ParkingLot parkingLot, boolean isVipSection) {
        return lotPricingRepository.findByParkingLotAndVipSectionAndActiveTrue(parkingLot, isVipSection);
    }

    public BigDecimal calculateParkingFee(Long lotId, boolean isVipSection, int hours) {
        Optional<BigDecimal> hourlyRateOpt = getHourlyRate(lotId, isVipSection);
        if (hourlyRateOpt.isEmpty()) {
            throw new RuntimeException("No pricing found for the selected lot and section");
        }

        BigDecimal hourlyRate = hourlyRateOpt.get();
        return hourlyRate.multiply(BigDecimal.valueOf(hours));
    }

    public boolean hasPricing(Long lotId, boolean isVipSection) {
        return lotPricingRepository.findActivePricingByLotAndSection(lotId, isVipSection).isPresent();
    }

    public List<LotPricing> getPricingByLotId(Long lotId) {
        return lotPricingRepository.findByParkingLotId(lotId);
    }

    public void deletePricingByLotId(Long lotId) {
        lotPricingRepository.deleteByParkingLotId(lotId);
    }

    public boolean hasPricingForLot(Long lotId) {
        return lotPricingRepository.existsByParkingLotId(lotId);
    }
}
