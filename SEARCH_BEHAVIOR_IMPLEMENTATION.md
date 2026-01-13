# Search History and Click Behavior - Implementation Guide

## Overview

This system captures and uses search history and click behavior to enhance product recommendations by integrating with Mahout collaborative filtering. It tracks search keywords, maps them to product categories, and uses click patterns to increase recommendation relevance.

## Architecture

```
┌─────────────────┐
│   User Action   │
│  (Search/Click) │
└────────┬────────┘
         │
         ▼
┌─────────────────────────┐
│  SearchHistoryService   │  ← Tracks searches
│  ClickBehaviorService   │  ← Tracks clicks
└────────┬────────────────┘
         │
         ▼
┌─────────────────────────┐
│ KeywordExtractionService│  ← Extracts keywords
│                         │  ← Maps to categories
└────────┬────────────────┘
         │
         ▼
┌──────────────────────────────┐
│SearchBehaviorRecommendation  │  ← Combines signals
│         Service              │  ← Integrates with Mahout
└────────┬─────────────────────┘
         │
         ▼
┌─────────────────┐
│ Recommendations │
└─────────────────┘
```

## Components

### 1. Models/Entities

#### SearchHistory
- Tracks user search queries
- Links searches to clicked products
- Indexed for efficient queries

#### ClickBehavior
- Tracks detailed click information
- Records source (SEARCH, RECOMMENDATION, CATEGORY, etc.)
- Tracks position, view duration, conversion

#### KeywordCategoryMapping
- Maps keywords to categories
- Stores confidence scores
- Learns from user behavior

### 2. Services

#### KeywordExtractionService
**Purpose**: Extract keywords from search queries and map them to categories

**Key Methods**:
```java
// Extract keywords from a query
Set<String> extractKeywords(String query)

// Map keywords to categories
Map<String, Double> mapKeywordsToCategories(Set<String> keywords)

// Learn mappings from user behavior
void learnMappingFromBehavior(String keyword, String category, double confidenceBoost)

// Get top categories for keywords
List<String> getTopCategories(Set<String> keywords, int limit)
```

**Example**:
```java
@Autowired
private KeywordExtractionService keywordService;

// Extract keywords
Set<String> keywords = keywordService.extractKeywords("wireless bluetooth headphones");
// Result: {"wireless", "bluetooth", "headphones"}

// Map to categories
Map<String, Double> categories = keywordService.mapKeywordsToCategories(keywords);
// Result: {"Electronics": 0.85, "Audio": 0.75}

// Learn from behavior
keywordService.learnMappingFromBehavior("laptop", "Electronics", 0.1);
```

#### ClickBehaviorService
**Purpose**: Track and manage click behavior

**Key Methods**:
```java
// Record a click
ClickBehavior recordClick(Long userId, Long productId, String sourceType, 
                         String sourceContext, Integer position)

// Record search click
ClickBehavior recordSearchClick(Long userId, Long productId, String searchQuery, Integer position)

// Record recommendation click
ClickBehavior recordRecommendationClick(Long userId, Long productId, 
                                       String recommendationType, Integer position)
```

**Example**:
```java
@Autowired
private ClickBehaviorService clickService;

// Record a click from search
clickService.recordSearchClick(userId, productId, "wireless headphones", 3);

// Record a click from recommendations
clickService.recordRecommendationClick(userId, productId, "MAHOUT_CF", 1);
```

#### SearchBehaviorRecommendationService
**Purpose**: Integrate search behavior with Mahout recommendations

**Key Methods**:
```java
// Get recommendations combining Mahout CF with search behavior
List<Product> getRecommendations(Long userId, int numRecommendations)

// Get explanation of recommendations
Map<String, Object> getRecommendationExplanation(Long userId, int numRecommendations)
```

**Scoring Formula**:
```
finalScore = (mahoutScore × 0.6) + 
             (keywordScore × 0.2) + 
             (categoryScore × 0.15) + 
             (clickScore × 0.05)
```

**Example**:
```java
@Autowired
private SearchBehaviorRecommendationService recommendationService;

// Get recommendations
List<Product> recommendations = recommendationService.getRecommendations(userId, 10);

// Get explanation
Map<String, Object> explanation = recommendationService.getRecommendationExplanation(userId, 10);
```

## Data Flow

### 1. Search Flow

