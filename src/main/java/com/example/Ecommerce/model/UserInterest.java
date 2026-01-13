package com.example.Ecommerce.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity to track user interests (categories, brands, etc.)
 * Used for cold-start recommendations when user history is unavailable
 */
@Entity
@Table(name = "user_interests", indexes = {
    @Index(name = "idx_user_interest", columnList = "user_id,interest_type"),
    @Index(name = "idx_user_timestamp", columnList = "user_id,created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserInterest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    /**
     * Type of interest: CATEGORY, BRAND, KEYWORD, etc.
     */
    @Column(name = "interest_type", nullable = false, length = 50)
    private String interestType;
    
    /**
     * Value of the interest: category name, brand name, keyword, etc.
     */
    @Column(nullable = false, length = 200)
    private String value;
    
    /**
     * Confidence/weight of this interest (0.0 to 1.0)
     * Higher = more important to user
     */
    @Column(nullable = false)
    private Double weight = 1.0;
    
    /**
     * Source of the interest: MANUAL (user selected), INFERRED (from behavior), DEFAULT
     */
    @Column(nullable = false, length = 20)
    private String source = "DEFAULT";
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (weight == null) {
            weight = 1.0;
        }
        if (source == null) {
            source = "DEFAULT";
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

