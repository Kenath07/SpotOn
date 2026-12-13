package com.SpotOn.dto;

import com.SpotOn.model.Feedback;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public class FeedbackDTO {

    private Long id;
    
    @NotNull(message = "Reservation ID is required")
    private Long reservationId;
    
    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    private Integer rating;
    
    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;
    
    @Size(max = 1000, message = "Comment must not exceed 1000 characters")
    private String comment;
    
    @NotNull(message = "Category is required")
    private Feedback.FeedbackCategory category;
    
    // Read-only fields for response
    private String userName;
    private String userEmail;
    private String reservationCode;
    private String parkingLotName;
    private String slotNumber;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String supportResponse;
    private String supportStaffName;
    private LocalDateTime respondedAt;

    // Constructors
    public FeedbackDTO() {}

    public FeedbackDTO(Long reservationId, Integer rating, String title, String comment, 
                      Feedback.FeedbackCategory category) {
        this.reservationId = reservationId;
        this.rating = rating;
        this.title = title;
        this.comment = comment;
        this.category = category;
    }

    // Factory method to create DTO from entity
    public static FeedbackDTO fromEntity(Feedback feedback) {
        FeedbackDTO dto = new FeedbackDTO();
        dto.setId(feedback.getId());
        dto.setReservationId(feedback.getReservation() != null ? feedback.getReservation().getId() : null);
        dto.setRating(feedback.getRating());
        dto.setTitle(feedback.getTitle());
        dto.setComment(feedback.getComment());
        dto.setCategory(feedback.getCategory());
        dto.setParkingLotName(feedback.getParkingLotName());
        dto.setSlotNumber(feedback.getSlotNumber());
        dto.setCreatedAt(feedback.getCreatedAt());
        dto.setUpdatedAt(feedback.getUpdatedAt());
        dto.setSupportResponse(feedback.getSupportResponse());
        dto.setSupportStaffName(feedback.getSupportStaffName());
        dto.setRespondedAt(feedback.getRespondedAt());
        
        // Set user information if available
        if (feedback.getUser() != null) {
            dto.setUserName(feedback.getUser().getFullName());
            dto.setUserEmail(feedback.getUser().getEmail());
        }
        
        // Set reservation code if available
        if (feedback.getReservation() != null) {
            dto.setReservationCode(feedback.getReservation().getReservationCode());
        }
        
        return dto;
    }

    // Helper methods
    public String getStarsDisplay() {
        if (rating == null) return "";
        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            if (i < rating) {
                stars.append("★");
            } else {
                stars.append("☆");
            }
        }
        return stars.toString();
    }

    public boolean isPositiveFeedback() {
        return rating != null && rating >= 4;
    }

    public String getRatingBadgeClass() {
        if (rating == null) return "badge-secondary";
        switch (rating) {
            case 5: return "badge-success";
            case 4: return "badge-info";
            case 3: return "badge-warning";
            case 2: 
            case 1: return "badge-danger";
            default: return "badge-secondary";
        }
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public void setReservationId(Long reservationId) {
        this.reservationId = reservationId;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Feedback.FeedbackCategory getCategory() {
        return category;
    }

    public void setCategory(Feedback.FeedbackCategory category) {
        this.category = category;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getReservationCode() {
        return reservationCode;
    }

    public void setReservationCode(String reservationCode) {
        this.reservationCode = reservationCode;
    }

    public String getParkingLotName() {
        return parkingLotName;
    }

    public void setParkingLotName(String parkingLotName) {
        this.parkingLotName = parkingLotName;
    }

    public String getSlotNumber() {
        return slotNumber;
    }

    public void setSlotNumber(String slotNumber) {
        this.slotNumber = slotNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getSupportResponse() {
        return supportResponse;
    }

    public void setSupportResponse(String supportResponse) {
        this.supportResponse = supportResponse;
    }

    public String getSupportStaffName() {
        return supportStaffName;
    }

    public void setSupportStaffName(String supportStaffName) {
        this.supportStaffName = supportStaffName;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime respondedAt) {
        this.respondedAt = respondedAt;
    }

    public boolean getHasResponse() {
        return supportResponse != null && !supportResponse.trim().isEmpty();
    }
}