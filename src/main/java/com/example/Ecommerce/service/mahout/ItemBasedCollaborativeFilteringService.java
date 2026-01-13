package com.example.Ecommerce.service.mahout;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.UserRepository;
import org.apache.mahout.cf.taste.common.TasteException;
import org.apache.mahout.cf.taste.impl.recommender.GenericItemBasedRecommender;
import org.apache.mahout.cf.taste.impl.similarity.*;
import org.apache.mahout.cf.taste.model.DataModel;
import org.apache.mahout.cf.taste.recommender.ItemBasedRecommender;
import org.apache.mahout.cf.taste.recommender.RecommendedItem;
import org.apache.mahout.cf.taste.similarity.ItemSimilarity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Item-Based Collaborative Filtering Service
 * 
 * Item-based CF recommends items similar to items the user has interacted with.
 * This is better for e-commerce because:
 * 1. Items are more stable than users (better for recommendation explanation)
 * 2. More scalable (item similarities can be pre-computed)
 * 3. Handles new users better (can recommend based on items they view)
 * 4. Better for sparse data (items have more interactions than users)
 * 
 * Algorithm:
 * - Compute item-item similarity matrix
 * - For each item user interacted with, find similar items
 * - Aggregate recommendations and return top N
 */
@Service
public class ItemBasedCollaborativeFilteringService {
    
    private static final Logger logger = LoggerFactory.getLogger(ItemBasedCollaborativeFilteringService.class);
    
    @Autowired
    private MahoutDataModelBuilder dataModelBuilder;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    // Cached recommender instance (thread-safe lazy initialization)
    private volatile ItemBasedRecommender recommender;
    private volatile DataModel cachedDataModel;
    private volatile ItemSimilarity cachedItemSimilarity;
    
