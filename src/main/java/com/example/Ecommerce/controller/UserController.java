package com.example.Ecommerce.controller;

import com.example.Ecommerce.dto.UserRegistrationDTO;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);
    
    private final UserService userService;

    // ✅ Constructor injection (best practice)
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Register a new user with demographic data for recommendations
     * 
     * Validates and captures:
     * - Required: email, password, name
     * - Optional: age, gender (for personalized recommendations)
     * - Optional: address, phone
     */
    @PostMapping("/register")
    public ResponseEntity<?> registerUser(
            @Valid @RequestBody UserRegistrationDTO registrationDTO,
            BindingResult bindingResult) {
        
        // Normalize empty strings to null for optional fields
        if (registrationDTO.getGender() != null && registrationDTO.getGender().trim().isEmpty()) {
            registrationDTO.setGender(null);
        }
        if (registrationDTO.getAddress() != null && registrationDTO.getAddress().trim().isEmpty()) {
            registrationDTO.setAddress(null);
        }
        if (registrationDTO.getPhone() != null && registrationDTO.getPhone().trim().isEmpty()) {
            registrationDTO.setPhone(null);
        }
        
        // Check for validation errors
        if (bindingResult.hasErrors()) {
            Map<String, String> errors = bindingResult.getFieldErrors().stream()
                .collect(Collectors.toMap(
                    FieldError::getField,
                    error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "Invalid value",
                    (existing, replacement) -> existing
                ));
            
            logger.warn("Registration validation failed: {}", errors);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Validation failed", "details", errors));
        }
        
        // Additional validation
        if (!registrationDTO.isValid()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid age or gender values"));
        }
        
        try {
            // Convert DTO to User entity
            User user = new User();
            user.setEmail(registrationDTO.getEmail());
            user.setPassword(registrationDTO.getPassword());
            user.setName(registrationDTO.getName());
            user.setAddress(registrationDTO.getAddress());
            user.setPhone(registrationDTO.getPhone());
            
            // Set demographic data (CRITICAL for recommendations)
            user.setAge(registrationDTO.getAge());
            user.setGender(registrationDTO.getGender());
            
            logger.info("Registering user: email={}, age={}, gender={}", 
                registrationDTO.getEmail(), registrationDTO.getAge(), registrationDTO.getGender());
            
            User savedUser = userService.registerUser(user);
            savedUser.setPassword(null); // ✅ hide password
            
            logger.info("User registered successfully: id={}, age={}, gender={}", 
                savedUser.getId(), savedUser.getAge(), savedUser.getGender());
            
            return ResponseEntity.ok(savedUser);
        } catch (RuntimeException e) {
            logger.error("Registration failed: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Legacy endpoint - kept for backward compatibility
     * Maps to new DTO-based registration
     */
    @PostMapping("/register-legacy")
    public ResponseEntity<?> registerUserLegacy(@RequestBody User user) {
        try {
            User savedUser = userService.registerUser(user);
            savedUser.setPassword(null);
            return ResponseEntity.ok(savedUser);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody Map<String, String> credentials) {

        String email = credentials.get("email");
        String password = credentials.get("password");

        if (email == null || password == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email and password are required"));
        }

        return userService.authenticateUser(email, password)
                .map(user -> {
                    user.setPassword(null); // ✅ never expose password
                    return ResponseEntity.ok((Object) user);
                })
                .orElseGet(() ->
                        ResponseEntity.status(401)
                                .body(Map.of("error", "Invalid email or password"))
                );
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(user -> {
                    user.setPassword(null); // ✅ hide password
                    return ResponseEntity.ok(user);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(
            @PathVariable Long id,
            @RequestBody User user) {

        user.setId(id);
        User updatedUser = userService.updateUser(user);
        updatedUser.setPassword(null); // ✅ hide password

        return ResponseEntity.ok(updatedUser);
    }
}
