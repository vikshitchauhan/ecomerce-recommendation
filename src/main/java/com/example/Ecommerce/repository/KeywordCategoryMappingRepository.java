package com.example.Ecommerce.repository;

import com.example.Ecommerce.model.KeywordCategoryMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KeywordCategoryMappingRepository extends JpaRepository<KeywordCategoryMapping, Long> {
    
    /**
     * Find mappings by keyword
     */
    List<KeywordCategoryMapping> findByKeywordOrderByConfidenceDesc(String keyword);
    
    /**
     * Find mappings by category
     */
    List<KeywordCategoryMapping> findByCategoryOrderByConfidenceDesc(String category);
    
    /**
     * Find specific keyword-category mapping
     */
    Optional<KeywordCategoryMapping> findByKeywordAndCategory(String keyword, String category);
    
    /**
     * Find top categories for a keyword (by confidence)
     */
    @Query("SELECT kcm.category, MAX(kcm.confidence) as maxConfidence FROM KeywordCategoryMapping kcm WHERE kcm.keyword = :keyword GROUP BY kcm.category ORDER BY maxConfidence DESC")
    List<Object[]> findTopCategoriesByKeyword(@Param("keyword") String keyword);
    
    /**
     * Find keywords for a category
     */
    @Query("SELECT kcm.keyword, kcm.confidence FROM KeywordCategoryMapping kcm WHERE kcm.category = :category ORDER BY kcm.confidence DESC, kcm.usageCount DESC")
    List<Object[]> findKeywordsByCategory(@Param("category") String category);
    
    /**
     * Find high-confidence mappings (confidence >= threshold)
     */
    @Query("SELECT kcm FROM KeywordCategoryMapping kcm WHERE kcm.confidence >= :threshold ORDER BY kcm.confidence DESC")
    List<KeywordCategoryMapping> findHighConfidenceMappings(@Param("threshold") Double threshold);
}

