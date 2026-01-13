# Weighted Recommendation Scoring - Java Implementation

## Overview

Production-grade weighted scoring system that combines Mahout Collaborative Filtering with business logic signals.

---

## Architecture

### Components

```
┌─────────────────────────────────────────────────────────┐
│         WeightedRecommendationScorer                    │
│  (Orchestrates scoring, combines signals)               │
└──────────────┬──────────────────────────────────────────┘
               │
       ┌───────┴────────┐
       │                │
┌──────▼──────┐  ┌──────▼──────────┐
│SignalExtractor│  │ScoringWeights  │
│(Extract each │  │(Weight config)  │
│ signal)      │  │                 │
└──────────────┘  └─────────────────┘
```

---

## Key Classes

### 1. RecommendationSignal

**Purpose:** Data structure holding all signals for a product-user pair

```java
@Data
@Builder
public class RecommendationSignal {
    private double mahoutCFScore;              // 0.0 to 1.0
    private double ageGroupScore;              // 0.0 to 1.0
    private double genderPreferenceScore;      // 0.0 to 1.0
    private double searchHistoryCategoryScore; // 0.0 to 1.0
    private double purchaseHistoryPriorityScore; // 0.0 to 1.0
    private double trendingScore;              // 0.0 to 1.0
}
```

### 2. RecommendationScoringWeights

**Purpose:** Configurable weights for each signal

```java
@Component
public class RecommendationScoringWeights {
    private double mahoutCFWeight = 0.40;          // 40%
    private double ageGroupWeight = 0.15;          // 15%
    private double genderPreferenceWeight = 0.10;  // 10%
    private double searchHistoryCategoryWeight = 0.20; // 20%
    private double purchaseHistoryPriorityWeight = 0.10; // 10%
    private double trendingWeight = 0.05;          // 5%
    
    // Total should equal 1.0
    public boolean isValid() { ... }
    public void normalize() { ... }
}
```

### 3. SignalExtractor

**Purpose:** Extracts individual signals from database

**Key Methods:**
- `extractMahoutCFScore()` - Normalize Mahout raw score
- `extractAgeGroupScore()` - Age group matching
- `extractGenderPreferenceScore()` - Gender preference (ethical use)
- `extractSearchHistoryCategoryScore()` - Search intent matching
- `extractPurchaseHistoryPriorityScore()` - Purchase pattern matching
- `extractTrendingScore()` - Trending/popularity fallback

### 4. WeightedRecommendationScorer

**Purpose:** Main service orchestrating weighted scoring

**Key Methods:**
- `calculateWeightedScore()` - Score single product
- `scoreProducts()` - Score multiple products
- `getWeightedRecommendations()` - Get top N recommendations
- `getScoringBreakdown()` - Detailed breakdown for debugging

---

## Usage Examples

### Example 1: Get Weighted Recommendations

```java
@Autowired
private WeightedRecommendationScorer weightedScorer;

// Get top 10 recommendations for user
Long userId = 101L;
List<Product> recommendations = weightedScorer.getWeightedRecommendations(userId, 10);

// recommendations is sorted by weighted score (highest first)
```

### Example 2: Score Single Product

```java
// Score a specific product for a user
Long userId = 101L;
Long productId = 501L;
Double mahoutRawScore = 0.85; // From Mahout CF engine

double weightedScore = weightedScorer.calculateWeightedScore(
    userId, 
    productId, 
    mahoutRawScore
);

// weightedScore is between 0.0 and 1.0
System.out.println("Score: " + weightedScore); // e.g., 0.743
```

### Example 3: Score Multiple Products

```java
// Score multiple products at once
Long userId = 101L;
List<Long> productIds = Arrays.asList(501L, 502L, 503L);

// Mahout scores (can be null/empty, will use 0.0)
Map<Long, Double> mahoutScores = Map.of(
    501L, 0.85,
    502L, 0.72,
    503L, 0.60
);

Map<Long, Double> scoredProducts = weightedScorer.scoreProducts(
    userId, 
    productIds, 
    mahoutScores
);

// scoredProducts is sorted by score (LinkedHashMap maintains order)
// Example: {501L: 0.743, 502L: 0.621, 503L: 0.489}
```

