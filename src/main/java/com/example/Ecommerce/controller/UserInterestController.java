package com.example.Ecommerce.controller;

import com.example.Ecommerce.model.UserInterest;
import com.example.Ecommerce.service.UserInterestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user-interests")
@CrossOrigin(origins = "*")
public class UserInterestController {
    
    @Autowired
    private UserInterestService userInterestService;
    
    /**
     * Add an interest for a user
     */
    @PostMapping("/add")
    public ResponseEntity<?> addInterest(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            String interestType = request.get("interestType").toString();
            String value = request.get("value").toString();
            Double weight = request.containsKey("weight") ? 
                Double.valueOf(request.get("weight").toString()) : 1.0;
            String source = request.containsKey("source") ? 
                request.get("source").toString() : "MANUAL";
            
            UserInterest interest = userInterestService.addInterest(userId, interestType, value, weight, source);
            return ResponseEntity.ok(interest);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Add a category interest
     */
    @PostMapping("/add-category")
    public ResponseEntity<?> addCategoryInterest(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            String category = request.get("category").toString();
            Double weight = request.containsKey("weight") ? 
                Double.valueOf(request.get("weight").toString()) : 1.0;
            
            UserInterest interest = userInterestService.addCategoryInterest(userId, category, weight);
            return ResponseEntity.ok(interest);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Add a keyword interest
     */
    @PostMapping("/add-keyword")
    public ResponseEntity<?> addKeywordInterest(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            String keyword = request.get("keyword").toString();
            Double weight = request.containsKey("weight") ? 
                Double.valueOf(request.get("weight").toString()) : 1.0;
            
            UserInterest interest = userInterestService.addKeywordInterest(userId, keyword, weight);
            return ResponseEntity.ok(interest);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get all interests for a user
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<UserInterest>> getUserInterests(@PathVariable Long userId) {
        try {
            List<UserInterest> interests = userInterestService.getUserInterests(userId);
            return ResponseEntity.ok(interests);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * Remove an interest
     */
    @DeleteMapping("/{interestId}")
    public ResponseEntity<?> removeInterest(@PathVariable Long interestId) {
        try {
            userInterestService.removeInterest(interestId);
            return ResponseEntity.ok(Map.of("status", "success"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Update interest weight
     */
    @PutMapping("/{interestId}/weight")
    public ResponseEntity<?> updateInterestWeight(
            @PathVariable Long interestId,
            @RequestBody Map<String, Object> request) {
        try {
            Double newWeight = Double.valueOf(request.get("weight").toString());
            UserInterest interest = userInterestService.updateInterestWeight(interestId, newWeight);
            return ResponseEntity.ok(interest);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

