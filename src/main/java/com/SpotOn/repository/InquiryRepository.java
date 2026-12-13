package com.SpotOn.repository;

import com.SpotOn.model.Inquiry;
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
public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

    // Find by ticket number
    Optional<Inquiry> findByTicketNumber(String ticketNumber);

    // Find all inquiries by user
    List<Inquiry> findByUserOrderByCreatedAtDesc(User user);
    
    // Find all inquiries by user ID
    List<Inquiry> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Find inquiries by status
    List<Inquiry> findByStatusOrderByCreatedAtDesc(Inquiry.InquiryStatus status);
    
    // Find inquiries by status with pagination
    Page<Inquiry> findByStatusOrderByCreatedAtDesc(Inquiry.InquiryStatus status, Pageable pageable);

    // Find inquiries by category
    List<Inquiry> findByCategoryOrderByCreatedAtDesc(Inquiry.InquiryCategory category);

    // Find inquiries by priority
    List<Inquiry> findByPriorityOrderByCreatedAtDesc(Inquiry.InquiryPriority priority);

    // Find open inquiries (OPEN or IN_PROGRESS)
    @Query("SELECT i FROM Inquiry i WHERE i.status IN ('OPEN', 'IN_PROGRESS') ORDER BY i.priority DESC, i.createdAt ASC")
    List<Inquiry> findOpenInquiries();

    // Find open inquiries with pagination
    @Query("SELECT i FROM Inquiry i WHERE i.status IN ('OPEN', 'IN_PROGRESS') ORDER BY i.priority DESC, i.createdAt ASC")
    Page<Inquiry> findOpenInquiries(Pageable pageable);

    // Find resolved inquiries
    @Query("SELECT i FROM Inquiry i WHERE i.status IN ('RESOLVED', 'CLOSED') ORDER BY i.respondedAt DESC")
    List<Inquiry> findResolvedInquiries();

    // Find inquiries within date range
    List<Inquiry> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime startDate, LocalDateTime endDate);

    // Search inquiries by keyword in subject or message
    @Query("SELECT i FROM Inquiry i WHERE " +
           "LOWER(i.subject) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(i.message) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(i.ticketNumber) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY i.createdAt DESC")
    List<Inquiry> searchByKeyword(@Param("keyword") String keyword);

    // Search inquiries with pagination
    @Query("SELECT i FROM Inquiry i WHERE " +
           "LOWER(i.subject) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(i.message) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(i.ticketNumber) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY i.createdAt DESC")
    Page<Inquiry> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    // Get all inquiries with pagination (for admin)
    Page<Inquiry> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // Find inquiries by support staff
    List<Inquiry> findBySupportStaffNameOrderByRespondedAtDesc(String supportStaffName);

    // Count inquiries by status
    long countByStatus(Inquiry.InquiryStatus status);

    // Count inquiries by category
    long countByCategory(Inquiry.InquiryCategory category);

    // Count inquiries by priority
    long countByPriority(Inquiry.InquiryPriority priority);

    // Count open inquiries
    @Query("SELECT COUNT(i) FROM Inquiry i WHERE i.status IN ('OPEN', 'IN_PROGRESS')")
    long countOpenInquiries();

    // Count resolved inquiries
    @Query("SELECT COUNT(i) FROM Inquiry i WHERE i.status IN ('RESOLVED', 'CLOSED')")
    long countResolvedInquiries();

    // Get inquiry statistics by status
    @Query("SELECT i.status, COUNT(i) FROM Inquiry i GROUP BY i.status ORDER BY COUNT(i) DESC")
    List<Object[]> getInquiryStatsByStatus();

    // Get inquiry statistics by category
    @Query("SELECT i.category, COUNT(i) FROM Inquiry i GROUP BY i.category ORDER BY COUNT(i) DESC")
    List<Object[]> getInquiryStatsByCategory();

    // Get inquiry statistics by priority
    @Query("SELECT i.priority, COUNT(i) FROM Inquiry i GROUP BY i.priority ORDER BY COUNT(i) DESC")
    List<Object[]> getInquiryStatsByPriority();

    // Get recent inquiries (last 30 days)
    @Query("SELECT i FROM Inquiry i WHERE i.createdAt >= :thirtyDaysAgo ORDER BY i.createdAt DESC")
    List<Inquiry> getRecentInquiries(@Param("thirtyDaysAgo") LocalDateTime thirtyDaysAgo);

    // Get urgent inquiries
    @Query("SELECT i FROM Inquiry i WHERE i.priority = 'URGENT' AND i.status IN ('OPEN', 'IN_PROGRESS') ORDER BY i.createdAt ASC")
    List<Inquiry> getUrgentInquiries();

    // Get inquiries awaiting response
    @Query("SELECT i FROM Inquiry i WHERE i.supportResponse IS NULL AND i.status IN ('OPEN', 'IN_PROGRESS') ORDER BY i.priority DESC, i.createdAt ASC")
    List<Inquiry> getInquiriesAwaitingResponse();

    // Get response time statistics (average time to resolve)
    @Query("SELECT AVG(TIMESTAMPDIFF(HOUR, i.createdAt, i.respondedAt)) FROM Inquiry i WHERE i.respondedAt IS NOT NULL")
    Double getAverageResponseTimeInHours();

    // Find inquiries by related reservation
    List<Inquiry> findByRelatedReservationIdOrderByCreatedAtDesc(Long reservationId);

    // Count total inquiries
    @Query("SELECT COUNT(i) FROM Inquiry i")
    long getTotalInquiryCount();
}