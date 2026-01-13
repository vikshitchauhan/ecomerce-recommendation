package com.example.Ecommerce.controller;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.service.RecommendationService;
import com.example.Ecommerce.service.UserInteractionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
@CrossOrigin(origins = "*")
public class RecommendationController {
    
    private static final Logger logger = LoggerFactory.getLogger(RecommendationController.class);
    
    @Autowired
    private RecommendationService recommendationService;
    
    @Autowired
    private UserInteractionService interactionService;
    
    @Autowired
    private com.example.Ecommerce.repository.UserRepository userRepository;
    
    @Autowired
    private com.example.Ecommerce.repository.SearchHistoryRepository searchHistoryRepository;
    
    @Autowired
    private com.example.Ecommerce.repository.CartItemRepository cartItemRepository;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.realtime.RealTimeIntentDetectionService intentDetectionService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.recommendation.HybridRecommendationService hybridRecommendationService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.mahout.ItemBasedCollaborativeFilteringService itemBasedCFService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.scoring.WeightedRecommendationScorer weightedScorer;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.personalization.PersonalizedRecommendationService personalizedRecommendationService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.SearchBehaviorRecommendationService searchBehaviorRecommendationService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.ColdStartRecommendationService coldStartRecommendationService;
    
    @Autowired(required = false)
    private com.example.Ecommerce.service.recommendation.RecommendationOrchestratorService recommendationOrchestrator;
    
