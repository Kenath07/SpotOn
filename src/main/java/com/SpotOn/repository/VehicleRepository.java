package com.SpotOn.repository;

import com.SpotOn.model.User;
import com.SpotOn.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    /**
     * Find all active vehicles for a specific user
     */
    List<Vehicle> findByUserAndIsActiveTrue(User user);

    /**
     * Find all vehicles for a specific user (including inactive)
     */
    List<Vehicle> findByUser(User user);

    /**
     * Find vehicle by license plate
     */
    Optional<Vehicle> findByLicensePlateAndIsActiveTrue(String licensePlate);

    /**
     * Check if a license plate already exists for active vehicles
     */
    boolean existsByLicensePlateAndIsActiveTrue(String licensePlate);

    /**
     * Check if a license plate exists (including inactive vehicles)
     */
    boolean existsByLicensePlate(String licensePlate);

    /**
     * Find all active vehicles
     */
    List<Vehicle> findByIsActiveTrue();

    /**
     * Find vehicles by type for a specific user
     */
    @Query("SELECT v FROM Vehicle v WHERE v.user = :user AND v.vehicleType = :vehicleType AND v.isActive = true")
    List<Vehicle> findByUserAndVehicleType(@Param("user") User user, @Param("vehicleType") Vehicle.VehicleType vehicleType);

    /**
     * Count total vehicles for a user
     */
    long countByUserAndIsActiveTrue(User user);

    /**
     * Find vehicles by brand for a user
     */
    List<Vehicle> findByUserAndBrandContainingIgnoreCaseAndIsActiveTrue(User user, String brand);

    /**
     * Find vehicles by model for a user
     */
    List<Vehicle> findByUserAndModelContainingIgnoreCaseAndIsActiveTrue(User user, String model);

    /**
     * Custom query to find vehicles with their specific type information
     */
    @Query("SELECT v FROM Vehicle v LEFT JOIN FETCH v.user WHERE v.id = :id AND v.isActive = true")
    Optional<Vehicle> findByIdWithUser(@Param("id") Long id);
}
