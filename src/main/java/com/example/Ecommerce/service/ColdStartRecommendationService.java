package com.example.Ecommerce.service;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInterest;
import com.example.Ecommerce.repository.OrderRepository;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.UserInteractionRepository;
import com.example.Ecommerce.repository.UserInterestRepository;
import com.example.Ecommerce.repository.UserRepository;
import com.example.Ecommerce.service.personalization.AgeGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Comprehensive Cold-Start Recommendation Service
 * 
 * Provides recommendations for new users with no interaction history by:
 * 1. Using demographic data (age, gender)
 * 2. Using user interests (categories, keywords)
 * 3. Using trending products
 * 4. Using best-selling products
 * 5. Seamlessly transitioning to Mahout once data exists
 */
@Service
public class ColdStartRecommendationService {
    
    private static final Logger logger = LoggerFactory.getLogger(ColdStartRecommendationService.class);
    
    // Weight distribution for cold-start signals
    private static final double DEMOGRAPHIC_WEIGHT = 0.35;  // 35% - age/gender-based
    private static final double INTEREST_WEIGHT = 0.30;     // 30% - user interests
    private static final double TRENDING_WEIGHT = 0.20;     // 20% - trending products
    private static final double BEST_SELLING_WEIGHT = 0.15; // 15% - best-selling products
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private UserInteractionRepository interactionRepository;
    
    @Autowired
    private UserInterestRepository userInterestRepository;
    
    @Autowired
    private TrendingProductService trendingProductService;
    
    @Autowired
    private BestSellingProductService bestSellingProductService;
    
    @Autowired(required = false)
    private MahoutRecommendationService mahoutRecommendationService;
    
    /**
     * Check if user is in cold-start state
     * User is in cold-start if they have:
     * - No orders
     * - No interactions (views, ratings, cart adds)
     * - Or very few interactions (< 3)
     */
    public boolean isColdStartUser(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return true;
        }
        
        // Check orders
        boolean hasOrders = !orderRepository.findByUserOrderByOrderDateDesc(user).isEmpty();
        if (hasOrders) {
            return false;
        }
        
