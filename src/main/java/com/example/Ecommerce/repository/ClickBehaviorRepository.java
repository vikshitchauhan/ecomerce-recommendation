package com.example.Ecommerce.repository;

import com.example.Ecommerce.model.ClickBehavior;
import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public interface ClickBehaviorRepository extends JpaRepository<ClickBehavior, Long> {
    
    /**
     * Find click behaviors for a user
     */
    List<ClickBehavior> findByUserOrderByTimestampDesc(User user);
    
    /**
     * Find click behaviors for a user within a time range
     */
    List<ClickBehavior> findByUserAndTimestampAfterOrderByTimestampDesc(User user, LocalDateTime since);
    
    /**
     * Find click behaviors for a product
     */
    List<ClickBehavior> findByProductOrderByTimestampDesc(Product product);
    
    /**
     * Find click behaviors by source type
     */
    List<ClickBehavior> findByUserAndSourceTypeOrderByTimestampDesc(User user, String sourceType);
    
    /**
     * Count clicks for a product from a specific source
     */
    @Query("SELECT COUNT(cb) FROM ClickBehavior cb WHERE cb.product = :product AND cb.sourceType = :sourceType")
    Long countClicksByProductAndSource(@Param("product") Product product, @Param("sourceType") String sourceType);
    
    /**
     * Get top clicked products for a user
     */
    @Query("SELECT cb.product, COUNT(cb) as clickCount FROM ClickBehavior cb WHERE cb.user = :user GROUP BY cb.product ORDER BY clickCount DESC")
    List<Object[]> findTopClickedProductsByUser(@Param("user") User user);
    
    /**
     * Get click-through rate for products from search results
     */
    @Query("SELECT cb.product, COUNT(cb) as clicks, AVG(cb.position) as avgPosition FROM ClickBehavior cb WHERE cb.sourceType = 'SEARCH' AND cb.timestamp >= :since GROUP BY cb.product")
    List<Object[]> getSearchClickThroughRates(@Param("since") LocalDateTime since);
    
    /**
     * Find products clicked after a search query
     */
    @Query("SELECT DISTINCT cb.product FROM ClickBehavior cb WHERE cb.user = :user AND cb.sourceType = 'SEARCH' AND cb.sourceContext LIKE %:query% ORDER BY cb.timestamp DESC")
    List<Product> findProductsClickedAfterSearch(@Param("user") User user, @Param("query") String query);
}

