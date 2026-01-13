package com.example.Ecommerce.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Entity to track recommendation generation logs
 * 
 * Stores every recommendation generation event for:
 * - Performance analysis
 * - Strategy optimization
 * - CTR calculation
 * - A/B testing
 */
@Entity
@Table(name = "recommendation_logs", indexes = {
    @Index(name = "idx_user_timestamp", columnList = "user_id,timestamp"),
    @Index(name = "idx_strategy", columnList = "strategy,timestamp"),
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_cold_start", columnList = "is_cold_start,timestamp"),
    @Index(name = "idx_user_strategy", columnList = "user_id,strategy,timestamp")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    /**
     * Strategy used: COLD_START, PERSONALIZED_MAHOUT, HYBRID, etc.
     */
    @Column(nullable = false, length = 50)
    private String strategy;
    
    /**
     * Number of recommendations requested
     */
    @Column(name = "request_limit", nullable = false)
    private Integer requestLimit;
    
    /**
     * Number of recommendations actually returned
     */
    @Column(name = "returned_count", nullable = false)
    private Integer returnedCount;
    
    /**
     * Array of recommended product IDs in order (stored as JSON)
     */
    @Column(name = "product_ids", columnDefinition = "JSON")
    private String productIds; // JSON array of product IDs
    
    /**
     * Array of recommendation scores (stored as JSON)
     */
    @Column(columnDefinition = "JSON")
    private String scores; // JSON array of scores
    
    /**
     * Time taken to generate recommendations (milliseconds)
     */
    @Column(name = "generation_time_ms")
    private Integer generationTimeMs;
    
    /**
     * Whether user was in cold-start state
     */
    @Column(name = "is_cold_start", nullable = false)
    private Boolean isColdStart = false;
    
    /**
     * Whether user has interaction history
     */
    @Column(name = "user_has_history", nullable = false)
    private Boolean userHasHistory = false;
    
    /**
     * Session identifier
     */
    @Column(name = "session_id", length = 100)
    private String sessionId;
    
    /**
     * Device type: MOBILE, DESKTOP, TABLET
     */
    @Column(name = "device_type", length = 50)
    private String deviceType;
    
    /**
     * IP address
     */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (timestamp == null) {
            timestamp = now;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (isColdStart == null) {
            isColdStart = false;
        }
        if (userHasHistory == null) {
            userHasHistory = false;
        }
    }
    
    /**
     * Helper method to get product IDs as List
     */
    @Transient
    public List<Long> getProductIdsAsList() {
        // Parse JSON array to List<Long>
        // Implementation depends on JSON library (Jackson, Gson, etc.)
        // This is a placeholder - implement based on your JSON library
        return List.of();
    }
    
    /**
     * Helper method to set product IDs from List
     */
    @Transient
    public void setProductIdsFromList(List<Long> productIds) {
        // Convert List<Long> to JSON array string
        // Implementation depends on JSON library
        // This is a placeholder - implement based on your JSON library
    }
}

