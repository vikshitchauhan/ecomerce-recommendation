package com.example.Ecommerce.service;

import com.example.Ecommerce.model.ClickBehavior;
import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.repository.ClickBehaviorRepository;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service for tracking and managing click behavior
 */
@Service
public class ClickBehaviorService {
    
    @Autowired
    private ClickBehaviorRepository clickBehaviorRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    /**
     * Record a click behavior
     */
    @Transactional
    public ClickBehavior recordClick(Long userId, Long productId, String sourceType, 
                                    String sourceContext, Integer position) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            throw new RuntimeException("User not found");
        }
        
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            throw new RuntimeException("Product not found");
        }
        
        ClickBehavior clickBehavior = new ClickBehavior();
        clickBehavior.setUser(userOpt.get());
        clickBehavior.setProduct(productOpt.get());
        clickBehavior.setSourceType(sourceType);
        clickBehavior.setSourceContext(sourceContext);
        clickBehavior.setPosition(position);
        clickBehavior.setConvertedToPurchase(false);
        
        return clickBehaviorRepository.save(clickBehavior);
    }
    
    /**
     * Record a click from search results
     */
    @Transactional
    public ClickBehavior recordSearchClick(Long userId, Long productId, String searchQuery, Integer position) {
        return recordClick(userId, productId, "SEARCH", searchQuery, position);
    }
    
    /**
     * Record a click from recommendations
     */
    @Transactional
    public ClickBehavior recordRecommendationClick(Long userId, Long productId, String recommendationType, Integer position) {
        return recordClick(userId, productId, "RECOMMENDATION", recommendationType, position);
    }
    
    /**
     * Record a click from category browsing
     */
    @Transactional
    public ClickBehavior recordCategoryClick(Long userId, Long productId, String categoryName, Integer position) {
        return recordClick(userId, productId, "CATEGORY", categoryName, position);
    }
    
    /**
     * Mark a click as converted to purchase
     */
    @Transactional
    public void markAsPurchased(Long clickBehaviorId) {
        Optional<ClickBehavior> clickOpt = clickBehaviorRepository.findById(clickBehaviorId);
        if (clickOpt.isPresent()) {
            ClickBehavior click = clickOpt.get();
            click.setConvertedToPurchase(true);
            clickBehaviorRepository.save(click);
        }
    }
    
    /**
     * Get click behaviors for a user
     */
    public List<ClickBehavior> getUserClickBehaviors(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return List.of();
        }
        return clickBehaviorRepository.findByUserOrderByTimestampDesc(userOpt.get());
    }
    
    /**
     * Get recent click behaviors for a user
     */
    public List<ClickBehavior> getRecentClickBehaviors(Long userId, int days) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return List.of();
        }
        java.time.LocalDateTime since = java.time.LocalDateTime.now().minusDays(days);
        return clickBehaviorRepository.findByUserAndTimestampAfterOrderByTimestampDesc(userOpt.get(), since);
    }
}

