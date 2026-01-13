package com.example.Ecommerce.repository;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInteraction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserInteractionRepository extends JpaRepository<UserInteraction, Long> {
    List<UserInteraction> findByUser(User user);
    List<UserInteraction> findByProduct(Product product);
    List<UserInteraction> findByUserAndInteractionType(User user, String interactionType);
    List<UserInteraction> findByUserAndProduct(User user, Product product);
    
    @Query("SELECT ui FROM UserInteraction ui WHERE ui.user = :user AND ui.interactionType IN ('PURCHASE', 'RATING')")
    List<UserInteraction> findUserPreferences(User user);
    
    @Query("SELECT ui FROM UserInteraction ui WHERE ui.interactionType = 'PURCHASE'")
    List<UserInteraction> findAllPurchases();
    
    @Query("SELECT ui FROM UserInteraction ui WHERE ui.interactionType IN ('PURCHASE', 'RATING')")
    List<UserInteraction> findAllPreferences();
}

