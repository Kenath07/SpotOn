package com.SpotOn.repository;

import com.SpotOn.model.LoyaltyPoints;
import com.SpotOn.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoyaltyPointsRepository extends JpaRepository<LoyaltyPoints, Long> {
    
    // Find all loyalty points for a user
    List<LoyaltyPoints> findByUser(User user);
    
    // Find active loyalty points for a user - MUST sort by created_at DESC to get most recent first
    @Query("SELECT lp FROM LoyaltyPoints lp WHERE lp.user = :user AND lp.isActive = true ORDER BY lp.createdAt DESC")
    List<LoyaltyPoints> findByUserAndIsActiveTrue(@Param("user") User user);
    
    // Find first loyalty record for a user
    Optional<LoyaltyPoints> findFirstByUserOrderByCreatedAtDesc(User user);
    
    // Get total remaining points for a user
    @Query("SELECT COALESCE(SUM(lp.remainingPoints), 0) FROM LoyaltyPoints lp WHERE lp.user = :user AND lp.isActive = true")
    Long getTotalRemainingPoints(@Param("user") User user);
    
    // Get top bookers by reservation count (Daily)
    @Query(value = """
        SELECT u.id, u.username, u.full_name, u.email, COUNT(r.id) as booking_count
        FROM users u
        LEFT JOIN reservations r ON u.id = r.user_id 
        WHERE DATE(r.created_at) = CURDATE()
        GROUP BY u.id, u.username, u.full_name, u.email
        ORDER BY booking_count DESC
        LIMIT :limit
    """, nativeQuery = true)
    List<Object[]> getTopBookersDaily(@Param("limit") int limit);
    
    // Get top bookers by reservation count (Weekly)
    @Query(value = """
        SELECT u.id, u.username, u.full_name, u.email, COUNT(r.id) as booking_count
        FROM users u
        LEFT JOIN reservations r ON u.id = r.user_id 
        WHERE YEARWEEK(r.created_at) = YEARWEEK(CURDATE())
        GROUP BY u.id, u.username, u.full_name, u.email
        ORDER BY booking_count DESC
        LIMIT :limit
    """, nativeQuery = true)
    List<Object[]> getTopBookersWeekly(@Param("limit") int limit);
    
    // Get top bookers by reservation count (Monthly)
    @Query(value = """
        SELECT u.id, u.username, u.full_name, u.email, COUNT(r.id) as booking_count
        FROM users u
        LEFT JOIN reservations r ON u.id = r.user_id 
        WHERE YEAR(r.created_at) = YEAR(CURDATE()) AND MONTH(r.created_at) = MONTH(CURDATE())
        GROUP BY u.id, u.username, u.full_name, u.email
        ORDER BY booking_count DESC
        LIMIT :limit
    """, nativeQuery = true)
    List<Object[]> getTopBookersMonthly(@Param("limit") int limit);
    
    // Get top bookers by reservation count (Yearly)
    @Query(value = """
        SELECT u.id, u.username, u.full_name, u.email, COUNT(r.id) as booking_count
        FROM users u
        LEFT JOIN reservations r ON u.id = r.user_id 
        WHERE YEAR(r.created_at) = YEAR(CURDATE())
        GROUP BY u.id, u.username, u.full_name, u.email
        ORDER BY booking_count DESC
        LIMIT :limit
    """, nativeQuery = true)
    List<Object[]> getTopBookersYearly(@Param("limit") int limit);
    
    // Get top bookers by reservation count (All time)
    @Query(value = """
        SELECT u.id, u.username, u.full_name, u.email, COUNT(r.id) as booking_count
        FROM users u
        LEFT JOIN reservations r ON u.id = r.user_id 
        GROUP BY u.id, u.username, u.full_name, u.email
        ORDER BY booking_count DESC
        LIMIT :limit
    """, nativeQuery = true)
    List<Object[]> getTopBookersAllTime(@Param("limit") int limit);
    
    // Get all loyalty points with history
    @Query("SELECT lp FROM LoyaltyPoints lp WHERE lp.isActive = true ORDER BY lp.createdAt DESC")
    List<LoyaltyPoints> getAllActivePointsHistory();
    
    // Dashboard statistics - Count users with loyalty points
    @Query("SELECT COUNT(DISTINCT lp.user) FROM LoyaltyPoints lp WHERE lp.isActive = true")
    Long countUsersWithLoyaltyPoints();
    
    // Dashboard statistics - Points awarded this month
    @Query("SELECT COALESCE(SUM(lp.totalPoints), 0) FROM LoyaltyPoints lp WHERE lp.isActive = true AND lp.pointsReason = 'ADMIN_AWARDED' AND YEAR(lp.createdAt) = YEAR(CURRENT_DATE) AND MONTH(lp.createdAt) = MONTH(CURRENT_DATE)")
    Long getPointsAwardedThisMonth();
    
    // Dashboard statistics - Points used today
    @Query("SELECT COALESCE(SUM(lp.usedPoints), 0) FROM LoyaltyPoints lp WHERE lp.isActive = true AND CAST(lp.updatedAt AS date) = CURRENT_DATE")
    Long getPointsUsedToday();
}
