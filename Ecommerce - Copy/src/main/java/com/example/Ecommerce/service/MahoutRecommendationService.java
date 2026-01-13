package com.example.Ecommerce.service;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInteraction;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.UserInteractionRepository;
import com.example.Ecommerce.repository.UserRepository;

import jakarta.activation.DataSource;

import org.apache.mahout.cf.taste.common.TasteException;
import org.apache.mahout.cf.taste.impl.model.file.FileDataModel;
import org.apache.mahout.cf.taste.impl.neighborhood.ThresholdUserNeighborhood;
import org.apache.mahout.cf.taste.impl.recommender.GenericUserBasedRecommender;
import org.apache.mahout.cf.taste.impl.similarity.PearsonCorrelationSimilarity;
import org.apache.mahout.cf.taste.model.DataModel;
import org.apache.mahout.cf.taste.neighborhood.UserNeighborhood;
import org.apache.mahout.cf.taste.recommender.RecommendedItem;
import org.apache.mahout.cf.taste.recommender.Recommender;
import org.apache.mahout.cf.taste.similarity.UserSimilarity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MahoutRecommendationService {
    
    @Autowired
    private UserInteractionRepository interactionRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired(required = false)
    private DataSource dataSource;
    
    private Recommender recommender;
    private DataModel dataModel;
    private Map<Long, Long> userIdMapping = new HashMap<>();
    private Map<Long, Long> productIdMapping = new HashMap<>();
    private Map<Long, Long> reverseUserIdMapping = new HashMap<>();
    private Map<Long, Long> reverseProductIdMapping = new HashMap<>();
    
    /**
     * Initialize Mahout recommender with purchase history data
     */
    public synchronized void initializeRecommender() {
        try {
            // Create data model from database
            dataModel = createDataModelFromDatabase();
            
            // Create user similarity metric
            UserSimilarity similarity = new PearsonCorrelationSimilarity(dataModel);
            
            // Create user neighborhood (users with similarity > 0.1)
            UserNeighborhood neighborhood = new ThresholdUserNeighborhood(0.1, similarity, dataModel);
            
            // Create recommender
            recommender = new GenericUserBasedRecommender(dataModel, neighborhood, similarity);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize Mahout recommender", e);
        }
    }
    
    /**
     * Create Mahout DataModel from database purchase history
     */
    private DataModel createDataModelFromDatabase() throws IOException, TasteException {
        // Get all purchase and rating interactions
        List<UserInteraction> interactions = interactionRepository.findAllPreferences();
        
        if (interactions.isEmpty()) {
            // Return empty data model if no data
            return createEmptyDataModel();
        }
        
        // Create mappings for user and product IDs (Mahout uses long IDs)
        userIdMapping.clear();
        productIdMapping.clear();
        reverseUserIdMapping.clear();
        reverseProductIdMapping.clear();
        
        Set<Long> userIds = interactions.stream()
            .map(ui -> ui.getUser().getId())
            .collect(Collectors.toSet());
        
        Set<Long> productIds = interactions.stream()
            .map(ui -> ui.getProduct().getId())
            .collect(Collectors.toSet());
        
        long mahoutUserId = 1L;
        for (Long userId : userIds) {
            userIdMapping.put(userId, mahoutUserId);
            reverseUserIdMapping.put(mahoutUserId, userId);
            mahoutUserId++;
        }
        
        long mahoutProductId = 1L;
        for (Long productId : productIds) {
            productIdMapping.put(productId, mahoutProductId);
            reverseProductIdMapping.put(mahoutProductId, productId);
            mahoutProductId++;
        }
        
        // Create temporary CSV file for Mahout
        File tempFile = File.createTempFile("mahout_data", ".csv");
        tempFile.deleteOnExit();
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(tempFile))) {
            for (UserInteraction interaction : interactions) {
                Long mahoutUserIdValue = userIdMapping.get(interaction.getUser().getId());
                Long mahoutProductIdValue = productIdMapping.get(interaction.getProduct().getId());
                
                // Use rating if available, otherwise use 5.0 for purchases (indicating strong preference)
                double preference = interaction.getRating() != null 
                    ? interaction.getRating() 
                    : (interaction.getInteractionType().equals("PURCHASE") ? 5.0 : 3.0);
                
                writer.println(mahoutUserIdValue + "," + mahoutProductIdValue + "," + preference);
            }
        }
        
        // Create DataModel from file
        return new FileDataModel(tempFile);
    }
    
    /**
     * Create empty data model when no data is available
     */
    private DataModel createEmptyDataModel() throws IOException, TasteException {
        File tempFile = File.createTempFile("mahout_empty", ".csv");
        tempFile.deleteOnExit();
        try (PrintWriter writer = new PrintWriter(new FileWriter(tempFile))) {
            writer.println("1,1,1.0");
        }
        FileDataModel model = new FileDataModel(tempFile);
        return model;
    }
    
    /**
     * Get recommendations for a user using Mahout
     */
    public List<Product> getRecommendations(Long userId, int numRecommendations) {
        try {
            // Initialize recommender if not already initialized
            if (recommender == null || dataModel == null) {
                initializeRecommender();
            }
            
            // Check if user exists in the system
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                return getPopularProducts(numRecommendations);
            }
            
            // Get Mahout user ID
            Long mahoutUserId = userIdMapping.get(userId);
            if (mahoutUserId == null) {
                // User has no purchase history, return popular products
                return getPopularProducts(numRecommendations);
            }
            
            // Get recommendations from Mahout
            List<RecommendedItem> recommendations = recommender.recommend(mahoutUserId, numRecommendations);
            
            // Convert Mahout product IDs back to our product IDs
            List<Product> products = new ArrayList<>();
            for (RecommendedItem item : recommendations) {
                Long productId = reverseProductIdMapping.get(item.getItemID());
                if (productId != null) {
                    Product product = productRepository.findById(productId).orElse(null);
                    if (product != null) {
                        products.add(product);
                    }
                }
            }
            
            // If not enough recommendations, add popular products
            if (products.size() < numRecommendations) {
                List<Product> popularProducts = getPopularProducts(numRecommendations - products.size());
                // Filter out already recommended products
                Set<Long> recommendedIds = products.stream()
                    .map(Product::getId)
                    .collect(Collectors.toSet());
                popularProducts.stream()
                    .filter(p -> !recommendedIds.contains(p.getId()))
                    .forEach(products::add);
            }
            
            return products;
        } catch (Exception e) {
            // Fallback to popular products on error
            return getPopularProducts(numRecommendations);
        }
    }
    
    /**
     * Get popular products as fallback
     */
    private List<Product> getPopularProducts(int numRecommendations) {
        // Get products that have been purchased most frequently
        List<UserInteraction> purchases = interactionRepository.findAllPurchases();
        Map<Long, Long> productPurchaseCount = purchases.stream()
            .collect(Collectors.groupingBy(
                ui -> ui.getProduct().getId(),
                Collectors.counting()
            ));
        
        List<Product> allProducts = productRepository.findAll();
        
        // Sort by purchase count
        allProducts.sort((p1, p2) -> {
            Long count1 = productPurchaseCount.getOrDefault(p1.getId(), 0L);
            Long count2 = productPurchaseCount.getOrDefault(p2.getId(), 0L);
            return Long.compare(count2, count1);
        });
        
        return allProducts.stream()
            .limit(numRecommendations)
            .collect(Collectors.toList());
    }
    
    /**
     * Refresh recommender with latest data
     */
    public void refreshRecommender() {
        recommender = null;
        dataModel = null;
        initializeRecommender();
    }
}

