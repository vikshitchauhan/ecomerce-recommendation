package com.example.Ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Error Response DTO
 * 
 * Clean Architecture Layer: Interface Adapters
 * 
 * Standardized error response format
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    
    private String error;
    private String message;
    private int status;
    private long timestamp;
    
    public static ErrorResponse of(String error, String message, int status) {
        return ErrorResponse.builder()
            .error(error)
            .message(message)
            .status(status)
            .timestamp(System.currentTimeMillis())
            .build();
    }
}

