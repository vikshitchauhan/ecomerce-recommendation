# Mahout DataModel for E-commerce Implicit Feedback

## Overview

This document describes the design and implementation of a Mahout DataModel for e-commerce recommendations using **implicit feedback** (clicks, searches, cart additions, purchases) instead of explicit ratings.

---

## Implicit Feedback vs Explicit Feedback

### Explicit Feedback
- Users explicitly rate products (1-5 stars)
- Clear preference signal
- **Problem**: Low coverage (most users don't rate)

### Implicit Feedback
- Derived from user actions (clicks, views, purchases)
- Much higher coverage
- **Challenge**: Need to convert actions to preference scores

---

## Action Weights

Different user actions signal different levels of preference:

| Action | Weight | Rationale |
|--------|--------|-----------|
| **PURCHASE** | 10.0 | Strongest signal - user committed to buy |
| **RATING** | 8.0 | Explicit feedback (adjusted by rating value) |
| **CART_ADD** | 5.0 | Strong intent to purchase |
| **SEARCH_CLICK** | 2.0 | Product clicked from search results |
| **VIEW** | 1.0 | Weakest signal - just browsing |

### Weight Assignment Code

```java
public static final Map<String, Double> ACTION_WEIGHTS = new HashMap<>();
ACTION_WEIGHTS.put("PURCHASE", 10.0);
ACTION_WEIGHTS.put("CART_ADD", 5.0);
ACTION_WEIGHTS.put("RATING", 8.0);  // Combined with rating value
ACTION_WEIGHTS.put("VIEW", 1.0);
ACTION_WEIGHTS.put("SEARCH_CLICK", 2.0);
```

---

## Preference Score Calculation

### Single Interaction Conversion

```java
preference = base_weight × temporal_decay_factor

// For ratings:
preference = base_weight × (rating / 5.0) × temporal_decay_factor
```

**Example:**
- User purchases Product A today → preference = 10.0 × 1.0 = **10.0**
- User views Product B 60 days ago → preference = 1.0 × 0.7 = **0.7** (with decay)
- User rates Product C 4/5 stars today → preference = 8.0 × 0.8 × 1.0 = **6.4**

### Temporal Decay

Recent actions matter more than old actions:

```
decay_factor = {
    1.0                    if days_since <= 30
    exp(-0.01 × (days - 30))  if days_since > 30
}
```

**Rationale:**
- Actions from last 30 days get full weight
- Older actions decay exponentially
- Prevents stale data from influencing recommendations

### Aggregation for Multiple Interactions

When a user has multiple interactions with the same product:

```java
// Method 1: Frequency-weighted average with log scaling
average_score = sum(all_interaction_scores) / count
frequency_multiplier = log(1 + interaction_count)
aggregated_score = average_score × min(frequency_multiplier, 2.0)

// Method 2: Diversity bonus (multiple interaction types)
unique_types = count(unique interaction_types)
diversity_bonus = 1.0 + (unique_types - 1) × 0.1
if (has_purchase) diversity_bonus += 0.5
aggregated_score = average_score × diversity_bonus
```

**Example:**
- User views Product X 3 times (today, 10 days ago, 25 days ago)
  - Scores: 1.0, 0.98, 1.0
  - Average: 0.993
  - Frequency multiplier: log(1 + 3) = 1.386
  - Aggregated: 0.993 × 1.386 = **1.376**

- User views Product Y once, then adds to cart, then purchases
  - Scores: 1.0 (view), 5.0 (cart), 10.0 (purchase)
  - Average: 5.33
  - Diversity bonus: 1.0 + (3-1)×0.1 + 0.5 = **1.7**
  - Aggregated: 5.33 × 1.7 = **9.061**

---

## Data Format

### Mahout CSV Format

Mahout expects CSV files with format: `userId,itemId,preference`

**File Structure:**
```csv
# Mahout DataModel - Implicit Feedback
# Format: userId,itemId,preference
# Generated: 2024-01-15T10:30:00

1,1,8.5000
1,2,2.3400
1,3,10.0000
2,1,1.5000
2,4,5.2000
...
```

**Column Descriptions:**
- `userId`: Mahout internal user ID (1-indexed, sequential)
- `itemId`: Mahout internal product ID (1-indexed, sequential)
- `preference`: Implicit preference score (0.1 to 10.0)

### Example Data

**Raw Interactions:**
```
User 101 → Product 501: PURCHASE (2024-01-10) → Preference: 10.0
User 101 → Product 502: VIEW (2024-01-05) → Preference: 0.95
User 101 → Product 502: CART_ADD (2024-01-07) → Preference: 5.0
User 102 → Product 501: VIEW (2024-01-12) → Preference: 1.0
User 102 → Product 503: RATING 4/5 (2024-01-08) → Preference: 6.4
```

**Converted to Mahout Format:**
```csv
1,1,10.0000    # User 101 → Product 501 (single purchase)
1,2,3.4750     # User 101 → Product 502 (aggregated: view + cart)
2,1,1.0000     # User 102 → Product 501 (single view)
2,3,6.4000     # User 102 → Product 503 (single rating)
```

**ID Mappings:**
```
DB User IDs → Mahout User IDs:
  101 → 1
  102 → 2

DB Product IDs → Mahout Item IDs:
  501 → 1
  502 → 2
  503 → 3
```

---

## Data Storage

### Database Schema

**user_interactions table:**
```sql
CREATE TABLE user_interactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    interaction_type VARCHAR(50) NOT NULL,  -- VIEW, PURCHASE, CART_ADD, RATING, SEARCH_CLICK
    rating DOUBLE,                          -- 1.0-5.0 for RATING type
    timestamp DATETIME NOT NULL,
    INDEX idx_user_product (user_id, product_id),
    INDEX idx_timestamp (timestamp),
    INDEX idx_type (interaction_type)
);
```

**search_history table:**
```sql
CREATE TABLE search_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    query VARCHAR(500) NOT NULL,
    clicked_product_id BIGINT,
    timestamp DATETIME NOT NULL,
    INDEX idx_user_timestamp (user_id, timestamp)
);
```

### Data Flow

```
User Actions (Frontend)
    ↓
UserInteractionService.recordInteraction()
    ↓
Database (user_interactions table)
    ↓
MahoutDataModelBuilder.buildDataModel()
    ↓
Aggregate by (user, product) pair
    ↓
ImplicitPreferenceConverter.convert()
    ↓
Mahout CSV File (temp)
    ↓
FileDataModel (Mahout)
```

---

## Data Refresh Strategy

### Refresh Frequency

1. **Real-time Updates (Incremental)**
   - New interactions stored immediately in database
   - DataModel rebuilt periodically (e.g., every hour)

2. **Daily Full Refresh**
   - Rebuild entire DataModel from scratch
   - Recalculate all preference scores
   - Update ID mappings

3. **On-Demand Refresh**
   - Manual trigger via API
   - Useful for testing and updates

### Implementation

```java
@Service
public class MahoutDataModelRefreshService {
    
    private volatile DataModel currentDataModel;
    private LocalDateTime lastRefreshTime;
    
    @Scheduled(fixedRate = 3600000) // Every hour
    public void refreshDataModel() {
        logger.info("Scheduled DataModel refresh started");
        try {
            DataModel newModel = dataModelBuilder.buildDataModel();
            synchronized (this) {
                currentDataModel = newModel;
                lastRefreshTime = LocalDateTime.now();
            }
            logger.info("DataModel refresh completed successfully");
        } catch (Exception e) {
            logger.error("DataModel refresh failed", e);
        }
    }
    
    public void forceRefresh() {
        refreshDataModel();
    }
    
    public DataModel getCurrentDataModel() {
        if (currentDataModel == null || shouldRefresh()) {
            refreshDataModel();
        }
        return currentDataModel;
    }
    
    private boolean shouldRefresh() {
        return lastRefreshTime == null || 
               lastRefreshTime.isBefore(LocalDateTime.now().minusHours(24));
    }
}
```

### Incremental Updates (Future Enhancement)

For large-scale systems, consider incremental updates:

```java
// Only rebuild for new interactions since last refresh
LocalDateTime lastRefreshTime = getLastRefreshTime();
DataModel incrementalModel = dataModelBuilder.buildDataModel(lastRefreshTime);

// Merge with existing model or rebuild affected users only
```

---

## Java Code Examples

### Example 1: Converting Single Interaction

```java
@Autowired
private ImplicitPreferenceConverter preferenceConverter;

UserInteraction interaction = new UserInteraction();
interaction.setInteractionType("PURCHASE");
interaction.setTimestamp(LocalDateTime.now());
interaction.setUser(user);
interaction.setProduct(product);

double preference = preferenceConverter.convertInteractionToPreference(interaction);
// Result: 10.0 (full weight, recent action)
```

### Example 2: Aggregating Multiple Interactions

```java
// User has: 3 views, 1 cart add, 1 purchase for same product
List<UserInteraction> interactions = Arrays.asList(
    createInteraction("VIEW", today),
    createInteraction("VIEW", yesterday),
    createInteraction("CART_ADD", twoDaysAgo),
    createInteraction("PURCHASE", threeDaysAgo),
    createInteraction("VIEW", weekAgo)
);

double aggregatedPreference = preferenceConverter.aggregateInteractions(interactions);
// Result: ~9.5 (high score due to purchase + multiple interactions)
```

### Example 3: Building DataModel

```java
@Autowired
private MahoutDataModelBuilder dataModelBuilder;

// Build full model
DataModel dataModel = dataModelBuilder.buildDataModel();

// Build model with time window (last 90 days only)
LocalDateTime since = LocalDateTime.now().minusDays(90);
DataModel recentModel = dataModelBuilder.buildDataModel(since);

// Get statistics
Map<String, Object> stats = dataModelBuilder.getDataModelStats(dataModel);
// stats = {numUsers: 1000, numItems: 500, dbUsersMapped: 1000, ...}
```

### Example 4: Using with Mahout Recommender

```java
// Build model
DataModel dataModel = dataModelBuilder.buildDataModel();

// Create similarity metric (works with implicit feedback)
UserSimilarity similarity = new LogLikelihoodSimilarity(dataModel);

// Create neighborhood
UserNeighborhood neighborhood = new NearestNUserNeighborhood(10, similarity, dataModel);

// Create recommender
Recommender recommender = new GenericUserBasedRecommender(dataModel, neighborhood, similarity);

// Get recommendations
Long dbUserId = 101L;
Long mahoutUserId = dataModelBuilder.getMahoutUserId(dbUserId);
List<RecommendedItem> recommendations = recommender.recommend(mahoutUserId, 10);

// Convert back to database product IDs
for (RecommendedItem item : recommendations) {
    Long dbProductId = dataModelBuilder.getDbProductId(item.getItemID());
    Product product = productRepository.findById(dbProductId);
    // Use product for recommendations
}
```

---

## Best Practices

### 1. Weight Tuning
- Start with default weights
- A/B test different weight combinations
- Monitor conversion rates (views → cart → purchase)

### 2. Temporal Decay
- Adjust decay rate based on product lifecycle
- Fashion items: faster decay (30 days)
- Electronics: slower decay (90 days)

### 3. Data Quality
- Filter out bot/spam interactions
- Normalize scores to prevent outliers
- Handle edge cases (too many views, etc.)

### 4. Performance
- Cache DataModel (rebuild periodically, not on every request)
- Use incremental updates for large datasets
- Consider Mahout's in-memory DataModel for faster access

### 5. Evaluation
- Track recommendation quality metrics
- Monitor user engagement with recommendations
- Compare implicit vs explicit feedback accuracy

---

## Comparison: Before vs After

### Before (Simple Approach)
```java
// Simple: Purchase = 5.0, Rating = rating value, else = 3.0
double preference = interaction.getRating() != null 
    ? interaction.getRating() 
    : (interaction.getInteractionType().equals("PURCHASE") ? 5.0 : 3.0);
```

**Problems:**
- No temporal decay
- No aggregation for multiple interactions
- Ignores cart adds, views, search clicks
- No frequency weighting

### After (Implicit Feedback System)
```java
// Sophisticated: Weighted actions, temporal decay, aggregation
double preference = preferenceConverter.aggregateInteractions(interactions);
// Uses: action weights, temporal decay, frequency patterns, diversity bonus
```

**Benefits:**
- Captures all interaction types
- Recent actions weighted higher
- Multiple interactions properly aggregated
- Frequency and diversity bonuses
- Production-ready and tunable

---

## Summary

The Mahout DataModel for implicit feedback:

1. ✅ **Converts actions to preferences** using weighted scoring
2. ✅ **Aggregates multiple interactions** with frequency patterns
3. ✅ **Applies temporal decay** for recency
4. ✅ **Stores in Mahout format** (CSV: userId,itemId,preference)
5. ✅ **Refreshes periodically** with full or incremental updates
6. ✅ **Production-ready** with proper error handling and logging

This design provides a robust foundation for e-commerce recommendations using implicit user feedback.









