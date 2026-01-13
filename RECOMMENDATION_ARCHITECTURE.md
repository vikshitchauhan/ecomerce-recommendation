# Production-Grade Hybrid Recommendation System Architecture

## Overview
This document describes the architecture of a production-grade hybrid recommendation system using Apache Mahout, integrated into a Spring Boot e-commerce application.

## Architecture Principles

### 1. **Hybrid Approach**
The system combines multiple recommendation strategies to provide accurate and diverse recommendations:
- **Collaborative Filtering** (Mahout) - 40% weight
- **Content-Based** - 25% weight
- **Search-Based** - 20% weight
- **Demographic-Based** - 15% weight

### 2. **Strategy Pattern**
All recommendation strategies implement the `RecommendationStrategy` interface, allowing for:
- Easy addition of new strategies
- Independent testing and optimization
- Flexible weighting and combination

### 3. **Cold-Start Handling**
The system includes a dedicated `ColdStartHandler` that provides recommendations for new users with no interaction history.

---

## Component Architecture

### Layer 1: Models & Entities

#### User Model (Enhanced)
```java
- id
- email
- password (BCrypt hashed)
- name
- age (for demographic recommendations)
- gender (MALE, FEMALE, OTHER)
- createdAt
```

#### SearchHistory Entity
```java
- id
- user (ManyToOne)
- query
- timestamp
- clickedProduct (ManyToOne) - tracks which product user clicked from search
```

#### UserInteraction Entity
```java
- id
- user (ManyToOne)
- product (ManyToOne)
- interactionType (VIEW, PURCHASE, RATING, CART_ADD)
- rating (1.0 to 5.0)
- timestamp
```

### Layer 2: Strategy Services

#### 1. MahoutCollaborativeFilteringService
**Responsibility**: User-based collaborative filtering using Apache Mahout

**How it works**:
- Builds a Mahout DataModel from user interactions (purchases, ratings)
- Uses Pearson Correlation Similarity to find similar users
- Recommends products liked by similar users

**Weight**: 40% (highest priority)

**Data Flow**:
```
Database (UserInteraction) 
  → Mahout DataModel (CSV temp file)
  → UserSimilarity (Pearson Correlation)
  → UserNeighborhood
  → GenericUserBasedRecommender
  → Recommendations
```

#### 2. ContentBasedRecommendationService
**Responsibility**: Recommends products based on categories/attributes of products user interacted with

**How it works**:
- Builds user preference profile from interaction history
- Weights categories: PURCHASE (5.0), RATING (rating value), CART_ADD (3.0), VIEW (1.0)
- Scores products based on category matches

**Weight**: 25%

#### 3. SearchBasedRecommendationService
**Responsibility**: Recommends products based on user's search queries

**How it works**:
- Extracts keywords from recent search history (last 30 days)
- Matches products by name, description, category
- Boosts products that were clicked from search results

**Weight**: 20%

#### 4. DemographicRecommendationService
**Responsibility**: Recommends products based on user's age and gender

**How it works**:
- Finds users with similar demographics (age group, gender)
- Identifies products purchased by similar users
- Scores by purchase frequency

**Weight**: 15%

### Layer 3: Hybrid Service

#### HybridRecommendationService
**Responsibility**: Combines results from all strategies with weighted scoring

**Algorithm**:
1. Check if user is in cold-start state
2. If cold-start → use ColdStartHandler
3. Otherwise:
   - Get recommendations from each applicable strategy
   - Score each product: `score = weight * position_score`
   - Combine scores across strategies
   - Sort by total score
   - Return top N products

**Diversity Feature**:
- `getDiverseRecommendations()` ensures variety by category
- Prevents too many products from same category

### Layer 4: Cold-Start Handler

#### ColdStartHandler
**Responsibility**: Provides recommendations for new users

**Strategies**:
1. **Demographic-based**: If user has age/gender, recommend popular products for that demographic
2. **Popular products**: Best-selling products (fallback)

---

## Data Flow

### Request Flow
```
User Request
  ↓
RecommendationController
  ↓
RecommendationService
  ↓
HybridRecommendationService
  ↓
  ├─→ ColdStartHandler (if new user)
  └─→ Strategy Services (if existing user)
      ├─→ MahoutCollaborativeFilteringService
      ├─→ ContentBasedRecommendationService
      ├─→ SearchBasedRecommendationService
      └─→ DemographicRecommendationService
  ↓
Weighted Score Combination
  ↓
Return Top N Recommendations
```

### Mahout Integration Flow
```
UserInteractions (DB)
  ↓
Extract user_id, product_id, preference
  ↓
Create CSV temp file (Mahout format)
  ↓
FileDataModel (Mahout)
  ↓
PearsonCorrelationSimilarity
  ↓
ThresholdUserNeighborhood
  ↓
GenericUserBasedRecommender
  ↓
Recommendations (Mahout IDs)
  ↓
Map back to Product entities
```

---

## Service Responsibilities

