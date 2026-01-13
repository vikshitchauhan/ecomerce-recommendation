# Item-Based Collaborative Filtering - Usage Examples

## Quick Start

### Basic Usage

```java
@Autowired
private ItemBasedCollaborativeFilteringService itemBasedService;

// Get recommendations for user
Long userId = 101L;
List<Product> recommendations = itemBasedService.getRecommendations(userId, 10);

// Get similar items
Long productId = 501L;
List<Product> similarItems = itemBasedService.getSimilarItems(productId, 5);
```

---

## Complete Code Examples

### Example 1: Basic Recommendation

```java
package com.example.Ecommerce.controller;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.service.mahout.ItemBasedCollaborativeFilteringService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    
    @Autowired
    private ItemBasedCollaborativeFilteringService itemBasedService;
    
    @GetMapping("/item-based/{userId}")
    public ResponseEntity<List<Product>> getRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        
        List<Product> recommendations = itemBasedService.getRecommendations(userId, limit);
        return ResponseEntity.ok(recommendations);
    }
}
```

### Example 2: Handling Sparse Data

```java
@Autowired
private ItemBasedCollaborativeFilteringService itemBasedService;

@Autowired
private SparseDataHandler sparseDataHandler;

@Autowired
private MahoutDataModelBuilder dataModelBuilder;

public List<Product> getRecommendationsWithSparseHandling(Long userId, int limit) {
    try {
        // Build data model
        DataModel dataModel = dataModelBuilder.buildDataModel();
        
        // Check data quality
        double sparsity = sparseDataHandler.calculateSparsity(dataModel);
        logger.info("Data sparsity: {:.2f}%", sparsity * 100);
        
        if (sparseDataHandler.isTooSparse(dataModel)) {
            // Use fallback strategy
            return getPopularProducts(limit);
        }
        
        // Get recommendations
        return itemBasedService.getRecommendations(userId, limit);
        
    } catch (Exception e) {
        logger.error("Error getting recommendations", e);
        return getPopularProducts(limit); // Fallback
    }
}
```

### Example 3: Monitoring and Statistics

```java
@GetMapping("/item-based/stats")
public ResponseEntity<Map<String, Object>> getStatistics() {
    Map<String, Object> stats = itemBasedService.getStatistics();
    return ResponseEntity.ok(stats);
}

// Response example:
// {
//   "numUsers": 1000,
//   "numItems": 500,
//   "recommenderType": "ItemBased",
//   "isInitialized": true
// }
```

### Example 4: Similar Items (Item-Item Similarity)

```java
@GetMapping("/products/{productId}/similar")
public ResponseEntity<List<Product>> getSimilarProducts(
        @PathVariable Long productId,
        @RequestParam(defaultValue = "5") int limit) {
    
    List<Product> similar = itemBasedService.getSimilarItems(productId, limit);
    return ResponseEntity.ok(similar);
}
```

### Example 5: Refresh Model

```java
@PostMapping("/item-based/refresh")
public ResponseEntity<Map<String, String>> refreshModel() {
    try {
        itemBasedService.refreshRecommender();
        return ResponseEntity.ok(Map.of("status", "success", 
            "message", "Recommendation model refreshed"));
    } catch (Exception e) {
        return ResponseEntity.status(500)
            .body(Map.of("status", "error", "message", e.getMessage()));
    }
}
```

---

## Data Format Example

### Input: User-Item-Preference Data

```
User 101 interactions:
  - Product 501: PURCHASE → preference: 10.0
  - Product 502: VIEW → preference: 1.0
  - Product 503: CART_ADD → preference: 5.0

User 102 interactions:
  - Product 501: VIEW → preference: 1.0
  - Product 502: PURCHASE → preference: 10.0
  - Product 504: RATING 4/5 → preference: 6.4
```

### Mahout CSV Format

```csv
1,1,10.0000    # User 101 → Product 501
1,2,1.0000     # User 101 → Product 502
1,3,5.0000     # User 101 → Product 503
2,1,1.0000     # User 102 → Product 501
2,2,10.0000    # User 102 → Product 502
2,4,6.4000     # User 102 → Product 504
```

### Recommendation Process

```
For User 101 requesting recommendations:

1. User 101 interacted with: [501, 502, 503]

2. Find items similar to each:
   Similar to 501: [502 (0.8), 504 (0.6), 505 (0.4)]
   Similar to 502: [501 (0.8), 504 (0.7), 506 (0.5)]
   Similar to 503: [505 (0.9), 501 (0.3)]

3. Aggregate scores:
   Product 504: (0.6 × 10.0) + (0.7 × 1.0) = 6.7
   Product 505: (0.4 × 10.0) + (0.9 × 5.0) = 8.5
   Product 506: (0.5 × 1.0) = 0.5

4. Return top N: [505, 504, 506]
```

---

## Best Practices Summary

### ✅ DO

1. **Lazy Initialization**
   ```java
   // Recommender initialized on first use, cached after
   ItemBasedRecommender recommender = itemBasedService.getRecommender();
   ```

2. **Handle Sparse Data**
   ```java
   if (sparseDataHandler.isTooSparse(dataModel)) {
       return getPopularProducts(); // Fallback
   }
   ```

3. **Error Handling**
   ```java
   try {
       return itemBasedService.getRecommendations(userId, limit);
   } catch (Exception e) {
       logger.error("Error", e);
       return Collections.emptyList(); // Graceful degradation
   }
   ```

4. **Regular Refresh**
   ```java
   @Scheduled(cron = "0 0 2 * * ?") // Daily at 2 AM
   public void refreshModel() {
       itemBasedService.refreshRecommender();
   }
   ```

5. **Monitor Performance**
   ```java
   Map<String, Object> stats = itemBasedService.getStatistics();
   // Log and monitor metrics
   ```

### ❌ DON'T

1. **Don't Initialize on Every Request**
   ```java
   // BAD
   ItemBasedRecommender recommender = new GenericItemBasedRecommender(...);
   
   // GOOD
   ItemBasedRecommender recommender = getRecommender(); // Cached
   ```

2. **Don't Ignore Sparse Data**
   ```java
   // BAD - Will give poor recommendations
   List<Product> recs = itemBasedService.getRecommendations(userId, 10);
   
   // GOOD - Check first
   if (!sparseDataHandler.isTooSparse(dataModel)) {
       recs = itemBasedService.getRecommendations(userId, 10);
   }
   ```

3. **Don't Use Wrong Similarity Metric**
   ```java
   // BAD - Pearson for sparse data
   ItemSimilarity similarity = new PearsonCorrelationSimilarity(sparseDataModel);
   
   // GOOD - LogLikelihood for sparse data
   ItemSimilarity similarity = new LogLikelihoodSimilarity(sparseDataModel);
   ```

---

## API Endpoints

```
GET  /api/recommendations/item-based/{userId}?limit=10
     → Get item-based recommendations for user

GET  /api/recommendations/item-based/similar/{productId}?limit=5
     → Get similar items to a product

GET  /api/recommendations/item-based/stats
     → Get recommender statistics

POST /api/recommendations/item-based/refresh
     → Manually refresh recommendation model
```

---

## Summary

The item-based collaborative filtering service provides:

✅ **Clean Java code** - Modular, testable, production-ready  
✅ **Handles sparse data** - Adaptive metrics and fallback strategies  
✅ **Spring Boot ready** - Autowired services, REST endpoints  
✅ **Best practices** - Error handling, logging, monitoring  

Ready for production use! 🚀









