package com.example.Ecommerce.dto;

import com.example.Ecommerce.model.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Recommendation Response DTO
 * 
 * Clean Architecture Layer: Interface Adapters
 * 
 * Response object for recommendation API endpoint
 * Includes products and metadata about the recommendation process
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationResponse {
    
    /**
     * List of recommended products (ranked)
     */
    private List<Product> products;
    
    /**
     * Total number of recommendations returned
     */
    private int count;
    
    /**
     * User ID for which recommendations were generated
     */
    private Long userId;
    
    /**
     * Strategy used: COLD_START or PERSONALIZED_MAHOUT
     */
    private String strategy;
    
    /**
     * Whether user is in cold-start state
     */
    private boolean isColdStart;
    
    /**
     * Timestamp when recommendations were generated
     */
    private long timestamp;
    
    /**
     * Human-readable reason for recommendations (demo-friendly)
     * Example: "Recommended because you filtered category TOYS"
     */
    private String reason;
    
    /**
     * Create response from products and metadata
     */
    public static RecommendationResponse from(
            List<Product> products,
            Long userId,
            String strategy,
            boolean isColdStart) {
        return RecommendationResponse.builder()
            .products(products)
            .count(products.size())
            .userId(userId)
            .strategy(strategy)
            .isColdStart(isColdStart)
            .timestamp(System.currentTimeMillis())
            .reason(null) // Will be set separately
            .build();
    }
    
    /**
     * Create response with reason
     */
    public static RecommendationResponse from(
            List<Product> products,
            Long userId,
            String strategy,
            boolean isColdStart,
            String reason) {
        return RecommendationResponse.builder()
            .products(products)
            .count(products.size())
            .userId(userId)
            .strategy(strategy)
            .isColdStart(isColdStart)
            .timestamp(System.currentTimeMillis())
            .reason(reason)
            .build();
    }
}

