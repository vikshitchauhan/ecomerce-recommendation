package com.example.Ecommerce.controller;

import com.example.Ecommerce.model.User;
import com.example.Ecommerce.repository.UserInteractionRepository;
import com.example.Ecommerce.repository.UserRepository;
import com.example.Ecommerce.service.ColdStartRecommendationService;
import com.example.Ecommerce.service.MahoutRecommendationService;
import com.example.Ecommerce.service.personalization.PersonalizedRecommendationService;
import com.example.Ecommerce.service.personalization.PersonalizationConfig;
import com.example.Ecommerce.service.personalization.AgeGroup;
import com.example.Ecommerce.service.mahout.MahoutDataModelRefreshService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Debug Controller for Recommendation System
 * 
 * Provides endpoints to debug and verify recommendation pipeline:
 * - User demographic data
 * - Mahout data model status
 * - Personalization configuration
 * - Recommendation flow verification
 */
@RestController
@RequestMapping("/api/recommendations/debug")
@CrossOrigin(origins = "*")
public class RecommendationDebugController {
    
    private static final Logger logger = LoggerFactory.getLogger(RecommendationDebugController.class);
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private UserInteractionRepository interactionRepository;
    
    @Autowired(required = false)
    private ColdStartRecommendationService coldStartService;
    
    @Autowired(required = false)
    private PersonalizedRecommendationService personalizedService;
    
    @Autowired(required = false)
    private MahoutRecommendationService mahoutService;
    
    @Autowired(required = false)
    private MahoutDataModelRefreshService refreshService;
    
    @Autowired(required = false)
    private PersonalizationConfig personalizationConfig;
    
    /**
     * Get comprehensive debug information for a user
     * Shows: demographics, interactions, cold-start status, Mahout status, personalization config
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserDebugInfo(@PathVariable Long userId) {
        Map<String, Object> debugInfo = new HashMap<>();
        
        try {
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "User not found"));
            }
            
            // User demographics
            Map<String, Object> demographics = new HashMap<>();
            demographics.put("age", user.getAge());
            demographics.put("gender", user.getGender());
            demographics.put("ageGroup", user.getAge() != null ? 
                AgeGroup.fromAge(user.getAge()) != null ? AgeGroup.fromAge(user.getAge()).getLabel() : "null" : "null");
            demographics.put("hasDemographics", user.getAge() != null || user.getGender() != null);
            debugInfo.put("demographics", demographics);
            
            // Interaction history
            long interactionCount = interactionRepository.findUserPreferences(user).size();
            debugInfo.put("interactionCount", interactionCount);
            debugInfo.put("hasInteractions", interactionCount > 0);
            
            // Cold-start status
            if (coldStartService != null) {
                boolean isColdStart = coldStartService.isColdStartUser(userId);
                debugInfo.put("isColdStart", isColdStart);
                debugInfo.put("canTransitionToMahout", coldStartService.canTransitionToMahout(userId));
            }
            
            // Mahout status
            Map<String, Object> mahoutStatus = new HashMap<>();
            if (mahoutService != null) {
                try {
                    Map<String, Object> stats = mahoutService.getDataModelStats();
                    mahoutStatus.put("available", true);
                    mahoutStatus.put("stats", stats);
                } catch (Exception e) {
                    mahoutStatus.put("available", false);
                    mahoutStatus.put("error", e.getMessage());
                }
            } else {
                mahoutStatus.put("available", false);
                mahoutStatus.put("error", "MahoutRecommendationService not available");
            }
            debugInfo.put("mahout", mahoutStatus);
            
            // Refresh service status
            if (refreshService != null) {
                Map<String, Object> refreshStatus = new HashMap<>();
                refreshStatus.put("available", true);
                refreshStatus.put("lastRefresh", refreshService.getLastRefreshTime());
                refreshStatus.put("stats", refreshService.getStats());
                debugInfo.put("refreshService", refreshStatus);
            }
            
            // Personalization config
            if (personalizationConfig != null) {
                Map<String, Object> config = new HashMap<>();
                config.put("genderPersonalizationEnabled", personalizationConfig.isGenderPersonalizationEnabled());
                config.put("maxBoost", personalizationConfig.getMaxBoost());
                config.put("minBoost", personalizationConfig.getMinBoost());
                debugInfo.put("personalizationConfig", config);
            }
            
            // Test personalization boost
            if (user.getAge() != null && personalizationConfig != null) {
                AgeGroup ageGroup = AgeGroup.fromAge(user.getAge());
                Map<String, Object> boostTest = new HashMap<>();
                boostTest.put("ageGroup", ageGroup != null ? ageGroup.getLabel() : "null");
                boostTest.put("gender", user.getGender());
                
                // Test boost for different categories
                Map<String, Double> categoryBoosts = new HashMap<>();
                String[] testCategories = {"Electronics", "Fashion", "Home & Kitchen", "Books"};
                for (String category : testCategories) {
                    double boost = personalizationConfig.getCombinedBoost(ageGroup, user.getGender(), category);
                    categoryBoosts.put(category, boost);
                }
                boostTest.put("categoryBoosts", categoryBoosts);
                debugInfo.put("boostTest", boostTest);
            }
            
            return ResponseEntity.ok(debugInfo);
            
        } catch (Exception e) {
            logger.error("Error getting debug info for user {}", userId, e);
            return ResponseEntity.status(500)
                .body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Force refresh Mahout data model
     */
    @PostMapping("/refresh-mahout")
    public ResponseEntity<?> forceRefreshMahout() {
        try {
            if (refreshService == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "MahoutDataModelRefreshService not available"));
            }
            