### Example 4: Get Scoring Breakdown

```java
// Get detailed breakdown for explanation/debugging
Long userId = 101L;
Long productId = 501L;
Double mahoutRawScore = 0.85;

Map<String, Object> breakdown = weightedScorer.getScoringBreakdown(
    userId, 
    productId, 
    mahoutRawScore
);

// breakdown contains:
// {
//   "productId": 501,
//   "finalScore": 0.743,
//   "signals": {
//     "mahoutCF": 0.85,
//     "ageGroup": 0.74,
//     "genderPreference": 0.0,
//     "searchCategory": 0.967,
//     "purchaseHistory": 0.764,
//     "trending": 0.458
//   },
//   "weights": {
//     "mahoutCF": 0.40,
//     "ageGroup": 0.15,
//     "genderPreference": 0.10,
//     "searchCategory": 0.20,
//     "purchaseHistory": 0.10,
//     "trending": 0.05
//   }
// }
```

---

## REST API Endpoints

### Get Weighted Recommendations

```http
GET /api/recommendations/weighted/{userId}?limit=10
```

**Response:**
```json
[
  {
    "id": 501,
    "name": "iPhone 15 Pro",
    "category": "Electronics",
    "price": 999.99,
    ...
  },
  ...
]
```

### Get Scoring Breakdown

```http
GET /api/recommendations/weighted/{userId}/breakdown/{productId}
```

**Response:**
```json
{
  "productId": 501,
  "finalScore": 0.743,
  "signals": {
    "mahoutCF": 0.85,
    "ageGroup": 0.74,
    "genderPreference": 0.0,
    "searchCategory": 0.967,
    "purchaseHistory": 0.764,
    "trending": 0.458
  },
  "weights": {
    "mahoutCF": 0.40,
    "ageGroup": 0.15,
    "genderPreference": 0.10,
    "searchCategory": 0.20,
    "purchaseHistory": 0.10,
    "trending": 0.05
  }
}
```

---

## Formula Implementation

### Core Scoring Formula

```java
private double applyWeightedFormula(RecommendationSignal signal) {
    // Ensure weights are normalized
    if (!weights.isValid()) {
        weights.normalize();
    }
    
    double weightedScore = 
        weights.getMahoutCFWeight() * signal.getMahoutCFScore() +
        weights.getAgeGroupWeight() * signal.getAgeGroupScore() +
        weights.getGenderPreferenceWeight() * signal.getGenderPreferenceScore() +
        weights.getSearchHistoryCategoryWeight() * signal.getSearchHistoryCategoryScore() +
        weights.getPurchaseHistoryPriorityWeight() * signal.getPurchaseHistoryPriorityScore() +
        weights.getTrendingWeight() * signal.getTrendingScore();
    
    // Normalize to 0.0 to 1.0 range
    return Math.max(0.0, Math.min(1.0, weightedScore));
}
```

### Signal Extraction Example (Age Group)

```java
public double extractAgeGroupScore(Long userId, Long productId) {
    User user = userRepository.findById(userId).orElse(null);
    if (user == null || user.getAge() == null) {
        return 0.0; // No age data = no score
    }
    
    int userAge = user.getAge();
    String ageGroup = getAgeGroup(userAge); // e.g., "25-34"
    
    // Find users in same age group
    List<User> sameAgeGroupUsers = userRepository.findAll().stream()
        .filter(u -> u.getAge() != null && getAgeGroup(u.getAge()).equals(ageGroup))
        .filter(u -> !u.getId().equals(userId))
        .collect(Collectors.toList());
    
    // Count purchases of this product by age group
    long purchaseCount = sameAgeGroupUsers.stream()
        .flatMap(u -> orderRepository.findByUserOrderByOrderDateDesc(u).stream())
        .flatMap(order -> order.getOrderItems().stream())
        .filter(item -> item.getProduct().getId().equals(productId))
        .count();
    
    // Log scaling normalization
    double normalizedScore = Math.min(1.0, 
        Math.log1p(purchaseCount) / Math.log1p(sameAgeGroupUsers.size())
    );
    
    return normalizedScore;
}
```

