package com.example.Ecommerce.service.mahout;

import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInteraction;
import com.example.Ecommerce.repository.OrderRepository;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.SearchHistoryRepository;
import com.example.Ecommerce.repository.UserInteractionRepository;
import org.apache.mahout.cf.taste.common.TasteException;
import org.apache.mahout.cf.taste.impl.model.file.FileDataModel;
import org.apache.mahout.cf.taste.model.DataModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Builds Mahout DataModel from implicit user feedback
 * 
 * Data Format: CSV file with format: userId,itemId,preference
 * - userId: Mahout internal user ID (1-indexed)
 * - itemId: Mahout internal item/product ID (1-indexed)
 * - preference: Implicit preference score (0.1 to 10.0)
 */
@Service
public class MahoutDataModelBuilder {
    
    private static final Logger logger = LoggerFactory.getLogger(MahoutDataModelBuilder.class);
    
    @Autowired
    private UserInteractionRepository interactionRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private SearchHistoryRepository searchHistoryRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private ImplicitPreferenceConverter preferenceConverter;
    
    // ID mappings for Mahout (uses sequential 1-based IDs)
    private Map<Long, Long> dbToMahoutUserIdMap = new HashMap<>();
    private Map<Long, Long> mahoutToDbUserIdMap = new HashMap<>();
    private Map<Long, Long> dbToMahoutProductIdMap = new HashMap<>();
    private Map<Long, Long> mahoutToDbProductIdMap = new HashMap<>();
    
    /**
     * Build Mahout DataModel from all available implicit feedback
     * 
     * @return Mahout DataModel ready for recommendation
     */
    public DataModel buildDataModel() throws IOException, TasteException {
        return buildDataModel(null);
    }
    
    /**
     * Build Mahout DataModel with optional time window
     * 
     * @param since Only include interactions after this timestamp (null = all time)
     * @return Mahout DataModel
     */
    public DataModel buildDataModel(LocalDateTime since) throws IOException, TasteException {
        logger.info("Building Mahout DataModel from implicit feedback (since: {})", since);
        
        // Collect all user interactions
        List<UserInteraction> allInteractions = getAllInteractions(since);
        
        if (allInteractions.isEmpty()) {
            logger.warn("No interactions found, creating empty DataModel");
            return createEmptyDataModel();
        }
        
        // Build ID mappings
        buildIdMappings(allInteractions);
        
        // Aggregate interactions by user-product pair
        Map<String, List<UserInteraction>> aggregatedInteractions = aggregateInteractionsByUserProduct(allInteractions);
        
        // Create CSV file for Mahout
        File csvFile = createMahoutCsvFile(aggregatedInteractions);
        
        logger.info("Created Mahout CSV file with {} user-product preferences", aggregatedInteractions.size());
        
        // Build and return DataModel
        DataModel dataModel = new FileDataModel(csvFile);
        
        logger.info("Mahout DataModel built successfully: {} users, {} items", 
            dataModel.getNumUsers(), dataModel.getNumItems());
        
        return dataModel;
    }
    
    /**
     * Get all interactions from database
     * Includes: views, cart adds, purchases, ratings, search clicks
     */
    private List<UserInteraction> getAllInteractions(LocalDateTime since) {
        List<UserInteraction> interactions = new ArrayList<>();
        
        if (since != null) {
            // Get interactions after timestamp
            interactions = interactionRepository.findAll().stream()
                .filter(ui -> ui.getTimestamp().isAfter(since))
                .collect(Collectors.toList());
        } else {
            // Get all interactions
            interactions = interactionRepository.findAll();
        }
        
        // Note: Search clicks can be added here if needed
        // For now, we use UserInteraction table
        
        return interactions;
    }
    
    /**
     * Build bidirectional ID mappings between database IDs and Mahout IDs
     * Mahout requires sequential 1-based IDs
     */
    private void buildIdMappings(List<UserInteraction> interactions) {
        dbToMahoutUserIdMap.clear();
        mahoutToDbUserIdMap.clear();
        dbToMahoutProductIdMap.clear();
        mahoutToDbProductIdMap.clear();
        
        // Extract unique user and product IDs
        Set<Long> userIds = interactions.stream()
            .map(ui -> ui.getUser().getId())
            .collect(Collectors.toSet());
        
        Set<Long> productIds = interactions.stream()
            .map(ui -> ui.getProduct().getId())
            .collect(Collectors.toSet());
        
        // Create user ID mappings (Mahout uses 1-based indexing)
        long mahoutUserId = 1L;
        for (Long dbUserId : userIds) {
            dbToMahoutUserIdMap.put(dbUserId, mahoutUserId);
            mahoutToDbUserIdMap.put(mahoutUserId, dbUserId);
            mahoutUserId++;
        }
        
        // Create product ID mappings
        long mahoutProductId = 1L;
        for (Long dbProductId : productIds) {
            dbToMahoutProductIdMap.put(dbProductId, mahoutProductId);
            mahoutToDbProductIdMap.put(mahoutProductId, dbProductId);
            mahoutProductId++;
        }
        
        logger.debug("Built ID mappings: {} users, {} products", userIds.size(), productIds.size());
    }
    
