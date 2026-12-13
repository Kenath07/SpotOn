package com.SpotOn.service;

import com.SpotOn.dto.InquiryDTO;
import com.SpotOn.dto.InquiryResponseDTO;
import com.SpotOn.model.Inquiry;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.repository.InquiryRepository;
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
public class InquiryService {

    @Autowired
    private InquiryRepository inquiryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    /**
     * Submit a new inquiry
     */
    public InquiryDTO submitInquiry(Long userId, InquiryDTO inquiryDTO) {
        // Validate user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Create inquiry
        Inquiry inquiry = new Inquiry(
                user,
                inquiryDTO.getSubject(),
                inquiryDTO.getMessage(),
                inquiryDTO.getCategory(),
                inquiryDTO.getPriority() != null ? inquiryDTO.getPriority() : Inquiry.InquiryPriority.MEDIUM
        );

        // Set contact information if provided
        if (inquiryDTO.getContactEmail() != null && !inquiryDTO.getContactEmail().trim().isEmpty()) {
            inquiry.setContactEmail(inquiryDTO.getContactEmail());
        }
        if (inquiryDTO.getContactPhone() != null && !inquiryDTO.getContactPhone().trim().isEmpty()) {
            inquiry.setContactPhone(inquiryDTO.getContactPhone());
        }

        // Set related reservation if provided
        if (inquiryDTO.getRelatedReservationId() != null) {
            Optional<Reservation> reservationOpt = reservationRepository.findById(inquiryDTO.getRelatedReservationId());
            if (reservationOpt.isPresent()) {
                Reservation reservation = reservationOpt.get();
                // Verify reservation belongs to the user
                if (reservation.getUser().getId().equals(userId)) {
                    inquiry.setRelatedReservation(reservation);
                }
            }
        }

        inquiry = inquiryRepository.save(inquiry);
        return InquiryDTO.fromEntity(inquiry);
    }

    /**
     * Get inquiry by ID
     */
    @Transactional(readOnly = true)
    public Optional<InquiryDTO> getInquiryById(Long inquiryId) {
        return inquiryRepository.findById(inquiryId)
                .map(InquiryDTO::fromEntity);
    }

    /**
     * Get inquiry by ticket number
     */
    @Transactional(readOnly = true)
    public Optional<InquiryDTO> getInquiryByTicketNumber(String ticketNumber) {
        return inquiryRepository.findByTicketNumber(ticketNumber)
                .map(InquiryDTO::fromEntity);
    }

    /**
     * Get all inquiries by user
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByUser(Long userId) {
        return inquiryRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get all inquiries with pagination (for admin)
     */
    @Transactional(readOnly = true)
    public Page<InquiryDTO> getAllInquiries(Pageable pageable) {
        return inquiryRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(InquiryDTO::fromEntity);
    }

    /**
     * Get all inquiries without pagination (for admin)
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getAllInquiries() {
        return inquiryRepository.findAll()
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get open inquiries (for support staff)
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getOpenInquiries() {
        return inquiryRepository.findOpenInquiries()
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get open inquiries with pagination
     */
    @Transactional(readOnly = true)
    public Page<InquiryDTO> getOpenInquiries(Pageable pageable) {
        return inquiryRepository.findOpenInquiries(pageable)
                .map(InquiryDTO::fromEntity);
    }

    /**
     * Get resolved inquiries
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getResolvedInquiries() {
        return inquiryRepository.findResolvedInquiries()
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get inquiries by status
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByStatus(Inquiry.InquiryStatus status) {
        return inquiryRepository.findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get inquiries by category
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByCategory(Inquiry.InquiryCategory category) {
        return inquiryRepository.findByCategoryOrderByCreatedAtDesc(category)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get inquiries by priority
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByPriority(Inquiry.InquiryPriority priority) {
        return inquiryRepository.findByPriorityOrderByCreatedAtDesc(priority)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Search inquiries by keyword
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> searchInquiries(String keyword) {
        return inquiryRepository.searchByKeyword(keyword)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Search inquiries with pagination
     */
    @Transactional(readOnly = true)
    public Page<InquiryDTO> searchInquiries(String keyword, Pageable pageable) {
        return inquiryRepository.searchByKeyword(keyword, pageable)
                .map(InquiryDTO::fromEntity);
    }

