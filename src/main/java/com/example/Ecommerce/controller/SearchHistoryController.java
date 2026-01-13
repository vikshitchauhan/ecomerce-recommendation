package com.example.Ecommerce.controller;

import com.example.Ecommerce.model.SearchHistory;
import com.example.Ecommerce.service.SearchHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search-history")
@CrossOrigin(origins = "*")
public class SearchHistoryController {
    
    @Autowired
    private SearchHistoryService searchHistoryService;
    
    /**
     * Record a search query
     */
    @PostMapping("/record")
    public ResponseEntity<?> recordSearch(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            String query = request.get("query").toString();
            
            SearchHistory searchHistory = searchHistoryService.recordSearch(userId, query);
            return ResponseEntity.ok(searchHistory);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Record a search query with clicked product
     */
    @PostMapping("/record-click")
    public ResponseEntity<?> recordSearchWithClick(@RequestBody Map<String, Object> request) {
        try {
            Long userId = Long.valueOf(request.get("userId").toString());
            String query = request.get("query").toString();
            Long productId = Long.valueOf(request.get("productId").toString());
            
            SearchHistory searchHistory = searchHistoryService.recordSearchWithClick(userId, query, productId);
            return ResponseEntity.ok(searchHistory);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.ClickBehaviorService clickBehaviorService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.SearchBehaviorRecommendationService searchBehaviorRecommendationService;
    
    /**
     * Get recent search history for a user
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<SearchHistory>> getRecentSearches(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            List<SearchHistory> searches = searchHistoryService.getRecentSearches(userId, limit);
            return ResponseEntity.ok(searches);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * Record a click behavior (from search, recommendation, category, etc.)
     */
    @PostMapping("/click/record")
    public ResponseEntity<?> recordClick(@RequestBody Map<String, Object> request) {
        try {
            if (clickBehaviorService == null) {
                return ResponseEntity.ok(Map.of("error", "Click behavior service not available"));
            }
            
            Long userId = Long.valueOf(request.get("userId").toString());
            Long productId = Long.valueOf(request.get("productId").toString());
            String sourceType = request.get("sourceType").toString(); // SEARCH, RECOMMENDATION, CATEGORY, etc.
            String sourceContext = request.getOrDefault("sourceContext", "").toString();
            Integer position = request.containsKey("position") ? 
                Integer.valueOf(request.get("position").toString()) : null;
            
            com.example.Ecommerce.model.ClickBehavior clickBehavior = 
                clickBehaviorService.recordClick(userId, productId, sourceType, sourceContext, position);
            
            return ResponseEntity.ok(clickBehavior);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get recommendations based on search behavior and Mahout
     */
    @GetMapping("/recommendations/{userId}")
    public ResponseEntity<?> getSearchBehaviorRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (searchBehaviorRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Search behavior recommendation service not available"));
            }
            
            List<com.example.Ecommerce.model.Product> recommendations = 
                searchBehaviorRecommendationService.getRecommendations(userId, limit);
            
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get explanation of search behavior recommendations
     */
    @GetMapping("/recommendations/{userId}/explanation")
    public ResponseEntity<?> getRecommendationExplanation(@PathVariable Long userId) {
        try {
            if (searchBehaviorRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Service not available"));
            }
            
            Map<String, Object> explanation = 
                searchBehaviorRecommendationService.getRecommendationExplanation(userId, 10);
            
            return ResponseEntity.ok(explanation);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
}