    /**
     * Get product recommendations for a user
     * 
     * Clean Architecture REST API Endpoint
     * 
     * Flow:
     * 1. Detects cold-start users
     * 2. Routes to appropriate strategy (cold-start or personalized)
     * 3. Personalized strategy uses Mahout + personalization layer
     * 4. Returns ranked product list
     * 
     * @param userId User ID
     * @param limit Number of recommendations (default: 10, max: 50)
     * @return RecommendationResponse with ranked products and metadata
     */
    @GetMapping("/{userId}")
    public ResponseEntity<?> getRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String searchKeyword,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) String brand) {
        
        // Validate input
        if (userId == null || userId <= 0) {
            return ResponseEntity.badRequest()
                .body(com.example.Ecommerce.dto.ErrorResponse.of(
                    "INVALID_USER_ID",
                    "User ID must be a positive number",
                    400
                ));
        }
        
        // Ensure minimum 5-6 recommendations, max 50
        int validLimit = Math.min(Math.max(limit, 6), 50);
        
        try {
            // Set request context for real-time intent detection (only if demo mode enabled)
            if (intentDetectionService != null && category != null || searchKeyword != null || 
                minPrice != null || maxPrice != null || brand != null) {
                intentDetectionService.setRequestContext(category, searchKeyword, minPrice, maxPrice, brand);
            }
            
            try {
                // Get recommendations using orchestrator
                List<Product> recommendations;
                if (recommendationOrchestrator != null) {
                    recommendations = recommendationOrchestrator.getRecommendations(userId, validLimit);
                } else {
                    // Fallback to legacy service
                    recommendations = recommendationService.getRecommendations(userId, validLimit);
                }
                
                // Return clean product list only (no debug metadata)
                return ResponseEntity.ok(recommendations);
            } finally {
                // Clear request context after processing
                if (intentDetectionService != null) {
                    intentDetectionService.clearRequestContext();
                }
            }
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(com.example.Ecommerce.dto.ErrorResponse.of(
                    "INVALID_REQUEST",
                    e.getMessage(),
                    400
                ));
        } catch (Exception e) {
            // Log error but return graceful response
            return ResponseEntity.status(500)
                .body(com.example.Ecommerce.dto.ErrorResponse.of(
                    "INTERNAL_ERROR",
                    "An error occurred while generating recommendations",
                    500
                ));
        }
    }
    
    /**
     * Get hybrid recommendations for a user (legacy endpoint)
     * Combines collaborative filtering, content-based, demographic, and search-based strategies
     */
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
    
    /**
     * Get diverse recommendations with category variety
     */
    @GetMapping("/user/{userId}/diverse")
    public ResponseEntity<?> getDiverseRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            List<Product> recommendations = recommendationService.getDiverseRecommendations(userId, limit);
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get explanation of recommendations (for debugging and transparency)
     */
    @GetMapping("/user/{userId}/explanation")
    public ResponseEntity<?> getRecommendationExplanation(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (hybridRecommendationService != null) {
                Map<String, Object> explanation = hybridRecommendationService.getRecommendationExplanation(userId, limit);
                return ResponseEntity.ok(explanation);
            }
            return ResponseEntity.ok(Map.of("message", "Hybrid service not available"));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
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
    
    /**
     * Get item-based collaborative filtering recommendations
     * Uses item-item similarity to recommend items similar to user's interactions
     */
    @GetMapping("/item-based/{userId}")
    public ResponseEntity<List<Product>> getItemBasedRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (itemBasedCFService == null) {
                return ResponseEntity.ok(List.of());
            }
            List<Product> recommendations = itemBasedCFService.getRecommendations(userId, limit);
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }
    
    /**
     * Get similar items using item-based collaborative filtering
     * Useful for "customers who bought X also bought Y" recommendations
     */
    @GetMapping("/item-based/similar/{productId}")
    public ResponseEntity<List<Product>> getItemBasedSimilarProducts(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "5") int limit) {
        try {
            if (itemBasedCFService == null) {
                return ResponseEntity.ok(List.of());
            }
            List<Product> similarProducts = itemBasedCFService.getSimilarItems(productId, limit);
            return ResponseEntity.ok(similarProducts);
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }
    
    /**
     * Get weighted recommendations combining Mahout CF with business logic signals
     * Uses weighted scoring formula: Mahout CF + Age + Gender + Search + Purchase History + Trending
     */
    @GetMapping("/weighted/{userId}")
    public ResponseEntity<List<Product>> getWeightedRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (weightedScorer == null) {
                return ResponseEntity.ok(List.of());
            }
            List<Product> recommendations = weightedScorer.getWeightedRecommendations(userId, limit);
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }
    
    /**
     * Get detailed scoring breakdown for a product (for debugging/explanation)
     */
    @GetMapping("/weighted/{userId}/breakdown/{productId}")
    public ResponseEntity<?> getScoringBreakdown(
            @PathVariable Long userId,
            @PathVariable Long productId) {
        try {
            if (weightedScorer == null) {
                return ResponseEntity.ok(Map.of("error", "Weighted scorer not available"));
            }
            Map<String, Object> breakdown = weightedScorer.getScoringBreakdown(userId, productId, null);
            return ResponseEntity.ok(breakdown);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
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
    
    /**
     * Get personalized recommendations with demographic-based scoring
     * Applies age group segmentation and optional gender-based category preferences
     * 
     * Returns detailed results with original scores, personalized scores, and boost factors
     */
    @GetMapping("/personalized/{userId}")
    public ResponseEntity<?> getPersonalizedRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "false") boolean detailed) {
        try {
            if (personalizedRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Personalized recommendation service not available"));
            }
            
            if (detailed) {
                // Return detailed results with scores and boost explanations
                List<com.example.Ecommerce.service.personalization.PersonalizedRecommendationResult> results = 
                    personalizedRecommendationService.getPersonalizedRecommendations(userId, limit);
                
                List<Map<String, Object>> detailedResults = results.stream()
                    .map(result -> Map.of(
                        "product", result.getProduct(),
                        "originalScore", result.getOriginalScore(),
                        "personalizedScore", result.getPersonalizedScore(),
                        "boostFactor", result.getBoostFactor(),
                        "boostReason", result.getBoostReason()
                    ))
                    .collect(java.util.stream.Collectors.toList());
                
                return ResponseEntity.ok(detailedResults);
            } else {
                // Return simple product list
                List<Product> recommendations = 
                    personalizedRecommendationService.getPersonalizedProducts(userId, limit);
                return ResponseEntity.ok(recommendations);
            }
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get personalization statistics for a user
     * Shows age group, gender, and personalization settings
     */
    @GetMapping("/personalized/{userId}/stats")
    public ResponseEntity<?> getPersonalizationStats(@PathVariable Long userId) {
        try {
            if (personalizedRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Personalized recommendation service not available"));
            }
            
            Map<String, Object> stats = personalizedRecommendationService.getPersonalizationStats(userId);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get recommendations combining Mahout CF with search history and click behavior
     * Integrates search keywords, category mapping, and click patterns with collaborative filtering
     */
    @GetMapping("/search-behavior/{userId}")
    public ResponseEntity<?> getSearchBehaviorRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (searchBehaviorRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Search behavior recommendation service not available"));
            }
            
            List<Product> recommendations = 
                searchBehaviorRecommendationService.getRecommendations(userId, limit);
            
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get explanation of search behavior recommendations
     */
    @GetMapping("/search-behavior/{userId}/explanation")
    public ResponseEntity<?> getSearchBehaviorExplanation(@PathVariable Long userId) {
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
    
    /**
     * Get cold-start recommendations for new users
     * Uses age, gender, interests, trending, and best-selling products
     */
    @GetMapping("/cold-start/{userId}")
    public ResponseEntity<?> getColdStartRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (coldStartRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Cold-start recommendation service not available"));
            }
            
            List<Product> recommendations = 
                coldStartRecommendationService.getColdStartRecommendations(userId, limit);
            
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get hybrid recommendations (cold-start + Mahout transition)
     * Seamlessly transitions from cold-start to Mahout as user data accumulates
     */
    @GetMapping("/hybrid-cold-start/{userId}")
    public ResponseEntity<?> getHybridColdStartRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            if (coldStartRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Cold-start recommendation service not available"));
            }
            
            List<Product> recommendations = 
                coldStartRecommendationService.getHybridRecommendations(userId, limit);
            
            return ResponseEntity.ok(recommendations);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Check if user is in cold-start state
     */
    @GetMapping("/cold-start/{userId}/status")
    public ResponseEntity<?> getColdStartStatus(@PathVariable Long userId) {
        try {
            if (coldStartRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Service not available"));
            }
            
            boolean isColdStart = coldStartRecommendationService.isColdStartUser(userId);
            boolean canTransition = coldStartRecommendationService.canTransitionToMahout(userId);
            
            return ResponseEntity.ok(Map.of(
                "userId", userId,
                "isColdStart", isColdStart,
                "canTransitionToMahout", canTransition
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get cold-start recommendation explanation
     */
    @GetMapping("/cold-start/{userId}/explanation")
    public ResponseEntity<?> getColdStartExplanation(@PathVariable Long userId) {
        try {
            if (coldStartRecommendationService == null) {
                return ResponseEntity.ok(Map.of("error", "Service not available"));
            }
            
            Map<String, Object> explanation = 
                coldStartRecommendationService.getColdStartExplanation(userId);
            
            return ResponseEntity.ok(explanation);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
            }
        }
    }