    /**
     * Get urgent inquiries
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getUrgentInquiries() {
        return inquiryRepository.getUrgentInquiries()
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get inquiries awaiting response
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesAwaitingResponse() {
        return inquiryRepository.getInquiriesAwaitingResponse()
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get recent inquiries (last 30 days)
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getRecentInquiries() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        return inquiryRepository.getRecentInquiries(thirtyDaysAgo)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get inquiries within date range
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return inquiryRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(startDate, endDate)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Respond to an inquiry
     */
    public InquiryDTO respondToInquiry(Long inquiryId, InquiryResponseDTO responseDTO) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("Inquiry not found"));

        // Check if inquiry is still open for response
        if (inquiry.getStatus() == Inquiry.InquiryStatus.RESOLVED || 
            inquiry.getStatus() == Inquiry.InquiryStatus.CLOSED) {
            throw new RuntimeException("Cannot respond to a resolved or closed inquiry");
        }

        // Respond to inquiry
        inquiry.respond(responseDTO.getResponse(), responseDTO.getStaffName());
        
        inquiry = inquiryRepository.save(inquiry);
        return InquiryDTO.fromEntity(inquiry);
    }

    /**
     * Update inquiry status
     */
    public InquiryDTO updateInquiryStatus(Long inquiryId, Inquiry.InquiryStatus status) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("Inquiry not found"));

        inquiry.setStatus(status);
        inquiry.setUpdatedAt(LocalDateTime.now());
        
        inquiry = inquiryRepository.save(inquiry);
        return InquiryDTO.fromEntity(inquiry);
    }

    /**
     * Update inquiry priority
     */
    public InquiryDTO updateInquiryPriority(Long inquiryId, Inquiry.InquiryPriority priority) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("Inquiry not found"));

        inquiry.setPriority(priority);
        inquiry.setUpdatedAt(LocalDateTime.now());
        
        inquiry = inquiryRepository.save(inquiry);
        return InquiryDTO.fromEntity(inquiry);
    }

    /**
     * Close inquiry
     */
    public InquiryDTO closeInquiry(Long inquiryId) {
        return updateInquiryStatus(inquiryId, Inquiry.InquiryStatus.CLOSED);
    }

    /**
     * Reopen inquiry
     */
    public InquiryDTO reopenInquiry(Long inquiryId) {
        return updateInquiryStatus(inquiryId, Inquiry.InquiryStatus.OPEN);
    }

    /**
     * Get inquiry statistics
     */
    @Transactional(readOnly = true)
    public InquiryStatistics getInquiryStatistics() {
        List<Object[]> statusStats = inquiryRepository.getInquiryStatsByStatus();
        List<Object[]> categoryStats = inquiryRepository.getInquiryStatsByCategory();
        List<Object[]> priorityStats = inquiryRepository.getInquiryStatsByPriority();
        
        long totalCount = inquiryRepository.getTotalInquiryCount();
        long openCount = inquiryRepository.countOpenInquiries();
        long resolvedCount = inquiryRepository.countResolvedInquiries();
        long urgentCount = inquiryRepository.countByPriority(Inquiry.InquiryPriority.URGENT);
        
        Double averageResponseTime = inquiryRepository.getAverageResponseTimeInHours();

        return new InquiryStatistics(statusStats, categoryStats, priorityStats, 
                                   totalCount, openCount, resolvedCount, urgentCount, averageResponseTime);
    }

    /**
     * Get inquiries by support staff
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByStaff(String staffName) {
        return inquiryRepository.findBySupportStaffNameOrderByRespondedAtDesc(staffName)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get inquiries by related reservation
     */
    @Transactional(readOnly = true)
    public List<InquiryDTO> getInquiriesByReservation(Long reservationId) {
        return inquiryRepository.findByRelatedReservationIdOrderByCreatedAtDesc(reservationId)
                .stream()
                .map(InquiryDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Delete inquiry (admin only)
     */
    public void deleteInquiry(Long inquiryId) {
        if (!inquiryRepository.existsById(inquiryId)) {
            throw new RuntimeException("Inquiry not found");
        }
        inquiryRepository.deleteById(inquiryId);
    }
    
    /**
     * Update inquiry (only if it's still OPEN - not yet responded)
     */
    public InquiryDTO updateInquiry(Long userId, Long inquiryId, InquiryDTO inquiryDTO) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("Inquiry not found"));
        
        // Check if the inquiry belongs to the user
        if (!inquiry.getUser().getId().equals(userId)) {
            throw new IllegalStateException("You don't have permission to update this inquiry");
        }
        
        // Check if inquiry is still OPEN (not yet responded)
        if (inquiry.hasResponse() || inquiry.getStatus() != Inquiry.InquiryStatus.OPEN) {
            throw new IllegalStateException("Cannot update inquiry that has already been responded to");
        }
        
        // Update fields
        inquiry.setSubject(inquiryDTO.getSubject());
        inquiry.setMessage(inquiryDTO.getMessage());
        inquiry.setCategory(inquiryDTO.getCategory());
        inquiry.setPriority(inquiryDTO.getPriority() != null ? inquiryDTO.getPriority() : Inquiry.InquiryPriority.MEDIUM);
        inquiry.setUpdatedAt(LocalDateTime.now());
        
        // Update contact information if provided
        if (inquiryDTO.getContactEmail() != null && !inquiryDTO.getContactEmail().trim().isEmpty()) {
            inquiry.setContactEmail(inquiryDTO.getContactEmail());
        }
        if (inquiryDTO.getContactPhone() != null && !inquiryDTO.getContactPhone().trim().isEmpty()) {
            inquiry.setContactPhone(inquiryDTO.getContactPhone());
        }
        
        // Update related reservation if provided
        if (inquiryDTO.getRelatedReservationId() != null) {
            Optional<Reservation> reservationOpt = reservationRepository.findById(inquiryDTO.getRelatedReservationId());
            if (reservationOpt.isPresent()) {
                Reservation reservation = reservationOpt.get();
                // Verify reservation belongs to the user
                if (reservation.getUser().getId().equals(userId)) {
                    inquiry.setRelatedReservation(reservation);
                }
            }
        } else {
            inquiry.setRelatedReservation(null);
        }
        
        inquiry = inquiryRepository.save(inquiry);
        return InquiryDTO.fromEntity(inquiry);
    }
    
    /**
     * Delete inquiry (user can only delete their own OPEN inquiries)
     */
    public void deleteInquiry(Long userId, Long inquiryId) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("Inquiry not found"));
        
        // Check if the inquiry belongs to the user
        if (!inquiry.getUser().getId().equals(userId)) {
            throw new IllegalStateException("You don't have permission to delete this inquiry");
        }
        
        // Check if inquiry is still OPEN (not yet responded)
        if (inquiry.hasResponse() || inquiry.getStatus() != Inquiry.InquiryStatus.OPEN) {
            throw new IllegalStateException("Cannot delete inquiry that has already been responded to");
        }
        
        inquiryRepository.deleteById(inquiryId);
    }

    /**
     * Inner class for inquiry statistics
     */
    public static class InquiryStatistics {
        private final List<Object[]> statusStatistics;
        private final List<Object[]> categoryStatistics;
        private final List<Object[]> priorityStatistics;
        private final long totalCount;
        private final long openCount;
        private final long resolvedCount;
        private final long urgentCount;
        private final Double averageResponseTimeInHours;

        public InquiryStatistics(List<Object[]> statusStatistics, List<Object[]> categoryStatistics,
                               List<Object[]> priorityStatistics, long totalCount, long openCount,
                               long resolvedCount, long urgentCount, Double averageResponseTimeInHours) {
            this.statusStatistics = statusStatistics;
            this.categoryStatistics = categoryStatistics;
            this.priorityStatistics = priorityStatistics;
            this.totalCount = totalCount;
            this.openCount = openCount;
            this.resolvedCount = resolvedCount;
            this.urgentCount = urgentCount;
            this.averageResponseTimeInHours = averageResponseTimeInHours;
        }

        // Getters
        public List<Object[]> getStatusStatistics() { return statusStatistics; }
        public List<Object[]> getCategoryStatistics() { return categoryStatistics; }
        public List<Object[]> getPriorityStatistics() { return priorityStatistics; }
        public long getTotalCount() { return totalCount; }
        public long getOpenCount() { return openCount; }
        public long getResolvedCount() { return resolvedCount; }
        public long getUrgentCount() { return urgentCount; }
        public Double getAverageResponseTimeInHours() { return averageResponseTimeInHours; }
    }
}