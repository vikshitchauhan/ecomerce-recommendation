package com.example.Ecommerce.repository;

import com.example.Ecommerce.model.SearchHistory;
import com.example.Ecommerce.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {
    
    /**
     * Find recent search queries for a user
     */
    List<SearchHistory> findByUserOrderByTimestampDesc(User user);
    
    /**
     * Find search queries for a user within a time range
     */
    List<SearchHistory> findByUserAndTimestampAfterOrderByTimestampDesc(User user, LocalDateTime since);
    
    /**
     * Find most searched keywords for a user (for recommendations)
     */
    @Query("SELECT sh.query, COUNT(sh) as count FROM SearchHistory sh WHERE sh.user = :user GROUP BY sh.query ORDER BY count DESC")
    List<Object[]> findTopQueriesByUser(@Param("user") User user);
    
    /**
     * Find recent searches with clicked products
     */
    @Query("SELECT sh FROM SearchHistory sh WHERE sh.user = :user AND sh.clickedProduct IS NOT NULL ORDER BY sh.timestamp DESC")
    List<SearchHistory> findRecentSearchesWithClicks(@Param("user") User user);
}

