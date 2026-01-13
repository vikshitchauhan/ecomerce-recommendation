package com.example.Ecommerce.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity to map search keywords to product categories
 * This enables intelligent category-based recommendations from search queries
 * 
 * The mapping can be:
 * - Manual: Admin-defined mappings
 * - Learned: Automatically learned from user behavior
 * - Hybrid: Combination of both
 */
@Entity
@Table(name = "keyword_category_mapping", indexes = {
    @Index(name = "idx_keyword", columnList = "keyword"),
    @Index(name = "idx_category", columnList = "category"),
    @Index(name = "idx_keyword_category", columnList = "keyword,category")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KeywordCategoryMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * The search keyword (normalized to lowercase)
     */
    @Column(nullable = false, length = 100)
    private String keyword;
    
    /**
     * The product category this keyword maps to
     */
    @Column(nullable = false, length = 100)
    private String category;
    
    /**
     * Confidence score (0.0 to 1.0) - how confident we are in this mapping
     * Higher score = stronger association
     */
    @Column(nullable = false)
    private Double confidence = 0.5;
    
    /**
     * Number of times this mapping was used/validated
     */
    @Column(nullable = false)
    private Long usageCount = 0L;
    
    /**
     * Source of the mapping: MANUAL, LEARNED, HYBRID
     */
    @Column(nullable = false, length = 20)
    private String source = "LEARNED";
    
    /**
     * When this mapping was created
     */
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    /**
     * When this mapping was last updated
     */
    @Column(nullable = false)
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
        if (confidence == null) {
            confidence = 0.5;
        }
        if (usageCount == null) {
            usageCount = 0L;
        }
        if (source == null) {
            source = "LEARNED";
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