        // Check interactions (include CART_ADD, PURCHASE, RATING, VIEW)
        // CART_ADD is important - it shows user interest even without purchase
        long interactionCount = interactionRepository.findByUser(user).stream()
            .filter(ui -> ui.getInteractionType() != null && 
                    ("CART_ADD".equals(ui.getInteractionType()) || 
                     "PURCHASE".equals(ui.getInteractionType()) || 
                     "RATING".equals(ui.getInteractionType())))
            .count();
        logger.debug("User {} interaction count: {} (CART_ADD/PURCHASE/RATING)", userId, interactionCount);
        return interactionCount < 3; // Threshold: less than 3 significant interactions = cold-start
    }
    
    /**
     * Get cold-start recommendations for a new user
     * 
     * Strategy:
     * 1. Try Mahout first (if user has minimal data, might work)
     * 2. Use demographic-based recommendations (age, gender)
     * 3. Use interest-based recommendations
     * 4. Use trending products
     * 5. Use best-selling products as fallback
     */
    public List<Product> getColdStartRecommendations(Long userId, int numRecommendations) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            logger.warn("User {} not found, returning best-selling products", userId);
            return bestSellingProductService.getBestSellingProducts(numRecommendations);
        }
        
        // Try Mahout first (might have minimal data)
        if (mahoutRecommendationService != null) {
            try {
                List<Product> mahoutRecs = mahoutRecommendationService.getRecommendations(userId, numRecommendations);
                if (!mahoutRecs.isEmpty()) {
                    logger.debug("Mahout recommendations available for user {}, transitioning from cold-start", userId);
                    return mahoutRecs;
                }
            } catch (Exception e) {
                logger.debug("Mahout not available for user {}, using cold-start strategies", userId);
            }
        }
        
        // Collect recommendations from multiple strategies
        Map<Product, Double> productScores = new HashMap<>();
        
        // 1. Demographic-based recommendations
        List<Product> demographicRecs = getDemographicBasedRecommendations(user, numRecommendations * 2);
        addToScores(productScores, demographicRecs, DEMOGRAPHIC_WEIGHT);
        
        // 2. Interest-based recommendations
        List<Product> interestRecs = getInterestBasedRecommendations(user, numRecommendations * 2);
        addToScores(productScores, interestRecs, INTEREST_WEIGHT);
        
        // 3. Trending products
        List<Product> trendingRecs = trendingProductService.getTrendingProducts(numRecommendations);
        addToScores(productScores, trendingRecs, TRENDING_WEIGHT);
        
        // 4. Best-selling products
        List<Product> bestSellingRecs = bestSellingProductService.getBestSellingProducts(numRecommendations);
        addToScores(productScores, bestSellingRecs, BEST_SELLING_WEIGHT);
        
        // Sort by combined score and return top N
        List<Product> recommendations = productScores.entrySet().stream()
            .sorted(Map.Entry.<Product, Double>comparingByValue().reversed())
            .map(Map.Entry::getKey)
            .filter(p -> p.getStock() > 0)
            .limit(numRecommendations)
            .collect(Collectors.toList());
        
        // If not enough recommendations, fill with best-selling
        if (recommendations.size() < numRecommendations) {
            Set<Long> recommendedIds = recommendations.stream()
                .map(Product::getId)
                .collect(Collectors.toSet());
            
            bestSellingRecs.stream()
                .filter(p -> !recommendedIds.contains(p.getId()))
                .limit(numRecommendations - recommendations.size())
                .forEach(recommendations::add);
        }
        
        logger.info("Generated {} cold-start recommendations for user {}", recommendations.size(), userId);
        if (logger.isDebugEnabled() && !recommendations.isEmpty()) {
            String productIds = recommendations.stream()
                .map(p -> String.valueOf(p.getId()))
                .collect(Collectors.joining(", "));
            logger.debug("Cold-start product IDs: [{}]", productIds);
        }
        return recommendations;
    }
    
    /**
     * Get demographic-based recommendations
     * Uses age and gender to find products popular with similar users
     */
    private List<Product> getDemographicBasedRecommendations(User user, int limit) {
        Integer age = user.getAge();
        String gender = user.getGender();
        
        if (age == null && gender == null) {
            return Collections.emptyList();
        }
        
        // Get age group
        AgeGroup ageGroup = AgeGroup.fromAge(age);
        
        // Find similar users based on demographics
        List<User> similarUsers = userRepository.findAll().stream()
            .filter(u -> !u.getId().equals(user.getId()))
            .filter(u -> matchesDemographics(u, age, gender, ageGroup))
            .collect(Collectors.toList());
        
        if (similarUsers.isEmpty()) {
            logger.debug("No similar users found for demographics: age={}, gender={}", age, gender);
            return Collections.emptyList();
        }
        
        // Get products purchased by similar users
        Map<Product, Long> productFrequency = new HashMap<>();
        for (User similarUser : similarUsers) {
            orderRepository.findByUserOrderByOrderDateDesc(similarUser).stream()
                .flatMap(order -> order.getOrderItems().stream())
                .forEach(item -> {
                    productFrequency.merge(
                        item.getProduct(),
                        (long) item.getQuantity(),
                        Long::sum
                    );
                });
        }
        
        // Sort by frequency and return top products
        return productFrequency.entrySet().stream()
            .sorted(Map.Entry.<Product, Long>comparingByValue().reversed())
            .map(Map.Entry::getKey)
            .filter(p -> p.getStock() > 0)
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Get interest-based recommendations
     * Uses user's declared interests (categories, keywords)
     */
    private List<Product> getInterestBasedRecommendations(User user, int limit) {
        List<UserInterest> interests = userInterestRepository.findByUserOrderByWeightDesc(user);
        
        if (interests.isEmpty()) {
            return Collections.emptyList();
        }
        
        // Group interests by type
        Map<String, List<UserInterest>> interestsByType = interests.stream()
            .collect(Collectors.groupingBy(UserInterest::getInterestType));
        
        Set<Product> recommendedProducts = new HashSet<>();
        
        // Process category interests
        List<UserInterest> categoryInterests = interestsByType.getOrDefault("CATEGORY", Collections.emptyList());
        for (UserInterest interest : categoryInterests) {
            List<Product> categoryProducts = productRepository.findAll().stream()
                .filter(p -> p.getCategory().equalsIgnoreCase(interest.getValue()))
                .filter(p -> p.getStock() > 0)
                .limit(limit / categoryInterests.size() + 1)
                .collect(Collectors.toList());
            recommendedProducts.addAll(categoryProducts);
        }
        
        // Process keyword interests (search in product name/description)
        List<UserInterest> keywordInterests = interestsByType.getOrDefault("KEYWORD", Collections.emptyList());
        for (UserInterest interest : keywordInterests) {
            String keyword = interest.getValue().toLowerCase();
            List<Product> keywordProducts = productRepository.findAll().stream()
                .filter(p -> p.getStock() > 0)
                .filter(p -> p.getName().toLowerCase().contains(keyword) ||
                           (p.getDescription() != null && p.getDescription().toLowerCase().contains(keyword)))
                .limit(limit / keywordInterests.size() + 1)
                .collect(Collectors.toList());
            recommendedProducts.addAll(keywordProducts);
        }
        
        return recommendedProducts.stream()
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Check if a user matches target demographics
     */
    private boolean matchesDemographics(User candidate, Integer targetAge, String targetGender, AgeGroup targetAgeGroup) {
        boolean ageMatch = true;
        boolean genderMatch = true;
        
        // Age matching
        if (targetAge != null && candidate.getAge() != null) {
            if (targetAgeGroup != null) {
                AgeGroup candidateAgeGroup = AgeGroup.fromAge(candidate.getAge());
                ageMatch = targetAgeGroup == candidateAgeGroup;
            } else {
                // Fallback: within 5 years
                ageMatch = Math.abs(targetAge - candidate.getAge()) <= 5;
            }
        }
        
        // Gender matching
        if (targetGender != null && candidate.getGender() != null) {
            genderMatch = targetGender.equalsIgnoreCase(candidate.getGender());
        }
        
        return ageMatch && genderMatch;
    }
    
    /**
     * Add products to score map with weight
     */
    private void addToScores(Map<Product, Double> scores, List<Product> products, double weight) {
        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            // Position-based score: first product gets full weight, decreases with position
            double positionScore = 1.0 / (1.0 + i * 0.1);
            double score = weight * positionScore;
            scores.merge(product, score, Double::sum);
        }
    }
    
    /**
     * Get recommendation explanation for cold-start user
     */
    public Map<String, Object> getColdStartExplanation(Long userId) {
        Map<String, Object> explanation = new HashMap<>();
        
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            explanation.put("error", "User not found");
            return explanation;
        }
        
        explanation.put("userId", userId);
        explanation.put("isColdStart", isColdStartUser(userId));
        explanation.put("age", user.getAge());
        explanation.put("gender", user.getGender());
        explanation.put("ageGroup", AgeGroup.fromAge(user.getAge()) != null ? 
            AgeGroup.fromAge(user.getAge()).getLabel() : "Unknown");
        
        // Get interests
        List<UserInterest> interests = userInterestRepository.findByUserOrderByWeightDesc(user);
        explanation.put("interests", interests.stream()
            .map(ui -> Map.of(
                "type", ui.getInterestType(),
                "value", ui.getValue(),
                "weight", ui.getWeight()
            ))
            .collect(Collectors.toList()));
        
        // Get strategy weights
        explanation.put("strategyWeights", Map.of(
            "demographic", DEMOGRAPHIC_WEIGHT,
            "interest", INTEREST_WEIGHT,
            "trending", TRENDING_WEIGHT,
            "bestSelling", BEST_SELLING_WEIGHT
        ));
        
        return explanation;
    }
    
    /**
     * Check if user can transition to Mahout recommendations
     * Returns true if user has enough interaction history
     */
    public boolean canTransitionToMahout(Long userId) {
        return !isColdStartUser(userId);
    }
    
    /**
     * Get hybrid recommendations (cold-start + Mahout if available)
     * Seamlessly transitions from cold-start to Mahout as user data accumulates
     */
    public List<Product> getHybridRecommendations(Long userId, int numRecommendations) {
        // Check if we can use Mahout
        if (canTransitionToMahout(userId) && mahoutRecommendationService != null) {
            try {
                List<Product> mahoutRecs = mahoutRecommendationService.getRecommendations(userId, numRecommendations);
                if (!mahoutRecs.isEmpty()) {
                    logger.info("User {} transitioning to Mahout recommendations", userId);
                    return mahoutRecs;
                }
            } catch (Exception e) {
                logger.debug("Mahout failed for user {}, falling back to cold-start", userId);
            }
        }
        
        // Use cold-start strategies
        return getColdStartRecommendations(userId, numRecommendations);
    }
}

