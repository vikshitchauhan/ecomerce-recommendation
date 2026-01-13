package com.example.Ecommerce.controller;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.service.RecommendationService;
import com.example.Ecommerce.service.UserInteractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
@CrossOrigin(origins = "*")
public class RecommendationController {
    
    @Autowired
    private RecommendationService recommendationService;
    
    @Autowired
    private UserInteractionService interactionService;
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Product>> getUserRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            List<Product> recommendations = recommendationService.getRecommendations(userId, limit);
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(List.of()); // Return empty list on error
        }
    }
    
    @GetMapping("/similar/{productId}")
    public ResponseEntity<List<Product>> getSimilarProducts(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "5") int limit) {
        try {
            List<Product> similarProducts = recommendationService.getSimilarProducts(productId, limit);
            return ResponseEntity.ok(similarProducts);
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }
    
    @PostMapping("/interaction/view")
    public ResponseEntity<Map<String, String>> recordView(@RequestBody Map<String, Long> request) {
        Long userId = request.get("userId");
        Long productId = request.get("productId");
        
        if (userId == null || productId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and productId are required"));
        }
        
        try {
            interactionService.recordView(userId, productId);
            return ResponseEntity.ok(Map.of("status", "success"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
        @PostMapping("/interaction/rating")
        public ResponseEntity<Map<String, String>> recordRating(@RequestBody Map<String, Object> request) {
            Long userId = Long.valueOf(request.get("userId").toString());
            Long productId = Long.valueOf(request.get("productId").toString());
            Double rating = Double.valueOf(request.get("rating").toString());
            
            try {
                interactionService.recordRating(userId, productId, rating);
                return ResponseEntity.ok(Map.of("status", "success"));
            } catch (Exception e) {
                return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
            }
        }
    }
