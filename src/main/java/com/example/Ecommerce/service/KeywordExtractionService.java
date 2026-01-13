package com.example.Ecommerce.service;

import com.example.Ecommerce.model.KeywordCategoryMapping;
import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.SearchHistory;
import com.example.Ecommerce.repository.KeywordCategoryMappingRepository;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.SearchHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for extracting keywords from search queries and mapping them to categories
 * 
 * Features:
 * - Extracts meaningful keywords from search queries
 * - Maps keywords to product categories
 * - Learns mappings from user behavior
 * - Provides category suggestions based on keywords
 */
@Service
public class KeywordExtractionService {
    
    private static final Logger logger = LoggerFactory.getLogger(KeywordExtractionService.class);
    
    // Common stop words to filter out
    private static final Set<String> STOP_WORDS = Set.of(
        "the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for",
        "of", "with", "by", "from", "as", "is", "was", "are", "were", "be",
        "been", "have", "has", "had", "do", "does", "did", "will", "would",
        "should", "could", "may", "might", "must", "can", "this", "that",
        "these", "those", "i", "you", "he", "she", "it", "we", "they"
    );
    
    @Autowired
    private KeywordCategoryMappingRepository mappingRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private SearchHistoryRepository searchHistoryRepository;
    
    /**
     * Extract keywords from a search query
     * Removes stop words and normalizes the text
     */
    public Set<String> extractKeywords(String query) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptySet();
        }
        
        String normalized = query.toLowerCase().trim();
        
        // Split by whitespace and punctuation
        String[] words = normalized.split("[\\s\\p{Punct}]+");
        
        Set<String> keywords = new HashSet<>();
        for (String word : words) {
            word = word.trim();
            // Filter out stop words and very short words
            if (word.length() > 2 && !STOP_WORDS.contains(word)) {
                keywords.add(word);
            }
        }
        
        return keywords;
    }
    
    /**
     * Extract keywords from multiple search queries
     */
    public Set<String> extractKeywords(List<SearchHistory> searches) {
        Set<String> allKeywords = new HashSet<>();
        for (SearchHistory search : searches) {
            allKeywords.addAll(extractKeywords(search.getQuery()));
        }
        return allKeywords;
    }
    
    /**
     * Map keywords to categories using existing mappings
     * Returns a map of category -> confidence score
     */
    public Map<String, Double> mapKeywordsToCategories(Set<String> keywords) {
        Map<String, Double> categoryScores = new HashMap<>();
        
        for (String keyword : keywords) {
            List<KeywordCategoryMapping> mappings = 
                mappingRepository.findByKeywordOrderByConfidenceDesc(keyword);
            
            for (KeywordCategoryMapping mapping : mappings) {
                String category = mapping.getCategory();
                double confidence = mapping.getConfidence();
                
                // Aggregate confidence scores (use max for same category)
                categoryScores.merge(category, confidence, Math::max);
            }
        }
        
        return categoryScores;
    }
    
    /**
     * Get top categories for a set of keywords
     */
    public List<String> getTopCategories(Set<String> keywords, int limit) {
        Map<String, Double> categoryScores = mapKeywordsToCategories(keywords);
        
        return categoryScores.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .limit(limit)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }
    
    /**
     * Learn keyword-to-category mapping from user behavior
     * When a user searches for a keyword and clicks on a product, we learn the association
     */
    @Transactional
    public void learnMappingFromBehavior(String keyword, String category, double confidenceBoost) {
        if (keyword == null || category == null || keyword.trim().isEmpty() || category.trim().isEmpty()) {
            return;
        }
        
        keyword = keyword.toLowerCase().trim();
        
        Optional<KeywordCategoryMapping> existing = 
            mappingRepository.findByKeywordAndCategory(keyword, category);
        
        if (existing.isPresent()) {
            // Update existing mapping
            KeywordCategoryMapping mapping = existing.get();
            
            // Increase confidence based on usage
            double newConfidence = Math.min(1.0, mapping.getConfidence() + confidenceBoost);
            mapping.setConfidence(newConfidence);
            mapping.setUsageCount(mapping.getUsageCount() + 1);
            
            mappingRepository.save(mapping);
            logger.debug("Updated mapping: {} -> {} (confidence: {})", keyword, category, newConfidence);
        } else {
            // Create new mapping
            KeywordCategoryMapping mapping = new KeywordCategoryMapping();
            mapping.setKeyword(keyword);
            mapping.setCategory(category);
            mapping.setConfidence(Math.min(1.0, confidenceBoost));
            mapping.setUsageCount(1L);
            mapping.setSource("LEARNED");
            
            mappingRepository.save(mapping);
            logger.debug("Created new mapping: {} -> {} (confidence: {})", keyword, category, confidenceBoost);
        }
    }
    
    /**
     * Learn mappings from search history and clicked products
     * Analyzes search queries and the categories of clicked products
     */
    @Transactional
    public void learnMappingsFromSearchHistory(Long userId, int days) {
        // This would be called periodically to learn from user behavior
        // Implementation would analyze search history and clicked products
        logger.info("Learning keyword-category mappings from search history for user {}", userId);
        
        // Get recent searches with clicks
        // For each search, extract keywords and map to clicked product's category
        // This is a simplified version - in production, you'd want more sophisticated learning
    }
    
    /**
     * Auto-learn mappings from product data
     * Creates initial mappings based on product names, descriptions, and categories
     */
    @Transactional
    public void initializeMappingsFromProducts() {
        logger.info("Initializing keyword-category mappings from product data");
        
        List<Product> products = productRepository.findAll();
        int count = 0;
        
        for (Product product : products) {
            Set<String> keywords = extractKeywords(product.getName() + " " + product.getDescription());
            
            for (String keyword : keywords) {
                learnMappingFromBehavior(keyword, product.getCategory(), 0.3); // Lower initial confidence
            }
            
            count++;
            if (count % 100 == 0) {
                logger.debug("Processed {} products for keyword mapping", count);
            }
        }
        
        logger.info("Initialized keyword mappings from {} products", count);
    }
    
    /**
     * Get suggested categories for a search query
     */
    public List<String> suggestCategories(String query) {
        Set<String> keywords = extractKeywords(query);
        return getTopCategories(keywords, 5);
    }
}