---

## Configuration & Tuning

### Adjusting Weights

**For More Personalized Recommendations:**
```java
weights.setMahoutCFWeight(0.50);        // Increase ML signal
weights.setPurchaseHistoryPriorityWeight(0.15); // Increase behavior
weights.setTrendingWeight(0.02);        // Decrease fallback
```

**For More Diverse Recommendations:**
```java
weights.setTrendingWeight(0.10);        // Increase diversity
weights.setSearchHistoryCategoryWeight(0.25); // Increase intent
weights.setMahoutCFWeight(0.30);        // Decrease ML dominance
```

**For E-commerce Focus:**
```java
weights.setSearchHistoryCategoryWeight(0.25); // Intent matters
weights.setPurchaseHistoryPriorityWeight(0.15); // Repeat purchases
weights.setMahoutCFWeight(0.40);        // Keep proven ML
```

### Custom Weight Configuration

```java
@Configuration
public class RecommendationConfig {
    
    @Bean
    public RecommendationScoringWeights customWeights() {
        RecommendationScoringWeights weights = new RecommendationScoringWeights();
        weights.setMahoutCFWeight(0.50);
        weights.setAgeGroupWeight(0.10);
        weights.setGenderPreferenceWeight(0.05);
        weights.setSearchHistoryCategoryWeight(0.25);
        weights.setPurchaseHistoryPriorityWeight(0.08);
        weights.setTrendingWeight(0.02);
        
        // Validate and normalize
        weights.normalize();
        return weights;
    }
}
```

---

## Performance Considerations

### Caching

Consider caching:
- Trending scores (update daily)
- Age group statistics (update daily)
- Category mappings (static)

```java
@Cacheable(value = "trendingScores", key = "#productId")
public double extractTrendingScore(Long productId) {
    // ... implementation
}
```

### Database Optimization

- Index on `Order.orderDate` for trending queries
- Index on `User.age`, `User.gender` for demographic queries
- Index on `SearchHistory.timestamp` for search history queries
- Consider materialized views for aggregated statistics

---

## Testing

### Unit Test Example

```java
@Test
public void testWeightedScoring() {
    // Setup
    Long userId = 101L;
    Long productId = 501L;
    Double mahoutScore = 0.85;
    
    // Execute
    double score = weightedScorer.calculateWeightedScore(
        userId, productId, mahoutScore
    );
    
    // Assert
    assertThat(score).isBetween(0.0, 1.0);
    assertThat(score).isGreaterThan(0.5); // Should be a good score
}
```

### Integration Test Example

```java
@Test
public void testGetWeightedRecommendations() {
    // Setup test data
    User user = createTestUser(28, "FEMALE");
    Product product1 = createTestProduct("Electronics");
    Product product2 = createTestProduct("Clothing");
    
    // Record interactions
    recordPurchase(user.getId(), product1.getId());
    recordSearch(user.getId(), "laptop");
    
    // Execute
    List<Product> recommendations = weightedScorer
        .getWeightedRecommendations(user.getId(), 10);
    
    // Assert
    assertThat(recommendations).isNotEmpty();
    // Electronics products should rank higher due to purchase history
    assertThat(recommendations.get(0).getCategory()).isEqualTo("Electronics");
}
```

---

## Summary

✅ **Production-ready** weighted scoring system  
✅ **Configurable** weights for tuning  
✅ **Ethical** gender preference handling  
✅ **Comprehensive** signal extraction  
✅ **REST API** endpoints included  
✅ **Detailed** scoring breakdown for transparency  

The system successfully combines Mahout ML signals with business logic for optimal e-commerce recommendations.









