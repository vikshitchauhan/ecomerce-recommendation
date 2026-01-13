package com.example.Ecommerce.exception;

/**
 * Custom exception for recommendation-related errors
 * 
 * Clean Architecture Layer: Domain/Application
 */
public class RecommendationException extends RuntimeException {
    
    private final String errorCode;
    
    public RecommendationException(String message) {
        super(message);
        this.errorCode = "RECOMMENDATION_ERROR";
    }
    
    public RecommendationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public RecommendationException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "RECOMMENDATION_ERROR";
    }
    
    public RecommendationException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
}

