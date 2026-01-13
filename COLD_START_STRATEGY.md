# Cold-Start Recommendation Strategy

## Overview

A comprehensive cold-start recommendation system for new users in an e-commerce platform. This system provides intelligent recommendations when no user interaction history is available, using demographic data, interests, trending products, and best-selling items. It seamlessly transitions to Mahout collaborative filtering once sufficient user data accumulates.

## Problem Statement

**Cold-Start Problem**: New users have no purchase or interaction history, making collaborative filtering (like Mahout) ineffective. We need alternative strategies to provide relevant recommendations.

## Solution Architecture

```
┌─────────────────────────────────────┐
│   Cold-Start Recommendation Flow    │
└─────────────────────────────────────┘
                 │
                 ▼
    ┌────────────────────────┐
    │  Check User State      │
    │  (Cold-Start?)         │
    └───────────┬────────────┘
                │
        ┌───────┴───────┐
        │               │
        ▼               ▼
   ┌────────┐    ┌──────────┐
   │  YES   │    │   NO     │
   │        │    │          │
   └───┬────┘    └────┬─────┘
       │              │
       │              ▼
       │      ┌──────────────┐
       │      │ Use Mahout   │
       │      │ CF           │
       │      └──────────────┘
       │
       ▼
┌──────────────────────────────┐
│  Cold-Start Strategies       │
├──────────────────────────────┤
│ 1. Demographic (35%)         │
│    - Age group               │
│    - Gender                  │
│                              │
│ 2. Interests (30%)           │
│    - Categories              │
│    - Keywords                │
│                              │
│ 3. Trending (20%)            │
│    - Recent purchases        │
│    - Velocity                │
│                              │
│ 4. Best-Selling (15%)        │
│    - All-time sales          │
│    - Popular products        │
└──────────┬───────────────────┘
           │
           ▼
    ┌──────────────┐
    │  Combine &   │
    │  Rank        │
    └──────┬───────┘
           │
           ▼
    ┌──────────────┐
    │ Return Top N │
    └──────────────┘
```

## Components

### 1. UserInterest Model

Tracks user interests for cold-start recommendations:
- **Types**: CATEGORY, BRAND, KEYWORD
- **Weight**: Confidence/importance (0.0-1.0)
- **Source**: MANUAL, INFERRED, DEFAULT

### 2. TrendingProductService

Calculates trending products based on:
- Recent purchase velocity (last 7 days default)
- Recency-weighted scoring
- Growth rate analysis

### 3. BestSellingProductService

Identifies best-selling products based on:
- Total quantity sold (all-time)
- Purchase frequency
- Revenue generated

### 4. ColdStartRecommendationService

Main service that:
- Detects cold-start users
- Combines multiple strategies
- Seamlessly transitions to Mahout

## Strategy Details

### 1. Demographic-Based Recommendations (35% weight)

**Logic**: Find products popular with users having similar demographics

**Process**:
1. Extract user's age and gender
2. Determine age group (using AgeGroup enum)
3. Find users with matching demographics
4. Get products purchased by similar users
5. Rank by purchase frequency

**Example**:
```
User: 28 years old, MALE
Age Group: Adult (26-35)

Find users: Age 26-35, MALE
Get products: Top products purchased by this group
Result: Electronics, Sports, etc.
```

### 2. Interest-Based Recommendations (30% weight)

**Logic**: Use user's declared interests (categories, keywords)

**Process**:
1. Get user's interests from UserInterest table
2. For category interests: Find products in those categories
3. For keyword interests: Search product names/descriptions
4. Weight by interest weight

**Example**:
```
User Interests:
- CATEGORY: Electronics (weight: 1.0)
- KEYWORD: wireless (weight: 0.8)

Recommendations:
- All Electronics products
- Products with "wireless" in name/description
```

### 3. Trending Products (20% weight)

**Logic**: Products with high recent purchase velocity

**Process**:
1. Calculate purchases in last 7 days (configurable)
2. Apply recency weighting (exponential decay)
3. Rank by trend score

**Example**:
```
Product A: 100 purchases (last 7 days)
Product B: 50 purchases (last 7 days)
Product C: 10 purchases (last 7 days)

Trend Score: A > B > C
```

### 4. Best-Selling Products (15% weight)

**Logic**: All-time best sellers as fallback

**Process**:
1. Calculate total quantity sold (all-time)
2. Rank by sales volume
3. Filter in-stock products

**Example**:
```
Product X: 10,000 units sold (all-time)
Product Y: 8,000 units sold (all-time)
Product Z: 5,000 units sold (all-time)

Rank: X > Y > Z
```

