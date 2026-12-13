package com.SpotOn.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Entity
@Table(name = "loyalty_points", indexes = {
    @Index(name = "idx_user_loyalty", columnList = "user_id"),
    @Index(name = "idx_loyalty_created_at", columnList = "created_at")
})
public class LoyaltyPoints {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @NotNull(message = "User is required")
    private User user;
    
    @Column(name = "total_points", nullable = false)
    @NotNull(message = "Total points is required")
    @Min(value = 0, message = "Total points cannot be negative")
    private Long totalPoints = 0L;
    
    @Column(name = "used_points", nullable = false)
    @NotNull(message = "Used points is required")
    @Min(value = 0, message = "Used points cannot be negative")
    private Long usedPoints = 0L;
    
    @Column(name = "remaining_points", nullable = false)
    @NotNull(message = "Remaining points is required")
    @Min(value = 0, message = "Remaining points cannot be negative")
    private Long remainingPoints = 0L;
    
    @Column(name = "points_reason")
    private String pointsReason; // BOOKING_EARNED, ADMIN_AWARDED, etc.
    
    @Column(name = "related_reservation_id")
    private Long relatedReservationId;
    
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    // Constructors
    public LoyaltyPoints() {}
    
    public LoyaltyPoints(User user, Long totalPoints, String pointsReason) {
        this.user = user;
        this.totalPoints = totalPoints;
        this.usedPoints = 0L;
        this.remainingPoints = totalPoints;
        this.pointsReason = pointsReason;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    
    // Methods
    public void addPoints(Long points, String reason) {
        this.totalPoints += points;
        this.remainingPoints += points;
        this.pointsReason = reason;
        this.updatedAt = LocalDateTime.now();
    }
    
    public void usePoints(Long points) {
        if (points > this.remainingPoints) {
            throw new IllegalArgumentException("Insufficient points available");
        }
        this.usedPoints += points;
        this.remainingPoints -= points;
        this.updatedAt = LocalDateTime.now();
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    
    public Long getTotalPoints() { return totalPoints; }
    public void setTotalPoints(Long totalPoints) { this.totalPoints = totalPoints; }
    
    public Long getUsedPoints() { return usedPoints; }
    public void setUsedPoints(Long usedPoints) { this.usedPoints = usedPoints; }
    
    public Long getRemainingPoints() { return remainingPoints; }
    public void setRemainingPoints(Long remainingPoints) { this.remainingPoints = remainingPoints; }
    
    public String getPointsReason() { return pointsReason; }
    public void setPointsReason(String pointsReason) { this.pointsReason = pointsReason; }
    
    public Long getRelatedReservationId() { return relatedReservationId; }
    public void setRelatedReservationId(Long relatedReservationId) { this.relatedReservationId = relatedReservationId; }
    
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
