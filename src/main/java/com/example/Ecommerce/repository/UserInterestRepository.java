package com.example.Ecommerce.repository;

import com.example.Ecommerce.model.User;
import com.example.Ecommerce.model.UserInterest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserInterestRepository extends JpaRepository<UserInterest, Long> {
    
    /**
     * Find all interests for a user
     */
    List<UserInterest> findByUserOrderByWeightDesc(User user);
    
    /**
     * Find interests by type for a user
     */
    List<UserInterest> findByUserAndInterestTypeOrderByWeightDesc(User user, String interestType);
    
    /**
     * Find interests by value (e.g., category name)
     */
    List<UserInterest> findByValue(String value);
    
    /**
     * Get top interests for a user by weight
     */
    @Query("SELECT ui FROM UserInterest ui WHERE ui.user = :user ORDER BY ui.weight DESC")
    List<UserInterest> findTopInterestsByUser(@Param("user") User user);
    
    /**
     * Get category interests for a user
     */
    @Query("SELECT ui.value, ui.weight FROM UserInterest ui WHERE ui.user = :user AND ui.interestType = 'CATEGORY' ORDER BY ui.weight DESC")
    List<Object[]> findCategoryInterestsByUser(@Param("user") User user);
}

