package com.SpotOn.service;

import com.SpotOn.model.LoyaltyPoints;
import com.SpotOn.model.User;
import com.SpotOn.repository.LoyaltyPointsRepository;
import com.SpotOn.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class LoyaltyManagerService {
    
    private static final long POINTS_PER_BOOKING = 5L;
    
    @Autowired
    private LoyaltyPointsRepository loyaltyPointsRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private EmailService emailService;
    
    /**
     * Award free points to a user
     */
    public LoyaltyPoints awardFreePoints(Long userId, Long points) {
        return awardFreePoints(userId, points, null);
    }

    /**
     * Award free points to a user with custom reason
     */
    public LoyaltyPoints awardFreePoints(Long userId, Long points, String customReason) {
        if (points < POINTS_PER_BOOKING) {
            throw new IllegalArgumentException("Minimum points to award is " + POINTS_PER_BOOKING);
        }

        if (points % POINTS_PER_BOOKING != 0) {
            throw new IllegalArgumentException("Points must be in multiples of " + POINTS_PER_BOOKING);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String reason = (customReason != null && !customReason.trim().isEmpty())
                ? "ADMIN_AWARDED: " + customReason
                : "ADMIN_AWARDED";

        // Check if user already has ACTIVE loyalty points
        List<LoyaltyPoints> activePoints = loyaltyPointsRepository.findByUserAndIsActiveTrue(user);
        System.out.println("DEBUG: awardFreePoints - Found active points for user " + user.getId() + ": " + activePoints.size());

        LoyaltyPoints loyaltyPoints;
        if (!activePoints.isEmpty()) {
            // Use the most recent active record
            loyaltyPoints = activePoints.get(0);
            System.out.println("DEBUG: awardFreePoints - Updating existing active points ID: " + loyaltyPoints.getId());
            loyaltyPoints.addPoints(points, reason);
        } else {
            System.out.println("DEBUG: awardFreePoints - Creating new loyalty points record");
            loyaltyPoints = new LoyaltyPoints(user, points, reason);
        }

        loyaltyPoints = loyaltyPointsRepository.save(loyaltyPoints);
        System.out.println("DEBUG: awardFreePoints - Saved loyalty points ID: " + loyaltyPoints.getId() + " with isActive: " + loyaltyPoints.getIsActive());

        // Send notification email to user
        emailService.sendLoyaltyPointsNotification(user, points);

        return loyaltyPoints;
    }
    
    /**
     * Get total remaining points for a user
     */
    public Long getUserRemainingPoints(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        return loyaltyPointsRepository.getTotalRemainingPoints(user);
    }
    
    /**
     * Use points for a booking
     */
    public void usePointsForBooking(Long userId, Long points) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Long availablePoints = loyaltyPointsRepository.getTotalRemainingPoints(user);
        
        if (points > availablePoints) {
            throw new IllegalArgumentException("Insufficient loyalty points. Available: " + availablePoints);
        }
        
        // Get the latest loyalty points record and use points from it
        Optional<LoyaltyPoints> loyaltyPointsOpt = loyaltyPointsRepository.findFirstByUserOrderByCreatedAtDesc(user);
        
        if (loyaltyPointsOpt.isPresent()) {
            LoyaltyPoints loyaltyPoints = loyaltyPointsOpt.get();
            loyaltyPoints.usePoints(points);
            loyaltyPointsRepository.save(loyaltyPoints);
        } else {
            throw new RuntimeException("No loyalty points found for user");
        }
    }
    
    /**
     * Get top bookers for a given period
     */
    public List<Map<String, Object>> getTopBookers(String period, int limit) {
        List<Object[]> results;
        
        switch (period.toLowerCase()) {
            case "daily":
                results = loyaltyPointsRepository.getTopBookersDaily(limit);
                break;
            case "weekly":
                results = loyaltyPointsRepository.getTopBookersWeekly(limit);
                break;
            case "monthly":
                results = loyaltyPointsRepository.getTopBookersMonthly(limit);
                break;
            case "yearly":
                results = loyaltyPointsRepository.getTopBookersYearly(limit);
                break;
            default:
                results = loyaltyPointsRepository.getTopBookersAllTime(limit);
        }
        
        return results.stream()
                .map(row -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("userId", row[0]);
                    map.put("username", row[1]);
                    map.put("fullName", row[2]);
                    map.put("email", row[3]);
                    map.put("bookingCount", ((Number) row[4]).longValue());
                    return map;
                })
                .collect(Collectors.toList());
    }
    
    /**
     * Get all loyalty points with user details
     */
    public List<Map<String, Object>> getAllLoyaltyPointsHistory() {
        List<LoyaltyPoints> pointsList = loyaltyPointsRepository.getAllActivePointsHistory();
        System.out.println("DEBUG: Total loyalty points fetched from DB: " + pointsList.size());
        
        List<Map<String, Object>> result = pointsList.stream()
                .filter(lp -> {
                    boolean hasUser = lp.getUser() != null;
                    if (!hasUser) {
                        System.out.println("DEBUG: Filtering out record with null user, ID: " + lp.getId());
                    }
                    return hasUser;
                })
                .map(lp -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", lp.getId());
                    map.put("userId", lp.getUser().getId());
                    map.put("username", lp.getUser().getUsername());
                    map.put("fullName", lp.getUser().getFullName());
                    map.put("email", lp.getUser().getEmail());
                    map.put("totalPoints", lp.getTotalPoints());
                    map.put("usedPoints", lp.getUsedPoints());
                    map.put("remainingPoints", lp.getRemainingPoints());
                    map.put("pointsReason", lp.getPointsReason());
                    map.put("createdAt", lp.getCreatedAt());
                    return map;
                })
                .collect(Collectors.toList());
        
        System.out.println("DEBUG: Final result size after filtering: " + result.size());
        result.forEach(r -> System.out.println("DEBUG: Result entry - " + r));
        return result;
    }
    
    /**
     * Search loyalty points history by username, full name, or email
     */
    public List<Map<String, Object>> searchLoyaltyPointsHistory(String searchTerm) {
        List<Map<String, Object>> allHistory = getAllLoyaltyPointsHistory();
        String term = searchTerm.toLowerCase().trim();
        return allHistory.stream()
                .filter(map -> {
                    String username = ((String) map.getOrDefault("username", "")).toLowerCase();
                    String fullName = ((String) map.getOrDefault("fullName", "")).toLowerCase();
                    String email = ((String) map.getOrDefault("email", "")).toLowerCase();
                    return username.contains(term) || fullName.contains(term) || email.contains(term);
                })
                .collect(Collectors.toList());
    }

    /**
     * Get loyalty points history filtered by reason type
     */
    public List<Map<String, Object>> getLoyaltyPointsHistoryByReason(String reason) {
        List<Map<String, Object>> allHistory = getAllLoyaltyPointsHistory();
        return allHistory.stream()
                .filter(map -> reason.equalsIgnoreCase((String) map.getOrDefault("pointsReason", "")))
                .collect(Collectors.toList());
    }

    /**
     * Search top bookers by username, full name, or email
     */
    public List<Map<String, Object>> searchTopBookers(String period, int limit, String searchTerm) {
        List<Map<String, Object>> topBookers = getTopBookers(period, limit);
        String term = searchTerm.toLowerCase().trim();
        return topBookers.stream()
                .filter(map -> {
                    String username = ((String) map.getOrDefault("username", "")).toLowerCase();
                    String fullName = ((String) map.getOrDefault("fullName", "")).toLowerCase();
                    String email = ((String) map.getOrDefault("email", "")).toLowerCase();
                    return username.contains(term) || fullName.contains(term) || email.contains(term);
                })
                .collect(Collectors.toList());
    }

    /**
     * Get loyalty points history filtered by date range
     */
    public List<Map<String, Object>> getLoyaltyPointsHistoryByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        List<Map<String, Object>> allHistory = getAllLoyaltyPointsHistory();
        return allHistory.stream()
                .filter(map -> {
                    LocalDateTime createdAt = (LocalDateTime) map.get("createdAt");
                    return createdAt != null && !createdAt.isBefore(startDate) && !createdAt.isAfter(endDate);
                })
                .collect(Collectors.toList());
    }

    /**
     * Get loyalty points for a specific user
     */
    public Map<String, Object> getUserLoyaltyInfo(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<LoyaltyPoints> pointsList = loyaltyPointsRepository.findByUserAndIsActiveTrue(user);
        
        long totalEarned = 0;
        long totalUsed = 0;
        long remaining = loyaltyPointsRepository.getTotalRemainingPoints(user);
        
        if (!pointsList.isEmpty()) {
            LoyaltyPoints latestRecord = pointsList.get(0);
            totalEarned = latestRecord.getTotalPoints();
            totalUsed = latestRecord.getUsedPoints();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("username", user.getUsername());
        result.put("fullName", user.getFullName());
        result.put("email", user.getEmail());
        result.put("totalEarned", totalEarned);
        result.put("totalUsed", totalUsed);
        result.put("remainingPoints", remaining);
        result.put("pointsList", pointsList);
        
        return result;
    }
    
    /**
     * Get dashboard statistics
     */
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsersWithLoyalty", loyaltyPointsRepository.countUsersWithLoyaltyPoints());
        stats.put("pointsAwardedThisMonth", loyaltyPointsRepository.getPointsAwardedThisMonth());
        stats.put("pointsUsedToday", loyaltyPointsRepository.getPointsUsedToday());
        return stats;
    }

    /**
     * Update loyalty points
     */
    public void updateLoyaltyPoints(Long pointsId, Long totalPoints, Long usedPoints) {
        LoyaltyPoints loyaltyPoints = loyaltyPointsRepository.findById(pointsId)
                .orElseThrow(() -> new RuntimeException("Loyalty points record not found"));
        
        if (totalPoints < 0) {
            throw new IllegalArgumentException("Total points cannot be negative");
        }
        if (usedPoints < 0 || usedPoints > totalPoints) {
            throw new IllegalArgumentException("Used points must be between 0 and total points");
        }
        
        loyaltyPoints.setTotalPoints(totalPoints);
        loyaltyPoints.setUsedPoints(usedPoints);
        loyaltyPoints.setRemainingPoints(totalPoints - usedPoints);
        loyaltyPointsRepository.save(loyaltyPoints);
    }

    /**
     * Delete loyalty points record
     */
    public void deleteLoyaltyPoints(Long pointsId) {
        LoyaltyPoints loyaltyPoints = loyaltyPointsRepository.findById(pointsId)
                .orElseThrow(() -> new RuntimeException("Loyalty points record not found"));
        
        // Soft delete by marking as inactive
        loyaltyPoints.setIsActive(false);
        loyaltyPointsRepository.save(loyaltyPoints);
    }
}
