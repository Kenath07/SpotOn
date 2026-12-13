package com.SpotOn.repository;

import com.SpotOn.model.Feedback;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    // Find feedback by reservation
    Optional<Feedback> findByReservation(Reservation reservation);
    
    // Find feedback by reservation ID
    Optional<Feedback> findByReservationId(Long reservationId);

    // Find all feedback by user
    List<Feedback> findByUserOrderByCreatedAtDesc(User user);
    
    // Find all feedback by user ID
    List<Feedback> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Find feedback by rating
    List<Feedback> findByRatingOrderByCreatedAtDesc(Integer rating);
    
    // Find feedback by rating greater than or equal to
    List<Feedback> findByRatingGreaterThanEqualOrderByCreatedAtDesc(Integer rating);

    // Find feedback by category
    List<Feedback> findByCategoryOrderByCreatedAtDesc(Feedback.FeedbackCategory category);

    // Find feedback by parking lot
    List<Feedback> findByParkingLotNameOrderByCreatedAtDesc(String parkingLotName);

    // Find feedback within date range
    List<Feedback> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime startDate, LocalDateTime endDate);

    // Check if feedback exists for a reservation
    boolean existsByReservationId(Long reservationId);

    // Get all feedback with pagination (for admin)
    Page<Feedback> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // Search feedback by title or comment
    @Query("SELECT f FROM Feedback f WHERE " +
           "LOWER(f.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(f.comment) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY f.createdAt DESC")
    List<Feedback> searchByKeyword(@Param("keyword") String keyword);

    // Get average rating
    @Query("SELECT AVG(f.rating) FROM Feedback f")
    Double getAverageRating();

    // Get average rating by parking lot
    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.parkingLotName = :parkingLotName")
    Double getAverageRatingByParkingLot(@Param("parkingLotName") String parkingLotName);

    // Get feedback statistics
    @Query("SELECT f.rating, COUNT(f) FROM Feedback f GROUP BY f.rating ORDER BY f.rating")
    List<Object[]> getRatingStatistics();

    // Get category statistics
    @Query("SELECT f.category, COUNT(f) FROM Feedback f GROUP BY f.category ORDER BY COUNT(f) DESC")
    List<Object[]> getCategoryStatistics();

    // Get recent feedback (last 30 days)
    @Query("SELECT f FROM Feedback f WHERE f.createdAt >= :thirtyDaysAgo ORDER BY f.createdAt DESC")
    List<Feedback> getRecentFeedback(@Param("thirtyDaysAgo") LocalDateTime thirtyDaysAgo);

    // Get positive feedback (rating >= 4)
    @Query("SELECT f FROM Feedback f WHERE f.rating >= 4 ORDER BY f.createdAt DESC")
    List<Feedback> getPositiveFeedback();

    // Get negative feedback (rating <= 2)
    @Query("SELECT f FROM Feedback f WHERE f.rating <= 2 ORDER BY f.createdAt DESC")
    List<Feedback> getNegativeFeedback();

    // Count feedback by rating
    long countByRating(Integer rating);

    // Count feedback by category
    long countByCategory(Feedback.FeedbackCategory category);

    // Count total feedback
    @Query("SELECT COUNT(f) FROM Feedback f")
    long getTotalFeedbackCount();
}