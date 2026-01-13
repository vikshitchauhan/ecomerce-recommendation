package com.example.Ecommerce.service;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInteraction;
import com.example.Ecommerce.repository.ProductRepository;
import com.example.Ecommerce.repository.UserInteractionRepository;
import com.example.Ecommerce.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserInteractionService {
    
    @Autowired
    private UserInteractionRepository interactionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    @Transactional
    public UserInteraction recordInteraction(Long userId, Long productId, String interactionType, Double rating) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        UserInteraction interaction = new UserInteraction();
        interaction.setUser(user);
        interaction.setProduct(product);
        interaction.setInteractionType(interactionType);
        interaction.setRating(rating);
        
        return interactionRepository.save(interaction);
    }
    
    public List<UserInteraction> getUserInteractions(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        return interactionRepository.findByUser(user);
    }
    
    public List<UserInteraction> getUserPreferences(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        return interactionRepository.findUserPreferences(user);
    }
    
    public void recordView(Long userId, Long productId) {
        recordInteraction(userId, productId, "VIEW", null);
    }
    
    public void recordPurchase(Long userId, Long productId) {
        recordInteraction(userId, productId, "PURCHASE", null);
    }
    
    public void recordRating(Long userId, Long productId, Double rating) {
        if (rating < 1.0 || rating > 5.0) {
            throw new RuntimeException("Rating must be between 1.0 and 5.0");
        }
        recordInteraction(userId, productId, "RATING", rating);
    }
}

