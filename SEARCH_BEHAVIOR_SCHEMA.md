# Search History and Click Behavior - Database Schema

## Overview

This document describes the database schema for tracking search history and click behavior to enhance product recommendations. The schema is designed for efficient storage and retrieval while integrating with Mahout collaborative filtering.

## Tables

### 1. search_history

Stores user search queries and clicked products from search results.

```sql
CREATE TABLE search_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    query VARCHAR(500) NOT NULL,
    timestamp DATETIME NOT NULL,
    clicked_product_id BIGINT,
    
    INDEX idx_user_timestamp (user_id, timestamp),
    INDEX idx_query (query),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (clicked_product_id) REFERENCES products(id) ON DELETE SET NULL
);
```

**Columns:**
- `id`: Primary key
- `user_id`: Foreign key to users table
- `query`: Search query text (max 500 chars)
- `timestamp`: When the search was performed
- `clicked_product_id`: Product clicked from search results (nullable)

**Indexes:**
- Composite index on `(user_id, timestamp)` for efficient user search history queries
- Index on `query` for keyword analysis

**Usage:**
- Track all user searches
- Link searches to clicked products
- Analyze search patterns over time

---

### 2. click_behavior

Tracks detailed click behavior for products from various sources (search, recommendations, categories, etc.).

```sql
CREATE TABLE click_behavior (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_context VARCHAR(500),
    position INT,
    view_duration INT,
    converted_to_purchase BOOLEAN NOT NULL DEFAULT FALSE,
    timestamp DATETIME NOT NULL,
    
    INDEX idx_user_product_timestamp (user_id, product_id, timestamp),
    INDEX idx_source_type (source_type),
    INDEX idx_timestamp (timestamp),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);
```

**Columns:**
- `id`: Primary key
- `user_id`: Foreign key to users table
- `product_id`: Foreign key to products table
- `source_type`: Source of the click (SEARCH, RECOMMENDATION, CATEGORY, BROWSE, TRENDING)
- `source_context`: Additional context (search query, recommendation type, category name, etc.)
- `position`: Position in the list (1-based) for CTR analysis
- `view_duration`: Time spent viewing the product (in seconds, nullable)
- `converted_to_purchase`: Whether the click led to a purchase
- `timestamp`: When the click occurred

**Indexes:**
- Composite index on `(user_id, product_id, timestamp)` for user-product click history
- Index on `source_type` for source-based analysis
- Index on `timestamp` for time-based queries

**Source Types:**
- `SEARCH`: Clicked from search results
- `RECOMMENDATION`: Clicked from recommendation list
- `CATEGORY`: Clicked from category page
- `BROWSE`: Clicked from general browsing
- `TRENDING`: Clicked from trending products

**Usage:**
- Track all product clicks with context
- Analyze click-through rates (CTR) by source
- Measure conversion rates
- Understand user browsing patterns

---

### 3. keyword_category_mapping

Maps search keywords to product categories for intelligent category-based recommendations.

```sql
CREATE TABLE keyword_category_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    keyword VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    confidence DOUBLE NOT NULL DEFAULT 0.5,
    usage_count BIGINT NOT NULL DEFAULT 0,
    source VARCHAR(20) NOT NULL DEFAULT 'LEARNED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    
    INDEX idx_keyword (keyword),
    INDEX idx_category (category),
    INDEX idx_keyword_category (keyword, category),
    
    UNIQUE KEY uk_keyword_category (keyword, category)
);
```

**Columns:**
- `id`: Primary key
- `keyword`: Search keyword (normalized to lowercase)
- `category`: Product category this keyword maps to
- `confidence`: Confidence score (0.0 to 1.0) - how confident we are in this mapping
- `usage_count`: Number of times this mapping was used/validated
- `source`: Source of the mapping (MANUAL, LEARNED, HYBRID)
- `created_at`: When the mapping was created
- `updated_at`: When the mapping was last updated

**Indexes:**
- Index on `keyword` for keyword lookups
- Index on `category` for category lookups
- Composite index on `(keyword, category)` for efficient mapping queries
- Unique constraint on `(keyword, category)` to prevent duplicates

**Confidence Scores:**
- `0.0 - 0.3`: Low confidence (weak association)
- `0.3 - 0.7`: Medium confidence (moderate association)
- `0.7 - 1.0`: High confidence (strong association)

**Source Types:**
- `MANUAL`: Admin-defined mapping
- `LEARNED`: Automatically learned from user behavior
- `HYBRID`: Combination of manual and learned

