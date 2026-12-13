package com.SpotOn.service;

import com.SpotOn.dto.FeedbackDTO;
import com.SpotOn.dto.FeedbackResponseDTO;
import com.SpotOn.model.Feedback;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.repository.FeedbackRepository;
import com.SpotOn.repository.ReservationRepository;
import com.SpotOn.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class FeedbackService {

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Submit feedback for a completed reservation
     */
    public FeedbackDTO submitFeedback(Long userId, FeedbackDTO feedbackDTO) {
        // Validate user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Validate reservation exists and belongs to user
        Reservation reservation = reservationRepository.findById(feedbackDTO.getReservationId())
                .orElseThrow(() -> new RuntimeException("Reservation not found"));

        if (!reservation.getUser().getId().equals(userId)) {
            throw new RuntimeException("Reservation does not belong to the user");
        }

        // Check if reservation is completed
        if (!reservation.isCompleted()) {
            throw new RuntimeException("Can only provide feedback for completed reservations");
        }

        // Check if feedback already exists for this reservation
        if (feedbackRepository.existsByReservationId(reservation.getId())) {
            throw new RuntimeException("Feedback already exists for this reservation");
        }

        // Create and save feedback
        Feedback feedback = new Feedback(
                reservation,
                user,
                feedbackDTO.getRating(),
                feedbackDTO.getTitle(),
                feedbackDTO.getComment(),
                feedbackDTO.getCategory()
        );

        feedback = feedbackRepository.save(feedback);
        return FeedbackDTO.fromEntity(feedback);
    }

    /**
     * Get feedback by reservation ID
     */
    @Transactional(readOnly = true)
    public Optional<FeedbackDTO> getFeedbackByReservation(Long reservationId) {
        return feedbackRepository.findByReservationId(reservationId)
                .map(FeedbackDTO::fromEntity);
    }

    /**
     * Get all feedback by user
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getFeedbackByUser(Long userId) {
        return feedbackRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all feedback with pagination (for admin)
     */
    @Transactional(readOnly = true)
    public Page<FeedbackDTO> getAllFeedback(Pageable pageable) {
        return feedbackRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(FeedbackDTO::fromEntity);
    }

    /**
     * Get all feedback without pagination (for admin)
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getAllFeedback() {
        return feedbackRepository.findAll()
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Search feedback by keyword
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> searchFeedback(String keyword) {
        return feedbackRepository.searchByKeyword(keyword)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get feedback by rating
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getFeedbackByRating(Integer rating) {
        return feedbackRepository.findByRatingOrderByCreatedAtDesc(rating)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get feedback by category
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getFeedbackByCategory(Feedback.FeedbackCategory category) {
        return feedbackRepository.findByCategoryOrderByCreatedAtDesc(category)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get feedback by parking lot
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getFeedbackByParkingLot(String parkingLotName) {
        return feedbackRepository.findByParkingLotNameOrderByCreatedAtDesc(parkingLotName)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get positive feedback (rating >= 4)
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getPositiveFeedback() {
        return feedbackRepository.getPositiveFeedback()
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get negative feedback (rating <= 2)
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getNegativeFeedback() {
        return feedbackRepository.getNegativeFeedback()
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get recent feedback (last 30 days)
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getRecentFeedback() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        return feedbackRepository.getRecentFeedback(thirtyDaysAgo)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get feedback within date range
     */
    @Transactional(readOnly = true)
    public List<FeedbackDTO> getFeedbackByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return feedbackRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(startDate, endDate)
                .stream()
                .map(FeedbackDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get average rating
     */
    @Transactional(readOnly = true)
    public Double getAverageRating() {
        return feedbackRepository.getAverageRating();
    }

    /**
     * Get average rating by parking lot
     */
    @Transactional(readOnly = true)
    public Double getAverageRatingByParkingLot(String parkingLotName) {
        return feedbackRepository.getAverageRatingByParkingLot(parkingLotName);
    }

    /**
     * Get feedback statistics
     */
    @Transactional(readOnly = true)
    public FeedbackStatistics getFeedbackStatistics() {
        List<Object[]> ratingStats = feedbackRepository.getRatingStatistics();
        List<Object[]> categoryStats = feedbackRepository.getCategoryStatistics();
        Double averageRating = feedbackRepository.getAverageRating();
        long totalCount = feedbackRepository.getTotalFeedbackCount();
        long positiveCount = feedbackRepository.countByRating(5) + feedbackRepository.countByRating(4);
        long negativeCount = feedbackRepository.countByRating(1) + feedbackRepository.countByRating(2);

        return new FeedbackStatistics(ratingStats, categoryStats, averageRating, 
                                    totalCount, positiveCount, negativeCount);
    }

    /**
     * Check if user can provide feedback for a reservation
     */
    @Transactional(readOnly = true)
    public boolean canProvideFeedback(Long userId, Long reservationId) {
        Optional<Reservation> reservationOpt = reservationRepository.findById(reservationId);
        if (!reservationOpt.isPresent()) {
            return false;
        }

        Reservation reservation = reservationOpt.get();

        // Check if reservation belongs to user
        if (!reservation.getUser().getId().equals(userId)) {
            return false;
        }

        // Check if reservation is completed
        if (!reservation.isCompleted()) {
            return false;
        }

        // Check if feedback already exists
        return !feedbackRepository.existsByReservationId(reservationId);
    }

    /**
     * Update feedback for a reservation (client only)
     * Users cannot update feedback that has already been responded to by admin
     */
    public FeedbackDTO updateFeedback(Long feedbackId, Long userId, FeedbackDTO feedbackDTO) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new RuntimeException("Feedback not found"));

        // Verify ownership
        if (!feedback.getUser().getId().equals(userId)) {
            throw new RuntimeException("You can only update your own feedback");
        }

        // Don't allow update if admin has already responded
        if (feedback.hasResponse()) {
            throw new RuntimeException("Cannot update feedback that has already received an admin response");
        }

        // Update fields
        feedback.setRating(feedbackDTO.getRating());
        feedback.setTitle(feedbackDTO.getTitle());
        feedback.setComment(feedbackDTO.getComment());
        feedback.setCategory(feedbackDTO.getCategory());

        feedback = feedbackRepository.save(feedback);
        return FeedbackDTO.fromEntity(feedback);
    }

    /**
     * Delete feedback (admin only)
     */
    public void deleteFeedback(Long feedbackId) {
        if (!feedbackRepository.existsById(feedbackId)) {
            throw new RuntimeException("Feedback not found");
        }
        feedbackRepository.deleteById(feedbackId);
    }

    /**
     * Get feedback by ID
     */
    @Transactional(readOnly = true)
    public Optional<FeedbackDTO> getFeedbackById(Long feedbackId) {
        return feedbackRepository.findById(feedbackId)
                .map(FeedbackDTO::fromEntity);
    }

    /**
     * Respond to feedback (admin only)
     */
    public FeedbackDTO respondToFeedback(Long feedbackId, FeedbackResponseDTO responseDTO) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new RuntimeException("Feedback not found"));

        if (feedback.hasResponse()) {
            throw new RuntimeException("This feedback has already been responded to");
        }

        feedback.respond(responseDTO.getResponse(), responseDTO.getStaffName());
        feedback = feedbackRepository.save(feedback);
        return FeedbackDTO.fromEntity(feedback);
    }

    /**
     * Inner class for feedback statistics
     */
    public static class FeedbackStatistics {
        private final List<Object[]> ratingStatistics;
        private final List<Object[]> categoryStatistics;
        private final Double averageRating;
        private final long totalCount;
        private final long positiveCount;
        private final long negativeCount;

        public FeedbackStatistics(List<Object[]> ratingStatistics, List<Object[]> categoryStatistics,
                                Double averageRating, long totalCount, long positiveCount, long negativeCount) {
            this.ratingStatistics = ratingStatistics;
            this.categoryStatistics = categoryStatistics;
            this.averageRating = averageRating;
            this.totalCount = totalCount;
            this.positiveCount = positiveCount;
            this.negativeCount = negativeCount;
        }

        // Getters
        public List<Object[]> getRatingStatistics() { return ratingStatistics; }
        public List<Object[]> getCategoryStatistics() { return categoryStatistics; }
        public Double getAverageRating() { return averageRating; }
        public long getTotalCount() { return totalCount; }
        public long getPositiveCount() { return positiveCount; }
        public long getNegativeCount() { return negativeCount; }
    }
}