### RecommendationService (Facade)
- Main entry point for recommendations
- Delegates to HybridRecommendationService
- Maintains backward compatibility

### HybridRecommendationService (Orchestrator)
- Coordinates multiple strategies
- Implements weighted combination algorithm
- Handles error cases and fallbacks
- Provides diversity features

### Strategy Services (Implementers)
- Each implements `RecommendationStrategy` interface
- Independent recommendation algorithms
- Self-contained logic and data access

### ColdStartHandler (Specialized Handler)
- Detects cold-start users
- Provides appropriate fallback recommendations
- Demographic-aware if data available

### MahoutRecommendationService (Low-level)
- Wraps Apache Mahout functionality
- Handles Mahout DataModel creation
- Manages ID mappings (DB IDs ↔ Mahout IDs)

---

## Where Mahout Fits in Spring Boot

### 1. **Dependency Management**
Mahout is included in `pom.xml`:
```xml
<dependency>
    <groupId>org.apache.mahout</groupId>
    <artifactId>mahout-core</artifactId>
    <version>0.9</version>
</dependency>
```

### 2. **Service Integration**
- `MahoutRecommendationService` is a Spring `@Service`
- Wrapped by `MahoutCollaborativeFilteringService` (Strategy pattern)
- Autowired into `HybridRecommendationService`

### 3. **Data Model Creation**
- Reads from database (UserInteraction entities)
- Creates temporary CSV file (Mahout format)
- Builds `FileDataModel` from CSV
- Converts back to Product entities for results

### 4. **Initialization**
- `initializeRecommender()` creates Mahout recommender
- Called on first request or can be pre-initialized
- Can be refreshed with `refreshRecommender()`

---

## API Endpoints

### Recommendations
- `GET /api/recommendations/user/{userId}?limit=10` - Get hybrid recommendations
- `GET /api/recommendations/user/{userId}/diverse?limit=10` - Get diverse recommendations
- `GET /api/recommendations/user/{userId}/explanation?limit=10` - Get recommendation explanation
- `GET /api/recommendations/similar/{productId}?limit=5` - Get similar products

### Search History
- `POST /api/search-history/record` - Record a search query
- `POST /api/search-history/record-click` - Record search with clicked product
- `GET /api/search-history/user/{userId}?limit=20` - Get recent searches

### User Interactions
- `POST /api/recommendations/interaction/view` - Record product view
- `POST /api/recommendations/interaction/rating` - Record product rating

---

## Scalability Considerations

### 1. **Caching**
- Consider caching recommendations per user (Redis)
- Cache Mahout DataModel (refresh periodically)
- Cache popular products for cold-start

### 2. **Async Processing**
- Recommendation computation can be async
- Pre-compute recommendations for active users
- Batch update Mahout model (nightly)

### 3. **Database Optimization**
- Indexes on `user_interactions(user_id, timestamp)`
- Indexes on `search_history(user_id, timestamp)`
- Partition tables by date if needed

### 4. **Mahout Optimization**
- Use `GenericItemBasedRecommender` for item-item similarity (scales better)
- Consider Mahout Spark integration for very large datasets
- Pre-compute similarity matrices

---

## Testing Strategy

### Unit Tests
- Test each strategy independently
- Mock repositories and dependencies
- Test cold-start scenarios

### Integration Tests
- Test HybridRecommendationService with real data
- Test Mahout integration end-to-end
- Test API endpoints

### Performance Tests
- Load test with realistic user volumes
- Measure recommendation latency
- Test Mahout model refresh time

---

## Monitoring & Logging

### Key Metrics
- Recommendation latency
- Strategy success rates
- Cold-start percentage
- Mahout model size and refresh frequency

### Logging
- Strategy selection and weights
- Cold-start detection
- Mahout errors (fallback to other strategies)
- Recommendation explanation (debug mode)

---

## Future Enhancements

1. **Real-time Learning**: Update recommendations as user interacts
2. **A/B Testing**: Test different strategy weights
3. **Deep Learning**: Add neural network-based recommendations
4. **Explainability**: Enhanced explanation of recommendations
5. **Multi-armed Bandits**: Optimize strategy weights dynamically

---

## Login System Fix

### Changes Made
1. **Password Hashing**: Uses BCrypt via Spring Security Crypto
2. **Secure Authentication**: `authenticateUser()` method with proper password checking
3. **Password Protection**: Passwords are never returned in API responses

### Implementation
- `UserService.authenticateUser()` - Proper authentication
- Password hashing on registration and updates
- Backward compatibility for existing plaintext passwords

---

## Summary

This architecture provides:
- ✅ Hybrid recommendation system
- ✅ Apache Mahout collaborative filtering
- ✅ Multiple personalization strategies (age, gender, search, purchase history)
- ✅ Cold-start handling
- ✅ Clean, scalable architecture
- ✅ Production-grade error handling
- ✅ Secure login system

The system is designed to be maintainable, testable, and scalable for production use.

