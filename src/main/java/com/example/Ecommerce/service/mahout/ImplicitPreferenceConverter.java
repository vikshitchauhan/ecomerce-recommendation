package com.example.Ecommerce.service.mahout;

import com.example.Ecommerce.model.UserInteraction;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts implicit user interactions to Mahout-compatible preference scores
 * 
 * Implicit Feedback Principles:
 * 1. Different actions have different weights (purchase > cart > view)
 * 2. Frequency matters (multiple interactions = stronger preference)
 * 3. Recency matters (recent actions = higher score)
 * 4. Aggregation of multiple interactions for same user-product pair
 */
@Component
public class ImplicitPreferenceConverter {
    
    /**
     * Action weights for different interaction types
     * Higher weight = stronger signal of preference
     */
    public static final Map<String, Double> ACTION_WEIGHTS = new HashMap<>();
    
    static {
        // Purchase is the strongest signal
        ACTION_WEIGHTS.put("PURCHASE", 10.0);
        
        // Cart addition shows strong intent
        ACTION_WEIGHTS.put("CART_ADD", 5.0);
        
        // Ratings provide explicit feedback
        ACTION_WEIGHTS.put("RATING", 8.0); // Will be combined with rating value
        
        // View/click shows interest but weaker signal
        ACTION_WEIGHTS.put("VIEW", 1.0);
        
        // Search click (if product clicked from search results)
        ACTION_WEIGHTS.put("SEARCH_CLICK", 2.0);
    }
    
    /**
     * Temporal decay factor per day
     * Actions older than this many days get reduced weight
     */
    private static final double TEMPORAL_DECAY_PER_DAY = 0.01; // 1% decay per day
    
    /**
     * Maximum days for full weight (no decay)
     */
    private static final int MAX_DAYS_FOR_FULL_WEIGHT = 30;
    
    /**
     * Base preference score range (0.0 to 10.0)
     * Mahout works best with positive values
     */
    private static final double MIN_PREFERENCE = 0.1;
    private static final double MAX_PREFERENCE = 10.0;
    
    /**
     * Convert a single interaction to preference score
     * 
     * @param interaction User interaction
     * @return Preference score (0.1 to 10.0)
     */
    public double convertInteractionToPreference(UserInteraction interaction) {
        String interactionType = interaction.getInteractionType();
        double baseWeight = ACTION_WEIGHTS.getOrDefault(interactionType, 1.0);
        
        // Adjust for rating if applicable
        if ("RATING".equals(interactionType) && interaction.getRating() != null) {
            // Scale rating (1-5) to preference (0.5 * baseWeight to baseWeight)
            double ratingScale = (interaction.getRating() / 5.0);
            baseWeight = baseWeight * ratingScale;
        }
        
        // Apply temporal decay for older interactions
        double temporalFactor = calculateTemporalDecay(interaction.getTimestamp());
        
        double preference = baseWeight * temporalFactor;
        
        // Normalize to valid range
        return Math.max(MIN_PREFERENCE, Math.min(MAX_PREFERENCE, preference));
    }
    
    /**
     * Aggregate multiple interactions for same user-product pair
     * Uses log scaling to prevent single user from dominating
     * 
     * Formula: aggregated_score = base_weight * log(1 + interaction_count)
     * 
     * @param interactions List of interactions for same user-product pair
     * @return Aggregated preference score
     */
    public double aggregateInteractions(List<UserInteraction> interactions) {
        if (interactions == null || interactions.isEmpty()) {
            return 0.0;
        }
        
        // Calculate base score from all interactions
        double totalScore = 0.0;
        int interactionCount = 0;
        
        for (UserInteraction interaction : interactions) {
            totalScore += convertInteractionToPreference(interaction);
            interactionCount++;
        }
        
        // Average score
        double averageScore = totalScore / interactionCount;
        
        // Apply log scaling for frequency bonus
        // More interactions = stronger preference, but with diminishing returns
        double frequencyMultiplier = Math.log1p(interactionCount); // log(1 + count)
        
        // Cap frequency multiplier to prevent over-weighting
        frequencyMultiplier = Math.min(frequencyMultiplier, 2.0);
        
        double aggregatedScore = averageScore * frequencyMultiplier;
        
        return Math.max(MIN_PREFERENCE, Math.min(MAX_PREFERENCE, aggregatedScore));
    }
    
    /**
     * Calculate temporal decay factor
     * Recent actions get full weight, older actions decay
     * 
     * @param timestamp Interaction timestamp
     * @return Decay factor (1.0 for recent, decreasing for older)
     */
    private double calculateTemporalDecay(LocalDateTime timestamp) {
        if (timestamp == null) {
            return 1.0; // No timestamp = no decay
        }
        
        long daysSince = ChronoUnit.DAYS.between(timestamp, LocalDateTime.now());
        
        if (daysSince <= MAX_DAYS_FOR_FULL_WEIGHT) {
            return 1.0; // Full weight for recent interactions
        }
        
        // Exponential decay for older interactions
        double decayFactor = Math.exp(-TEMPORAL_DECAY_PER_DAY * (daysSince - MAX_DAYS_FOR_FULL_WEIGHT));
        
        // Minimum decay factor (don't let it go to zero)
        return Math.max(0.1, decayFactor);
    }
    
    /**
     * Get preference score with explicit weight override
     * Useful for custom weighting scenarios
     */
    public double convertWithCustomWeight(UserInteraction interaction, double customWeight) {
        double temporalFactor = calculateTemporalDecay(interaction.getTimestamp());
        
        // Adjust for rating if applicable
        if ("RATING".equals(interaction.getInteractionType()) && interaction.getRating() != null) {
            customWeight = customWeight * (interaction.getRating() / 5.0);
        }
        
        double preference = customWeight * temporalFactor;
        return Math.max(MIN_PREFERENCE, Math.min(MAX_PREFERENCE, preference));
    }
    
    /**
     * Calculate preference based on interaction frequency pattern
     * Handles cases where user interacts multiple times in short period
     */
    public double calculatePreferenceWithFrequencyPattern(List<UserInteraction> interactions) {
        if (interactions == null || interactions.isEmpty()) {
            return 0.0;
        }
        
        // Group by interaction type
        Map<String, Integer> typeCounts = new HashMap<>();
        double weightedSum = 0.0;
        
        for (UserInteraction interaction : interactions) {
            String type = interaction.getInteractionType();
            typeCounts.put(type, typeCounts.getOrDefault(type, 0) + 1);
            
            double interactionScore = convertInteractionToPreference(interaction);
            weightedSum += interactionScore;
        }
        
        // Boost if user has multiple types of interactions (engagement diversity)
        int uniqueTypes = typeCounts.size();
        double diversityBonus = 1.0 + (uniqueTypes - 1) * 0.1; // 10% bonus per additional type
        
        // Boost if purchase exists (strongest signal)
        if (typeCounts.containsKey("PURCHASE")) {
            diversityBonus += 0.5; // Additional 50% bonus for purchase
        }
        
        double avgScore = weightedSum / interactions.size();
        return Math.max(MIN_PREFERENCE, Math.min(MAX_PREFERENCE, avgScore * diversityBonus));
    }
}









