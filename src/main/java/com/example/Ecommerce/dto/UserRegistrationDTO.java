package com.example.Ecommerce.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * User Registration DTO
 * 
 * Validates and captures user registration data including:
 * - Required fields (email, password, name)
 * - Optional demographic data (age, gender) for recommendations
 * - Optional contact information
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRegistrationDTO {
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;
    
    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;
    
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;
    
    private String address;
    
    @Pattern(regexp = "^[+]?[(]?[0-9]{1,4}[)]?[-\\s.]?[(]?[0-9]{1,4}[)]?[-\\s.]?[0-9]{1,9}$", 
             message = "Invalid phone number format")
    private String phone;
    
    /**
     * Age for demographic-based recommendations
     * Must be between 18 and 120
     */
    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 120, message = "Age must be at most 120")
    private Integer age;
    
    /**
     * Gender for demographic-based recommendations
     * Valid values: MALE, FEMALE, OTHER, or null
     */
    @Pattern(regexp = "^(MALE|FEMALE|OTHER)$", 
             message = "Gender must be MALE, FEMALE, or OTHER")
    private String gender;
    
    /**
     * Validate age and gender consistency
     */
    public boolean isValid() {
        // Age is optional, but if provided must be valid
        if (age != null && (age < 18 || age > 120)) {
            return false;
        }
        
        // Gender is optional, but if provided must be valid
        if (gender != null && !gender.matches("^(MALE|FEMALE|OTHER)$")) {
            return false;
        }
        
        return true;
    }
}