```java
// User performs a search
POST /api/search-history/record
{
    "userId": 1,
    "query": "wireless headphones"
}

// SearchHistoryService records the search
SearchHistory search = searchHistoryService.recordSearch(userId, "wireless headphones");

// User clicks on a product from search results
POST /api/search-history/click/record
{
    "userId": 1,
    "productId": 123,
    "sourceType": "SEARCH",
    "sourceContext": "wireless headphones",
    "position": 3
}

// ClickBehaviorService records the click
ClickBehavior click = clickBehaviorService.recordSearchClick(userId, productId, "wireless headphones", 3);

// KeywordExtractionService learns the mapping
keywordService.learnMappingFromBehavior("wireless", "Electronics", 0.1);
keywordService.learnMappingFromBehavior("headphones", "Electronics", 0.1);
```

### 2. Recommendation Flow

```java
// Get recommendations
GET /api/recommendations/search-behavior/1?limit=10

// SearchBehaviorRecommendationService:
// 1. Gets Mahout recommendations with scores
Map<Long, Double> mahoutScores = getMahoutRecommendationsWithScores(userId, 30);

// 2. Extracts keywords from recent searches
List<SearchHistory> searches = getRecentSearches(userId, 30);
Set<String> keywords = keywordExtractionService.extractKeywords(searches);

// 3. Maps keywords to categories
Map<String, Double> categoryScores = keywordExtractionService.mapKeywordsToCategories(keywords);

// 4. Gets clicked products
Set<Long> clickedProductIds = getClickedProductIds(userId, 30);

// 5. Scores each product
for (Product product : candidates) {
    double keywordScore = calculateKeywordMatchScore(product, keywords);
    double categoryScore = calculateCategoryScore(product, categoryScores);
    double clickScore = clickedProductIds.contains(productId) ? 1.0 : 0.0;
    
    double finalScore = (mahoutScore × 0.6) + 
                       (keywordScore × 0.2) + 
                       (categoryScore × 0.15) + 
                       (clickScore × 0.05);
}

// 6. Returns top N products sorted by final score
```

## Integration with Mahout

### How It Works

1. **Base Recommendations**: Gets Mahout collaborative filtering recommendations with scores
2. **Signal Enhancement**: Adds search and click behavior signals
3. **Weighted Combination**: Combines signals using weighted formula
4. **Re-ranking**: Re-ranks products based on combined scores

### Weight Distribution

- **Mahout CF (60%)**: Base collaborative filtering score
- **Keyword Match (20%)**: How well product matches search keywords
- **Category Relevance (15%)**: Category boost based on keyword mappings
- **Click Behavior (5%)**: Boost for previously clicked products

### Example Calculation

```
Product: Wireless Bluetooth Headphones
Category: Electronics

Mahout Score: 0.85 (normalized to 0-1)
Keyword Match: 0.9 (matches "wireless", "bluetooth", "headphones")
Category Score: 0.85 (keyword "wireless" maps to Electronics with 0.85 confidence)
Click Score: 1.0 (user clicked this product before)

Final Score = (0.85 × 0.6) + (0.9 × 0.2) + (0.85 × 0.15) + (1.0 × 0.05)
            = 0.51 + 0.18 + 0.1275 + 0.05
            = 0.8675
```

## API Endpoints

### Search History

```bash
# Record a search
POST /api/search-history/record
{
    "userId": 1,
    "query": "wireless headphones"
}

# Record search with click
POST /api/search-history/record-click
{
    "userId": 1,
    "query": "wireless headphones",
    "productId": 123
}

# Get recent searches
GET /api/search-history/user/1?limit=20
```

### Click Behavior

```bash
# Record a click
POST /api/search-history/click/record
{
    "userId": 1,
    "productId": 123,
    "sourceType": "SEARCH",
    "sourceContext": "wireless headphones",
    "position": 3
}
```

### Recommendations

```bash
# Get search behavior recommendations
GET /api/recommendations/search-behavior/1?limit=10

# Get explanation
GET /api/recommendations/search-behavior/1/explanation
```

## Usage Examples

### Complete Example: Search and Recommend

