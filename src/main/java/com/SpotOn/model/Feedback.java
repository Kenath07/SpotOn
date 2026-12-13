package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "feedback")
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id", nullable = false)
    @NotNull(message = "Reservation is required")
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @NotNull(message = "User is required")
    private User user;

    @Column(name = "rating", nullable = false)
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    private Integer rating;

    @Column(name = "title", nullable = false)
    @NotBlank(message = "Feedback title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @Column(name = "comment", columnDefinition = "TEXT")
    @Size(max = 1000, message = "Comment must not exceed 1000 characters")
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private FeedbackCategory category;

    @Column(name = "parking_lot_name")
    private String parkingLotName;

    @Column(name = "slot_number")
    private String slotNumber;

    @Column(name = "support_response", columnDefinition = "TEXT")
    private String supportResponse;

    @Column(name = "support_staff_name")
    private String supportStaffName;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Enums
    public enum FeedbackCategory {
        PARKING_EXPERIENCE("Parking Experience"),
        FACILITY_CLEANLINESS("Facility Cleanliness"),
        STAFF_SERVICE("Staff Service"),
        APP_EXPERIENCE("App Experience"),
        PRICING("Pricing"),
        SECURITY("Security"),
        ACCESSIBILITY("Accessibility"),
        OTHER("Other");

        private final String displayName;

        FeedbackCategory(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Constructors
    public Feedback() {}

    public Feedback(Reservation reservation, User user, Integer rating, String title, 
                   String comment, FeedbackCategory category) {
        this.reservation = reservation;
        this.user = user;
        this.rating = rating;
        this.title = title;
        this.comment = comment;
        this.category = category;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        
        // Extract parking lot and slot info from reservation
        if (reservation != null && reservation.getParkingSlot() != null) {
            this.slotNumber = reservation.getParkingSlot().getSlotNumber();
            if (reservation.getParkingSlot().getParkingLot() != null) {
                this.parkingLotName = reservation.getParkingSlot().getParkingLot().getLotName();
            }
        }
    }

    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Helper methods
    public String getStarsDisplay() {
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

    public boolean hasResponse() {
        return supportResponse != null && !supportResponse.trim().isEmpty();
    }

    public void respond(String response, String staffName) {
        this.supportResponse = response;
        this.supportStaffName = staffName;
        this.respondedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
        // Update parking lot and slot info when reservation is set
        if (reservation != null && reservation.getParkingSlot() != null) {
            this.slotNumber = reservation.getParkingSlot().getSlotNumber();
            if (reservation.getParkingSlot().getParkingLot() != null) {
                this.parkingLotName = reservation.getParkingSlot().getParkingLot().getLotName();
            }
        }
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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

    public FeedbackCategory getCategory() {
        return category;
    }

    public void setCategory(FeedbackCategory category) {
        this.category = category;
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
}