**Usage:**
- Map search keywords to relevant categories
- Boost products in relevant categories based on search queries
- Learn associations from user behavior
- Provide category suggestions for search queries

---

## Entity Relationships

```
users
  ├── search_history (1:N)
  │     └── products (N:1 via clicked_product_id)
  └── click_behavior (1:N)
        └── products (N:1)

products
  ├── search_history (1:N via clicked_product_id)
  └── click_behavior (1:N)

keyword_category_mapping
  └── (standalone, references categories by name)
```

## Data Flow

### 1. Search Flow
```
User searches → search_history record created
User clicks product → search_history.clicked_product_id updated
                    → click_behavior record created (source_type='SEARCH')
                    → keyword_category_mapping learned/updated
```

### 2. Recommendation Flow
```
Mahout generates recommendations
User clicks recommendation → click_behavior record created (source_type='RECOMMENDATION')
Search behavior service boosts products based on:
  - Search keywords
  - Category mappings
  - Click history
```

### 3. Learning Flow
```
Search queries analyzed → keywords extracted
Clicked products analyzed → categories identified
Keyword-category associations learned → keyword_category_mapping updated
Confidence scores adjusted based on usage
```

## Storage Optimization

### Indexing Strategy

1. **Time-based queries**: Index on `timestamp` for recent activity queries
2. **User activity**: Composite indexes on `(user_id, timestamp)` for user history
3. **Keyword lookups**: Index on `keyword` for fast category mapping
4. **Source analysis**: Index on `source_type` for CTR analysis

### Data Retention

Consider implementing data retention policies:

```sql
-- Archive old search history (older than 1 year)
DELETE FROM search_history WHERE timestamp < DATE_SUB(NOW(), INTERVAL 1 YEAR);

-- Archive old click behavior (older than 1 year)
DELETE FROM click_behavior WHERE timestamp < DATE_SUB(NOW(), INTERVAL 1 YEAR);

-- Keep keyword mappings (they're valuable long-term)
-- Only update confidence scores based on recent usage
```

### Partitioning (Optional)

For high-volume systems, consider partitioning by date:

```sql
-- Partition search_history by month
ALTER TABLE search_history
PARTITION BY RANGE (YEAR(timestamp) * 100 + MONTH(timestamp)) (
    PARTITION p202401 VALUES LESS THAN (202402),
    PARTITION p202402 VALUES LESS THAN (202403),
    -- ... more partitions
);
```

## Query Examples

### Get Recent Searches for User
```sql
SELECT * FROM search_history
WHERE user_id = ?
ORDER BY timestamp DESC
LIMIT 20;
```

### Get Top Keywords for User
```sql
SELECT query, COUNT(*) as count
FROM search_history
WHERE user_id = ?
GROUP BY query
ORDER BY count DESC
LIMIT 10;
```

### Get Clicked Products from Search
```sql
SELECT DISTINCT p.*
FROM search_history sh
JOIN products p ON sh.clicked_product_id = p.id
WHERE sh.user_id = ? AND sh.clicked_product_id IS NOT NULL
ORDER BY sh.timestamp DESC;
```

### Get Category Mappings for Keywords
```sql
SELECT category, MAX(confidence) as max_confidence
FROM keyword_category_mapping
WHERE keyword IN ('laptop', 'computer', 'notebook')
GROUP BY category
ORDER BY max_confidence DESC;
```

### Get Click-Through Rates by Source
```sql
SELECT source_type, COUNT(*) as clicks, AVG(position) as avg_position
FROM click_behavior
WHERE timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
GROUP BY source_type;
```

## Integration with Mahout

The schema integrates with Mahout recommendations through:

1. **User Interactions**: Click behavior feeds into Mahout's implicit feedback
2. **Category Boosts**: Keyword-category mappings boost relevant products
3. **Search Signals**: Search history provides additional signals for recommendations
4. **Click Signals**: Click behavior indicates product relevance

## Performance Considerations

1. **Batch Inserts**: Use batch inserts for high-volume click tracking
2. **Async Processing**: Process keyword extraction and mapping learning asynchronously
3. **Caching**: Cache frequently accessed keyword-category mappings
4. **Materialized Views**: Consider materialized views for aggregated statistics

## Security and Privacy

1. **Data Anonymization**: Consider anonymizing old search/click data
2. **GDPR Compliance**: Provide data export and deletion capabilities
3. **Access Control**: Restrict access to user behavior data
4. **Audit Logging**: Log access to sensitive user behavior data

