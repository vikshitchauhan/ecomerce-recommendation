package com.example.Ecommerce.service;

import com.example.Ecommerce.model.Order;
import com.example.Ecommerce.model.OrderItem;
import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInteraction;
import com.example.Ecommerce.repository.OrderRepository;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.UserInteractionRepository;
import com.example.Ecommerce.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {
    
    @Autowired
    private UserInteractionRepository interactionRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired(required = false)
    private MahoutRecommendationService mahoutService;
    
    /**
     * Get recommendations for a user based on recently ordered items
     * Uses Apache Mahout collaborative filtering with recent order data
     */
    public List<Product> getRecommendations(Long userId, int numRecommendations) {
        try {
            // First, try to get recommendations based on recently ordered items
            List<Product> recentOrderRecommendations = getRecommendationsFromRecentOrders(userId, numRecommendations);
            if (!recentOrderRecommendations.isEmpty()) {
                return recentOrderRecommendations;
            }
            
            // Try to use Mahout-based recommendations
            if (mahoutService != null) {
                try {
                    return mahoutService.getRecommendations(userId, numRecommendations);
                } catch (Exception e) {
                    // If Mahout fails, fall back to content-based
                    System.err.println("Mahout recommendation failed, using fallback: " + e.getMessage());
                }
            }
            
            // Fallback to content-based recommendations
            return getContentBasedRecommendations(userId, numRecommendations);
        } catch (Exception e) {
            // Final fallback to popular products
            return getPopularProducts(numRecommendations);
        }
    }
    
    /**
     * Get recommendations based on recently ordered items
     * Finds products similar to what user recently ordered
     */
    private List<Product> getRecommendationsFromRecentOrders(Long userId, int numRecommendations) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return Collections.emptyList();
        }
        
        // Get recent orders (last 10 orders)
        List<Order> recentOrders = orderRepository.findByUserOrderByOrderDateDesc(user);
        if (recentOrders.isEmpty()) {
            return Collections.emptyList();
        }
        
        // Get all products from recent orders
        Set<Long> recentProductIds = new HashSet<>();
        Map<String, Integer> categoryFrequency = new HashMap<>();
        
        for (Order order : recentOrders.stream().limit(10).collect(Collectors.toList())) {
            for (OrderItem item : order.getOrderItems()) {
                Product product = item.getProduct();
                recentProductIds.add(product.getId());
                
                // Count category frequency
                categoryFrequency.put(
                    product.getCategory(),
                    categoryFrequency.getOrDefault(product.getCategory(), 0) + item.getQuantity()
                );
            }
        }
        
        if (recentProductIds.isEmpty()) {
            return Collections.emptyList();
        }
        
        // Get most frequently ordered categories
        List<String> topCategories = categoryFrequency.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
            .limit(3)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
        
        // Find products in same categories that user hasn't ordered recently
        List<Product> recommendations = productRepository.findAll().stream()
            .filter(p -> topCategories.contains(p.getCategory()))
            .filter(p -> !recentProductIds.contains(p.getId()))
            .filter(p -> p.getStock() > 0) // Only in-stock items
            .limit(numRecommendations * 2) // Get more to shuffle
            .collect(Collectors.toList());
        
        // Shuffle for variety
        Collections.shuffle(recommendations);
        
        return recommendations.stream()
            .limit(numRecommendations)
            .collect(Collectors.toList());
    }
    
    /**
     * Get popular products as fallback
     */
    private List<Product> getPopularProducts(int numRecommendations) {
        return productRepository.findAll().stream()
            .limit(numRecommendations)
            .collect(Collectors.toList());
    }
    
    /**
     * Content-based recommendations as fallback
     */
    private List<Product> getContentBasedRecommendations(Long userId, int numRecommendations) {
        List<UserInteraction> userInteractions = interactionRepository.findUserPreferences(
            userRepository.findById(userId).orElse(null)
        );
        
        if (userInteractions.isEmpty()) {
            // Return popular products if user has no interactions
            return productRepository.findAll().stream()
                .limit(numRecommendations)
                .collect(Collectors.toList());
        }
        
        // Get categories of products user interacted with
        List<String> preferredCategories = userInteractions.stream()
            .map(ui -> ui.getProduct().getCategory())
            .distinct()
            .collect(Collectors.toList());
        
        // Get products from preferred categories that user hasn't interacted with
        List<Long> interactedProductIds = userInteractions.stream()
            .map(ui -> ui.getProduct().getId())
            .collect(Collectors.toList());
        
        return productRepository.findAll().stream()
            .filter(p -> preferredCategories.contains(p.getCategory()))
            .filter(p -> !interactedProductIds.contains(p.getId()))
            .limit(numRecommendations)
            .collect(Collectors.toList());
    }
    
    /**
     * Get similar products based on category
     */
    public List<Product> getSimilarProducts(Long productId, int numRecommendations) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        return productRepository.findByCategory(product.getCategory()).stream()
            .filter(p -> !p.getId().equals(productId))
            .limit(numRecommendations)
            .collect(Collectors.toList());
    }
}