```java
@Service
public class ProductSearchService {
    
    @Autowired
    private SearchHistoryService searchHistoryService;
    
    @Autowired
    private ClickBehaviorService clickBehaviorService;
    
    @Autowired
    private KeywordExtractionService keywordService;
    
    @Autowired
    private SearchBehaviorRecommendationService recommendationService;
    
    public List<Product> searchAndRecommend(Long userId, String query) {
        // 1. Record the search
        searchHistoryService.recordSearch(userId, query);
        
        // 2. Extract keywords
        Set<String> keywords = keywordService.extractKeywords(query);
        
        // 3. Get category suggestions
        List<String> categories = keywordService.getTopCategories(keywords, 3);
        
        // 4. Search products (your existing search logic)
        List<Product> searchResults = searchProducts(query, categories);
        
        // 5. When user clicks a product
        // clickBehaviorService.recordSearchClick(userId, productId, query, position);
        
        // 6. Get recommendations based on search behavior
        List<Product> recommendations = 
            recommendationService.getRecommendations(userId, 10);
        
        return recommendations;
    }
}
```

### Learning Mappings from Behavior

```java
@Scheduled(cron = "0 0 2 * * ?") // Run daily at 2 AM
public void learnMappingsFromBehavior() {
    // Get all recent searches with clicks
    List<SearchHistory> searches = searchHistoryRepository
        .findRecentSearchesWithClicks(user);
    
    for (SearchHistory search : searches) {
        if (search.getClickedProduct() != null) {
            // Extract keywords
            Set<String> keywords = keywordService.extractKeywords(search.getQuery());
            String category = search.getClickedProduct().getCategory();
            
            // Learn mappings
            for (String keyword : keywords) {
                keywordService.learnMappingFromBehavior(keyword, category, 0.05);
            }
        }
    }
}
```

## Performance Optimization

### 1. Caching

```java
@Service
public class CachedKeywordService {
    
    @Cacheable("keyword-categories")
    public Map<String, Double> mapKeywordsToCategories(Set<String> keywords) {
        // Expensive operation cached
    }
}
```

### 2. Batch Processing

```java
@Transactional
public void batchRecordClicks(List<ClickBehavior> clicks) {
    clickBehaviorRepository.saveAll(clicks);
}
```

### 3. Async Learning

```java
@Async
public void learnMappingsAsync(List<SearchHistory> searches) {
    // Learn mappings asynchronously
}
```

## Testing

### Unit Test Example

```java
@Test
void testKeywordExtraction() {
    Set<String> keywords = keywordService.extractKeywords("wireless bluetooth headphones");
    assertTrue(keywords.contains("wireless"));
    assertTrue(keywords.contains("bluetooth"));
    assertTrue(keywords.contains("headphones"));
    assertFalse(keywords.contains("the")); // Stop word filtered
}

@Test
void testCategoryMapping() {
    keywordService.learnMappingFromBehavior("laptop", "Electronics", 0.8);
    Map<String, Double> categories = keywordService.mapKeywordsToCategories(Set.of("laptop"));
    assertEquals(0.8, categories.get("Electronics"), 0.01);
}

@Test
void testRecommendationScoring() {
    List<Product> recommendations = recommendationService.getRecommendations(userId, 10);
    assertNotNull(recommendations);
    assertTrue(recommendations.size() <= 10);
}
```

## Best Practices

1. **Keyword Normalization**: Always normalize keywords to lowercase
2. **Stop Word Filtering**: Filter out common stop words
3. **Confidence Thresholds**: Use minimum confidence thresholds for mappings
4. **Incremental Learning**: Learn mappings incrementally, not all at once
5. **Data Retention**: Archive old search/click data periodically
6. **Privacy**: Respect user privacy and GDPR requirements
7. **Monitoring**: Monitor recommendation quality and adjust weights

## Troubleshooting

### No Recommendations

- Check if user has search history
- Verify Mahout recommendations are available
- Check keyword-category mappings exist

### Poor Recommendation Quality

- Adjust weight distribution
- Improve keyword extraction
- Increase learning from user behavior
- Review confidence thresholds

### Performance Issues

- Add caching for keyword mappings
- Optimize database queries
- Use batch processing for clicks
- Consider async processing

## Future Enhancements

1. **Machine Learning**: Use ML models for better keyword-category mapping
2. **Semantic Search**: Use NLP for better keyword understanding
3. **Real-time Learning**: Learn mappings in real-time
4. **A/B Testing**: Test different weight distributions
5. **Multi-language**: Support multiple languages for keywords

