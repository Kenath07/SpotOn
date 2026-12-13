package com.SpotOn.repository;

import com.SpotOn.model.ParkingLot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ParkingLotRepository extends JpaRepository<ParkingLot, Long> {
    
    // Find only active lots
    List<ParkingLot> findByIsActiveTrue();
    
    // Find all lots (including inactive ones) - for admin management
    List<ParkingLot> findAll();
    
    // Custom query to check if location and floor combination exists 
    @Query("SELECT COUNT(p) FROM ParkingLot p WHERE p.location = :location AND p.floorLevel = :floorLevel AND p.id != :excludeId")
    int countByLocationAndFloorLevelExcludingId(@Param("location") String location, 
                                              @Param("floorLevel") String floorLevel, 
                                              @Param("excludeId") Long excludeId);

    // Remove soft delete related queries since we're doing hard delete
    List<ParkingLot> findByLocationContainingIgnoreCase(String location);

    @Query("SELECT p FROM ParkingLot p WHERE p.location = :location ORDER BY p.floorLevel ASC")
    List<ParkingLot> findByLocationOrderByFloorLevel(String location);

    boolean existsByLocationAndFloorLevel(String location, String floorLevel);
    
    // Check if active (non-deleted) lot exists at location and floor level
    @Query("SELECT COUNT(p) > 0 FROM ParkingLot p WHERE p.location = :location AND p.floorLevel = :floorLevel AND (p.isDeleted IS NULL OR p.isDeleted = false)")
    boolean existsActiveByLocationAndFloorLevel(@Param("location") String location, @Param("floorLevel") String floorLevel);

    @Query("SELECT p FROM ParkingLot p WHERE p.lotStatus = 'AVAILABLE'")
    List<ParkingLot> findAvailableLots();

    @Query("SELECT COUNT(p) FROM ParkingLot p")
    long countActiveLots(); 

    @Query("SELECT COALESCE(SUM(p.totalSlots), 0) FROM ParkingLot p")
    Long getTotalCapacityOfActiveLots(); 
}
