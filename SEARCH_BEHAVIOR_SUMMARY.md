# Search History and Click Behavior System - Summary

## What Was Implemented

A complete system to capture and use search history and click behavior for product recommendations, integrated with Mahout collaborative filtering.

## Components Created

### 1. Database Models

- **ClickBehavior.java** - Tracks detailed click behavior (source, position, conversion)
- **KeywordCategoryMapping.java** - Maps keywords to product categories with confidence scores
- **SearchHistory.java** - Already existed, enhanced for click tracking

### 2. Repositories

- **ClickBehaviorRepository.java** - Efficient queries for click behavior analysis
- **KeywordCategoryMappingRepository.java** - Keyword-category mapping queries

### 3. Services

- **KeywordExtractionService.java** - Extracts keywords, maps to categories, learns from behavior
- **ClickBehaviorService.java** - Tracks and manages click behavior
- **SearchBehaviorRecommendationService.java** - Integrates search/click data with Mahout CF

### 4. Controllers

- **SearchHistoryController.java** - Enhanced with click tracking endpoints
- **RecommendationController.java** - Added search behavior recommendation endpoints

### 5. Documentation

- **SEARCH_BEHAVIOR_SCHEMA.md** - Complete database schema documentation
- **SEARCH_BEHAVIOR_IMPLEMENTATION.md** - Implementation guide with examples
- **SEARCH_BEHAVIOR_SUMMARY.md** - This summary document

## Key Features

### ✅ Search Keyword Tracking
- Tracks all user search queries
- Links searches to clicked products
- Extracts meaningful keywords (filters stop words)

### ✅ Keyword-to-Category Mapping
- Maps keywords to product categories
- Confidence scores (0.0-1.0)
- Learns from user behavior automatically
- Supports manual mappings

### ✅ Click Behavior Tracking
- Tracks clicks from multiple sources (SEARCH, RECOMMENDATION, CATEGORY, etc.)
- Records position, view duration, conversion
- Enables CTR analysis

### ✅ Mahout Integration
- Combines Mahout CF scores (60%) with:
  - Keyword matching (20%)
  - Category relevance (15%)
  - Click behavior (5%)
- Re-ranks recommendations based on combined scores

### ✅ Efficient Storage
- Proper indexing for fast queries
- Composite indexes for common query patterns
- Optimized for time-based queries

## Database Schema

### Tables

1. **search_history** - User search queries and clicked products
2. **click_behavior** - Detailed click tracking with source context
3. **keyword_category_mapping** - Keyword-to-category mappings with confidence

### Key Indexes

- `(user_id, timestamp)` - User activity queries
- `(keyword, category)` - Mapping lookups
- `source_type` - Source-based analysis

## API Endpoints

### Search History
- `POST /api/search-history/record` - Record a search
- `POST /api/search-history/record-click` - Record search with click
- `GET /api/search-history/user/{userId}` - Get user's search history

### Click Behavior
- `POST /api/search-history/click/record` - Record a click

### Recommendations
- `GET /api/recommendations/search-behavior/{userId}` - Get recommendations
- `GET /api/recommendations/search-behavior/{userId}/explanation` - Get explanation

## How It Works

1. **User searches** → Search recorded in `search_history`
2. **User clicks product** → Click recorded in `click_behavior`
3. **System learns** → Keywords mapped to categories in `keyword_category_mapping`
4. **Recommendations generated**:
   - Get Mahout CF recommendations
   - Extract keywords from recent searches
   - Map keywords to categories
   - Boost products matching keywords/categories
   - Boost previously clicked products
   - Combine scores: `(Mahout × 0.6) + (Keyword × 0.2) + (Category × 0.15) + (Click × 0.05)`
5. **Return top N** products sorted by combined score

## Example Flow

```
User searches: "wireless headphones"
→ SearchHistory record created
→ Keywords extracted: {"wireless", "headphones"}

User clicks product: "Sony WH-1000XM4" (Electronics category)
→ ClickBehavior record created (source: SEARCH)
→ Keywords mapped to "Electronics" category
→ Confidence scores updated

Next recommendation request:
→ Mahout recommends products (base score: 0.85)
→ "Sony WH-1000XM4" matches keywords: +0.2
→ "Sony WH-1000XM4" in Electronics: +0.15
→ "Sony WH-1000XM4" was clicked: +0.05
→ Final score: 0.85×0.6 + 0.2 + 0.15 + 0.05 = 0.91
→ Product ranked higher in recommendations
```

## Usage Example

```java
// Record a search
searchHistoryService.recordSearch(userId, "wireless headphones");

// User clicks a product
clickBehaviorService.recordSearchClick(userId, productId, "wireless headphones", 3);

// Get recommendations
List<Product> recommendations = 
    searchBehaviorRecommendationService.getRecommendations(userId, 10);
```

## Benefits

1. **Increased Relevance**: Recommendations match user's search intent
2. **Better CTR**: Products matching search keywords get higher visibility
3. **Learning System**: Automatically learns keyword-category associations
4. **Mahout Integration**: Enhances collaborative filtering with behavioral signals
5. **Efficient Storage**: Optimized schema with proper indexing

## Files Created

```
src/main/java/com/example/Ecommerce/
├── model/
│   ├── ClickBehavior.java
│   └── KeywordCategoryMapping.java
├── repository/
│   ├── ClickBehaviorRepository.java
│   └── KeywordCategoryMappingRepository.java
├── service/
│   ├── KeywordExtractionService.java
│   ├── ClickBehaviorService.java
│   └── SearchBehaviorRecommendationService.java
└── controller/
    ├── SearchHistoryController.java (enhanced)
    └── RecommendationController.java (enhanced)

Documentation:
├── SEARCH_BEHAVIOR_SCHEMA.md
├── SEARCH_BEHAVIOR_IMPLEMENTATION.md
└── SEARCH_BEHAVIOR_SUMMARY.md
```

## Next Steps

1. **Initialize Mappings**: Run `keywordExtractionService.initializeMappingsFromProducts()`
2. **Start Tracking**: Begin recording searches and clicks
3. **Monitor Performance**: Track recommendation quality metrics
4. **Tune Weights**: Adjust weight distribution based on performance
5. **Learn Continuously**: Set up scheduled jobs to learn from behavior

## Testing

Test the system with:
1. Record searches and clicks
2. Verify keyword extraction
3. Check category mappings
4. Test recommendation quality
5. Monitor performance metrics

## Performance Considerations

- **Caching**: Cache keyword-category mappings
- **Batch Processing**: Batch insert clicks for high volume
- **Async Learning**: Learn mappings asynchronously
- **Data Retention**: Archive old data periodically

## Compliance

- **Privacy**: Respect user privacy
- **GDPR**: Provide data export/deletion
- **Security**: Secure access to user behavior data