    /**
     * Get top N recommendations for a user using item-based collaborative filtering
     * 
     * @param userId Database user ID
     * @param numRecommendations Number of recommendations to return
     * @return List of recommended products
     */
    public List<Product> getRecommendations(Long userId, int numRecommendations) {
        try {
            // Initialize recommender if needed
            ItemBasedRecommender itemRecommender = getRecommender();
            
            // Get Mahout user ID
            Long mahoutUserId = dataModelBuilder.getMahoutUserId(userId);
            if (mahoutUserId == null) {
                logger.debug("User {} not found in DataModel, returning empty recommendations", userId);
                return Collections.emptyList();
            }
            
            // Get recommendations from Mahout
            List<RecommendedItem> mahoutRecommendations = itemRecommender.recommend(mahoutUserId, numRecommendations);
            
            if (mahoutRecommendations.isEmpty()) {
                logger.debug("No recommendations found for user {}", userId);
                return Collections.emptyList();
            }
            
            // Convert Mahout item IDs back to database product IDs
            List<Product> products = mahoutRecommendations.stream()
                .map(item -> {
                    Long dbProductId = dataModelBuilder.getDbProductId(item.getItemID());
                    if (dbProductId != null) {
                        return productRepository.findById(dbProductId).orElse(null);
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .filter(p -> p.getStock() > 0) // Only in-stock products
                .collect(Collectors.toList());
            
            logger.info("Item-based CF: Found {} recommendations for user {}", products.size(), userId);
            return products;
            
        } catch (TasteException e) {
            logger.error("Error getting item-based recommendations for user {}", userId, e);
            return Collections.emptyList();
        } catch (Exception e) {
            logger.error("Unexpected error in item-based recommendations", e);
            return Collections.emptyList();
        }
    }
    
    /**
     * Get similar items to a given product (item-item similarity)
     * Useful for "customers who bought X also bought Y" recommendations
     * 
     * @param productId Database product ID
     * @param numSimilarItems Number of similar items to return
     * @return List of similar products
     */
    public List<Product> getSimilarItems(Long productId, int numSimilarItems) {
        try {
            ItemBasedRecommender itemRecommender = getRecommender();
            
            // Get Mahout item ID
            Long mahoutItemId = dataModelBuilder.getMahoutProductId(productId);
            if (mahoutItemId == null) {
                logger.debug("Product {} not found in DataModel", productId);
                return Collections.emptyList();
            }
            
            // Get most similar items
            // Use ItemSimilarity directly to find similar items
            ItemSimilarity itemSimilarity = cachedItemSimilarity;
            
            // Get all items and calculate similarities
            // Note: In production, you might want to cache this
            List<RecommendedItem> similarItems = new ArrayList<>();
            
            // Iterate through items and find most similar
            // Note: For large catalogs, consider pre-computing similarity matrix
            DataModel dataModel = ((GenericItemBasedRecommender) itemRecommender).getDataModel();
            org.apache.mahout.cf.taste.impl.common.LongPrimitiveIterator itemIterator = dataModel.getItemIDs();
            while (itemIterator.hasNext()) {
                long otherItemId = itemIterator.nextLong();
                if (otherItemId == mahoutItemId.longValue()) {
                    continue; // Skip self
                }
                
                try {
                    double similarity = itemSimilarity.itemSimilarity(mahoutItemId, otherItemId);
                    if (!Double.isNaN(similarity) && !Double.isInfinite(similarity) && similarity > 0.1) {
                        similarItems.add(new SimpleRecommendedItem(otherItemId, (float) similarity));
                    }
                } catch (TasteException e) {
                    // Skip items with calculation errors
                    continue;
                }
            }
            
            // Sort by similarity and limit
            similarItems.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
            similarItems = similarItems.stream()
                .limit(numSimilarItems)
                .collect(Collectors.toList());
            
            // Convert to Product entities
            return similarItems.stream()
                .map(item -> {
                    Long dbProductId = dataModelBuilder.getDbProductId(item.getItemID());
                    if (dbProductId != null && !dbProductId.equals(productId)) {
                        return productRepository.findById(dbProductId).orElse(null);
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .filter(p -> p.getStock() > 0)
                .collect(Collectors.toList());
            
        } catch (TasteException e) {
            logger.error("Error getting similar items for product {}", productId, e);
            return Collections.emptyList();
        } catch (Exception e) {
            logger.error("Unexpected error getting similar items", e);
            return Collections.emptyList();
        }
    }
    
    /**
     * Get item-based recommender with lazy initialization
     * Uses double-checked locking for thread safety
     */
    private ItemBasedRecommender getRecommender() throws TasteException {
        if (recommender == null) {
            synchronized (this) {
                if (recommender == null) {
                    initializeRecommender();
                }
            }
        }
        return recommender;
    }
    
    /**
     * Initialize item-based recommender
     * Chooses appropriate similarity metric based on data characteristics
     */
    private void initializeRecommender() throws TasteException {
        logger.info("Initializing item-based collaborative filtering recommender...");
        
        try {
            // Build or get cached DataModel
            DataModel dataModel = dataModelBuilder.buildDataModel();
            cachedDataModel = dataModel;
            
            // Choose similarity metric based on data sparsity
            ItemSimilarity similarity = chooseSimilarityMetric(dataModel);
            cachedItemSimilarity = similarity;
            
            // Create item-based recommender
            recommender = new GenericItemBasedRecommender(dataModel, similarity);
            
            logger.info("Item-based recommender initialized successfully. DataModel: {} users, {} items",
                dataModel.getNumUsers(), dataModel.getNumItems());
            
        } catch (Exception e) {
            logger.error("Failed to initialize item-based recommender", e);
            throw new TasteException("Initialization failed", e);
        }
    }
    
    /**
     * Choose appropriate similarity metric based on data characteristics
     * Different metrics handle sparse data differently
     * 
     * @param dataModel The data model to analyze
     * @return Best ItemSimilarity metric for the data
     */
    private ItemSimilarity chooseSimilarityMetric(DataModel dataModel) throws TasteException {
        try {
            // Calculate data sparsity
            long totalPossiblePreferences = (long) dataModel.getNumUsers() * dataModel.getNumItems();
            long actualPreferences = dataModel.getNumUsers() * 10; // Rough estimate
            double sparsity = 1.0 - ((double) actualPreferences / totalPossiblePreferences);
            
            logger.info("DataModel sparsity: {:.2f}%", sparsity * 100);
            
            // Choose metric based on sparsity and data characteristics
            if (sparsity > 0.95) {
                // Very sparse data - use LogLikelihoodSimilarity (best for binary/sparse data)
                logger.info("Using LogLikelihoodSimilarity for very sparse data");
                return new LogLikelihoodSimilarity(dataModel);
            } else if (sparsity > 0.85) {
                // Sparse data - use UncenteredCosineSimilarity (good for implicit feedback)
                logger.info("Using UncenteredCosineSimilarity for sparse data");
                return new UncenteredCosineSimilarity(dataModel);
            } else {
                // Dense data - use PearsonCorrelation (good for explicit ratings)
                logger.info("Using PearsonCorrelationSimilarity for dense data");
                return new PearsonCorrelationSimilarity(dataModel);
            }
            
        } catch (Exception e) {
            // Fallback to CosineSimilarity if analysis fails
            logger.warn("Could not analyze data, using UncenteredCosineSimilarity as default", e);
            return new UncenteredCosineSimilarity(dataModel);
        }
    }
    
    /**
     * Refresh recommender with latest data
     * Useful when new interactions are added
     */
    public synchronized void refreshRecommender() {
        logger.info("Refreshing item-based recommender...");
        recommender = null;
        cachedDataModel = null;
        cachedItemSimilarity = null;
        dataModelBuilder.clearMappings();
        
        try {
            initializeRecommender();
            logger.info("Recommender refreshed successfully");
        } catch (TasteException e) {
            logger.error("Failed to refresh recommender", e);
        }
    }
    
    /**
     * Get recommendation explanation (why items were recommended)
     * Useful for debugging and user transparency
     * 
     * @param userId Database user ID
     * @param productId Database product ID
     * @return Explanation string
     */
    public String getRecommendationExplanation(Long userId, Long productId) {
        try {
            User user = userRepository.findById(userId).orElse(null);
            Product product = productRepository.findById(productId).orElse(null);
            
            if (user == null || product == null) {
                return "User or product not found";
            }
            
            Long mahoutUserId = dataModelBuilder.getMahoutUserId(userId);
            Long mahoutProductId = dataModelBuilder.getMahoutProductId(productId);
            
            if (mahoutUserId == null || mahoutProductId == null) {
                return "Item not in recommendation model";
            }
            
            // Get items user has interacted with that are similar to this product
            // This is a simplified explanation - full implementation would analyze similarity scores
            
            return String.format("Recommended because it's similar to items you've interacted with");
            
        } catch (Exception e) {
            logger.error("Error generating recommendation explanation", e);
            return "Unable to generate explanation";
        }
    }
    
    /**
     * Get recommender statistics for monitoring
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            if (cachedDataModel != null) {
                stats.put("numUsers", cachedDataModel.getNumUsers());
                stats.put("numItems", cachedDataModel.getNumItems());
            }
            stats.put("recommenderType", "ItemBased");
            stats.put("isInitialized", recommender != null);
        } catch (TasteException e) {
            stats.put("error", e.getMessage());
        }
        
        return stats;
    }
}