            refreshService.forceRefresh();
            Map<String, Object> stats = refreshService.getStats();
            
            return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Mahout data model refreshed",
                "stats", stats,
                "lastRefresh", refreshService.getLastRefreshTime()
            ));
        } catch (Exception e) {
            logger.error("Error refreshing Mahout", e);
            return ResponseEntity.status(500)
                .body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Test recommendation generation for a user
     */
    @GetMapping("/test/{userId}")
    public ResponseEntity<?> testRecommendations(@PathVariable Long userId, @RequestParam(defaultValue = "5") int limit) {
        Map<String, Object> testResult = new HashMap<>();
        
        try {
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "User not found"));
            }
            
            // Test cold-start
            if (coldStartService != null) {
                boolean isColdStart = coldStartService.isColdStartUser(userId);
                testResult.put("isColdStart", isColdStart);
                
                if (isColdStart) {
                    var recommendations = coldStartService.getColdStartRecommendations(userId, limit);
                    testResult.put("coldStartRecommendations", recommendations.size());
                    testResult.put("coldStartProducts", recommendations.stream()
                        .map(p -> Map.of("id", p.getId(), "name", p.getName(), "category", p.getCategory()))
                        .toList());
                }
            }
            
            // Test personalized
            if (personalizedService != null && !coldStartService.isColdStartUser(userId)) {
                var recommendations = personalizedService.getPersonalizedProducts(userId, limit);
                testResult.put("personalizedRecommendations", recommendations.size());
                testResult.put("personalizedProducts", recommendations.stream()
                    .map(p -> Map.of("id", p.getId(), "name", p.getName(), "category", p.getCategory()))
                    .toList());
            }
            
            // Test Mahout directly
            if (mahoutService != null) {
                try {
                    var recommendations = mahoutService.getRecommendations(userId, limit);
                    testResult.put("mahoutRecommendations", recommendations.size());
                    testResult.put("mahoutProducts", recommendations.stream()
                        .map(p -> Map.of("id", p.getId(), "name", p.getName(), "category", p.getCategory()))
                        .toList());
                } catch (Exception e) {
                    testResult.put("mahoutError", e.getMessage());
                }
            }
            
            return ResponseEntity.ok(testResult);
            
        } catch (Exception e) {
            logger.error("Error testing recommendations for user {}", userId, e);
            return ResponseEntity.status(500)
                .body(Map.of("error", e.getMessage()));
        }
    }
}

