package com.example.Ecommerce.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity to track detailed click behavior for products
 * Tracks clicks from search results, recommendations, and browsing
 */
@Entity
@Table(name = "click_behavior", indexes = {
    @Index(name = "idx_user_product_timestamp", columnList = "user_id,product_id,timestamp"),
    @Index(name = "idx_source_type", columnList = "source_type"),
    @Index(name = "idx_timestamp", columnList = "timestamp")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClickBehavior {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    
    /**
     * Source of the click: SEARCH, RECOMMENDATION, BROWSE, CATEGORY, TRENDING
     */
    @Column(name = "source_type", nullable = false, length = 50)
    private String sourceType;
    
    /**
     * Additional context: search query, recommendation type, category name, etc.
     */
    @Column(name = "source_context", length = 500)
    private String sourceContext;
    
    /**
     * Position in the list (1-based) - useful for CTR analysis
     */
    @Column(name = "position")
    private Integer position;
    
    /**
     * Time spent viewing the product (in seconds) - if available
     */
    @Column(name = "view_duration")
    private Integer viewDuration;
    
    /**
     * Whether the click led to a purchase
     */
    @Column(name = "converted_to_purchase", nullable = false)
    private Boolean convertedToPurchase = false;
    
    /**
     * Timestamp of the click
     */
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
        if (convertedToPurchase == null) {
            convertedToPurchase = false;
        }
    }
}