    /**
     * Aggregate multiple interactions for same user-product pair
     * Key format: "userId:productId"
     */
    private Map<String, List<UserInteraction>> aggregateInteractionsByUserProduct(
            List<UserInteraction> interactions) {
        
        Map<String, List<UserInteraction>> aggregated = new HashMap<>();
        
        for (UserInteraction interaction : interactions) {
            String key = interaction.getUser().getId() + ":" + interaction.getProduct().getId();
            aggregated.computeIfAbsent(key, k -> new ArrayList<>()).add(interaction);
        }
        
        return aggregated;
    }
    
    /**
     * Create Mahout-compatible CSV file
     * Format: userId,itemId,preference
     */
    private File createMahoutCsvFile(Map<String, List<UserInteraction>> aggregatedInteractions) 
            throws IOException {
        
        File tempFile = File.createTempFile("mahout_implicit_", ".csv");
        tempFile.deleteOnExit();
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(tempFile))) {
            // Write header comment (optional, Mahout will skip if starts with #)
            writer.println("# Mahout DataModel - Implicit Feedback");
            writer.println("# Format: userId,itemId,preference");
            writer.println("# Generated: " + LocalDateTime.now());
            
            // Write data rows
            for (Map.Entry<String, List<UserInteraction>> entry : aggregatedInteractions.entrySet()) {
                List<UserInteraction> interactions = entry.getValue();
                
                // Get user and product IDs from first interaction
                UserInteraction first = interactions.get(0);
                Long dbUserId = first.getUser().getId();
                Long dbProductId = first.getProduct().getId();
                
                // Convert to Mahout IDs
                Long mahoutUserId = dbToMahoutUserIdMap.get(dbUserId);
                Long mahoutProductId = dbToMahoutProductIdMap.get(dbProductId);
                
                if (mahoutUserId == null || mahoutProductId == null) {
                    logger.warn("Missing ID mapping for user {} or product {}", dbUserId, dbProductId);
                    continue;
                }
                
                // Aggregate preference score from all interactions
                double preference = preferenceConverter.aggregateInteractions(interactions);
                
                // Write CSV row: userId,itemId,preference
                writer.printf("%d,%d,%.4f%n", mahoutUserId, mahoutProductId, preference);
            }
        }
        
        return tempFile;
    }
    
    /**
     * Create empty DataModel (placeholder when no data)
     */
    private DataModel createEmptyDataModel() throws IOException, TasteException {
        File tempFile = File.createTempFile("mahout_empty_", ".csv");
        tempFile.deleteOnExit();
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(tempFile))) {
            // Single dummy entry
            writer.println("1,1,1.0");
        }
        
        return new FileDataModel(tempFile);
    }
    
    /**
     * Get database user ID from Mahout user ID
     */
    public Long getDbUserId(Long mahoutUserId) {
        return mahoutToDbUserIdMap.get(mahoutUserId);
    }
    
    /**
     * Get Mahout user ID from database user ID
     */
    public Long getMahoutUserId(Long dbUserId) {
        return dbToMahoutUserIdMap.get(dbUserId);
    }
    
    /**
     * Get database product ID from Mahout item ID
     */
    public Long getDbProductId(Long mahoutItemId) {
        return mahoutToDbProductIdMap.get(mahoutItemId);
    }
    
    /**
     * Get Mahout item ID from database product ID
     */
    public Long getMahoutProductId(Long dbProductId) {
        return dbToMahoutProductIdMap.get(dbProductId);
    }
    
    /**
     * Clear all mappings (useful when rebuilding model)
     */
    public void clearMappings() {
        dbToMahoutUserIdMap.clear();
        mahoutToDbUserIdMap.clear();
        dbToMahoutProductIdMap.clear();
        mahoutToDbProductIdMap.clear();
    }
    
    /**
     * Get statistics about the current DataModel
     */
    public Map<String, Object> getDataModelStats(DataModel dataModel) {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            stats.put("numUsers", dataModel.getNumUsers());
            stats.put("numItems", dataModel.getNumItems());
            stats.put("dbUsersMapped", dbToMahoutUserIdMap.size());
            stats.put("dbProductsMapped", dbToMahoutProductIdMap.size());
        } catch (TasteException e) {
            logger.error("Error getting DataModel stats", e);
        }
        
        return stats;
    }
}