## Scoring Formula

```
Final Score = (Demographic Score × 0.35) +
              (Interest Score × 0.30) +
              (Trending Score × 0.20) +
              (Best-Selling Score × 0.15)
```

Each strategy contributes products with position-based scoring:
- First product: Full weight
- Subsequent products: Decreasing weight (1.0 / (1.0 + position × 0.1))

## Transition to Mahout

### Detection Logic

User transitions from cold-start to Mahout when:
- Has at least 1 order, OR
- Has at least 3 interactions (views, ratings, cart adds)

### Transition Flow

```
1. Check if user is cold-start
   ├─ YES → Use cold-start strategies
   └─ NO → Try Mahout
       ├─ Mahout available → Use Mahout CF
       └─ Mahout unavailable → Fallback to cold-start
```

### Hybrid Approach

The `getHybridRecommendations()` method:
1. First tries Mahout (if user has data)
2. Falls back to cold-start if Mahout unavailable
3. Seamlessly handles the transition

## API Flow

### 1. User Registration/Onboarding

```http
POST /api/user-interests/add-category
{
    "userId": 1,
    "category": "Electronics",
    "weight": 1.0
}
```

### 2. Get Cold-Start Recommendations

```http
GET /api/recommendations/cold-start/1?limit=10
```

**Response**:
```json
[
    {
        "id": 123,
        "name": "Wireless Headphones",
        "category": "Electronics",
        "price": 99.99,
        ...
    },
    ...
]
```

### 3. Check Cold-Start Status

```http
GET /api/recommendations/cold-start/1/status
```

**Response**:
```json
{
    "userId": 1,
    "isColdStart": true,
    "canTransitionToMahout": false
}
```

### 4. Get Explanation

```http
GET /api/recommendations/cold-start/1/explanation
```

**Response**:
```json
{
    "userId": 1,
    "isColdStart": true,
    "age": 28,
    "gender": "MALE",
    "ageGroup": "Adult",
    "interests": [
        {
            "type": "CATEGORY",
            "value": "Electronics",
            "weight": 1.0
        }
    ],
    "strategyWeights": {
        "demographic": 0.35,
        "interest": 0.30,
        "trending": 0.20,
        "bestSelling": 0.15
    }
}
```

### 5. Hybrid Recommendations (Auto-Transition)

```http
GET /api/recommendations/hybrid-cold-start/1?limit=10
```

Automatically uses Mahout if available, otherwise cold-start.

## Database Schema

### user_interests Table

```sql
CREATE TABLE user_interests (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    interest_type VARCHAR(50) NOT NULL,
    value VARCHAR(200) NOT NULL,
    weight DOUBLE NOT NULL DEFAULT 1.0,
    source VARCHAR(20) NOT NULL DEFAULT 'DEFAULT',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    
    INDEX idx_user_interest (user_id, interest_type),
    INDEX idx_user_timestamp (user_id, created_at),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
```

## Usage Examples

### Java Code

```java
@Autowired
private ColdStartRecommendationService coldStartService;

@Autowired
private UserInterestService interestService;

// Add user interests
interestService.addCategoryInterest(userId, "Electronics", 1.0);
interestService.addKeywordInterest(userId, "wireless", 0.8);

// Get cold-start recommendations
List<Product> recommendations = 
    coldStartService.getColdStartRecommendations(userId, 10);

// Check if user can transition to Mahout
boolean canTransition = coldStartService.canTransitionToMahout(userId);

// Get hybrid recommendations (auto-transition)
List<Product> hybridRecs = 
    coldStartService.getHybridRecommendations(userId, 10);
```

## Best Practices

1. **Onboarding**: Collect interests during user registration
2. **Progressive Enhancement**: Start with best-selling, add demographics/interests as available
3. **Monitoring**: Track recommendation quality and adjust weights
4. **A/B Testing**: Test different weight distributions
5. **User Feedback**: Allow users to provide feedback on recommendations

## Performance Considerations

1. **Caching**: Cache trending and best-selling products
2. **Batch Processing**: Pre-calculate trending products periodically
3. **Indexing**: Ensure proper database indexes
4. **Lazy Loading**: Use lazy loading for user relationships

## Future Enhancements

1. **Machine Learning**: Use ML to learn optimal weights
2. **Real-time Trending**: Update trending products in real-time
3. **Interest Inference**: Automatically infer interests from behavior
4. **Multi-factor Scoring**: Add more signals (location, device, etc.)
5. **Personalization**: Fine-tune recommendations based on user feedback

