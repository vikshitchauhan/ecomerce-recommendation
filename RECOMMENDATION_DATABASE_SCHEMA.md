# Recommendation System - MySQL Database Schema

## Overview

Comprehensive MySQL database schema design for a production-grade recommendation system supporting user behavior tracking, search history, click logs, recommendation logs, and product-category mapping.

## Table Design

### 1. user_interactions (User Behavior Events)

Tracks all user interactions with products (views, purchases, ratings, cart additions).

```sql
CREATE TABLE user_interactions (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    product_id BIGINT UNSIGNED NOT NULL,
    interaction_type ENUM('VIEW', 'PURCHASE', 'RATING', 'CART_ADD', 'CART_REMOVE', 'WISHLIST_ADD') NOT NULL,
    rating DECIMAL(2,1) NULL COMMENT '1.0 to 5.0 for rating interactions',
    quantity INT UNSIGNED DEFAULT 1 COMMENT 'Quantity for purchase/cart interactions',
    session_id VARCHAR(100) NULL COMMENT 'Session identifier for tracking',
    device_type VARCHAR(50) NULL COMMENT 'MOBILE, DESKTOP, TABLET',
    ip_address VARCHAR(45) NULL COMMENT 'IPv4 or IPv6 address',
    user_agent TEXT NULL,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_timestamp (user_id, timestamp DESC),
    INDEX idx_product_timestamp (product_id, timestamp DESC),
    INDEX idx_user_product (user_id, product_id),
    INDEX idx_interaction_type (interaction_type, timestamp DESC),
    INDEX idx_timestamp (timestamp DESC),
    INDEX idx_user_type_timestamp (user_id, interaction_type, timestamp DESC),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
PARTITION BY RANGE (YEAR(timestamp) * 100 + MONTH(timestamp)) (
    PARTITION p202401 VALUES LESS THAN (202402),
    PARTITION p202402 VALUES LESS THAN (202403),
    PARTITION p202403 VALUES LESS THAN (202404),
    PARTITION p202404 VALUES LESS THAN (202405),
    PARTITION p202405 VALUES LESS THAN (202406),
    PARTITION p202406 VALUES LESS THAN (202407),
    PARTITION p202407 VALUES LESS THAN (202408),
    PARTITION p202408 VALUES LESS THAN (202409),
    PARTITION p202409 VALUES LESS THAN (202410),
    PARTITION p202410 VALUES LESS THAN (202411),
    PARTITION p202411 VALUES LESS THAN (202412),
    PARTITION p202412 VALUES LESS THAN (202501),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);
```

**Indexing Strategy:**
- `idx_user_timestamp`: Fast retrieval of user's recent interactions
- `idx_product_timestamp`: Product popularity analysis
- `idx_user_product`: Check if user interacted with specific product
- `idx_interaction_type`: Filter by interaction type
- `idx_user_type_timestamp`: User's specific interaction types over time

**Partitioning:** Monthly partitions for efficient data management and archiving

---

### 2. search_history (Search Queries)

Tracks user search queries and clicked results.

```sql
CREATE TABLE search_history (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    query VARCHAR(500) NOT NULL,
    query_normalized VARCHAR(500) NOT NULL COMMENT 'Lowercase, trimmed for analysis',
    result_count INT UNSIGNED DEFAULT 0 COMMENT 'Number of results returned',
    clicked_product_id BIGINT UNSIGNED NULL,
    clicked_position INT UNSIGNED NULL COMMENT 'Position of clicked product (1-based)',
    session_id VARCHAR(100) NULL,
    device_type VARCHAR(50) NULL,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_timestamp (user_id, timestamp DESC),
    INDEX idx_query_normalized (query_normalized(100)),
    INDEX idx_timestamp (timestamp DESC),
    INDEX idx_user_query (user_id, query_normalized(100)),
    INDEX idx_clicked_product (clicked_product_id, timestamp DESC),
    FULLTEXT INDEX idx_query_fulltext (query),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (clicked_product_id) REFERENCES products(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
PARTITION BY RANGE (YEAR(timestamp) * 100 + MONTH(timestamp)) (
    PARTITION p202401 VALUES LESS THAN (202402),
    PARTITION p202402 VALUES LESS THAN (202403),
    PARTITION p202403 VALUES LESS THAN (202404),
    PARTITION p202404 VALUES LESS THAN (202405),
    PARTITION p202405 VALUES LESS THAN (202406),
    PARTITION p202406 VALUES LESS THAN (202407),
    PARTITION p202407 VALUES LESS THAN (202408),
    PARTITION p202408 VALUES LESS THAN (202409),
    PARTITION p202409 VALUES LESS THAN (202410),
    PARTITION p202410 VALUES LESS THAN (202411),
    PARTITION p202411 VALUES LESS THAN (202412),
    PARTITION p202412 VALUES LESS THAN (202501),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);
```

**Indexing Strategy:**
- `idx_user_timestamp`: User's search history
- `idx_query_normalized`: Keyword analysis (prefix index for performance)
- `idx_query_fulltext`: Full-text search on queries
- `idx_clicked_product`: Products clicked from search

**Normalization:** Store normalized query for consistent analysis

---

### 3. click_behavior (Click Logs)

Detailed click tracking with source context and conversion data.

```sql
CREATE TABLE click_behavior (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    product_id BIGINT UNSIGNED NOT NULL,
    source_type ENUM('SEARCH', 'RECOMMENDATION', 'CATEGORY', 'BROWSE', 'TRENDING', 'PROMOTION', 'EMAIL', 'AD') NOT NULL,
    source_context VARCHAR(500) NULL COMMENT 'Search query, recommendation type, category name, etc.',
    recommendation_id BIGINT UNSIGNED NULL COMMENT 'Link to recommendation_logs if from recommendation',
    position INT UNSIGNED NULL COMMENT 'Position in list (1-based)',
    view_duration INT UNSIGNED NULL COMMENT 'Time spent viewing (seconds)',
    scroll_depth INT UNSIGNED NULL COMMENT 'Percentage of page scrolled',
    converted_to_purchase BOOLEAN NOT NULL DEFAULT FALSE,
    purchase_order_id BIGINT UNSIGNED NULL COMMENT 'Order ID if converted',
    session_id VARCHAR(100) NULL,
    device_type VARCHAR(50) NULL,
    ip_address VARCHAR(45) NULL,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_product_timestamp (user_id, product_id, timestamp DESC),
    INDEX idx_source_type (source_type, timestamp DESC),
    INDEX idx_timestamp (timestamp DESC),
    INDEX idx_recommendation (recommendation_id, timestamp DESC),
    INDEX idx_conversion (converted_to_purchase, timestamp DESC),
    INDEX idx_user_source (user_id, source_type, timestamp DESC),
    INDEX idx_product_source (product_id, source_type, timestamp DESC),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    FOREIGN KEY (recommendation_id) REFERENCES recommendation_logs(id) ON DELETE SET NULL,
    FOREIGN KEY (purchase_order_id) REFERENCES orders(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
PARTITION BY RANGE (YEAR(timestamp) * 100 + MONTH(timestamp)) (
    PARTITION p202401 VALUES LESS THAN (202402),
    PARTITION p202402 VALUES LESS THAN (202403),
    PARTITION p202403 VALUES LESS THAN (202404),
    PARTITION p202404 VALUES LESS THAN (202405),
    PARTITION p202405 VALUES LESS THAN (202406),
    PARTITION p202406 VALUES LESS THAN (202407),
    PARTITION p202407 VALUES LESS THAN (202408),
    PARTITION p202408 VALUES LESS THAN (202409),
    PARTITION p202409 VALUES LESS THAN (202410),
    PARTITION p202410 VALUES LESS THAN (202411),
    PARTITION p202411 VALUES LESS THAN (202412),
    PARTITION p202412 VALUES LESS THAN (202501),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);
```

**Indexing Strategy:**
- `idx_user_product_timestamp`: User's click history for specific products
- `idx_source_type`: Analyze clicks by source
- `idx_recommendation`: Link clicks to recommendations
- `idx_conversion`: Conversion analysis
- `idx_user_source`: User behavior by source

---

### 4. recommendation_logs (Recommendation Generation Logs)

Tracks every recommendation generation event for analysis and optimization.

```sql
CREATE TABLE recommendation_logs (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    strategy VARCHAR(50) NOT NULL COMMENT 'COLD_START, PERSONALIZED_MAHOUT, HYBRID, etc.',
    request_limit INT UNSIGNED NOT NULL COMMENT 'Number of recommendations requested',
    returned_count INT UNSIGNED NOT NULL COMMENT 'Number of recommendations returned',
    product_ids JSON NOT NULL COMMENT 'Array of recommended product IDs in order',
    scores JSON NULL COMMENT 'Array of recommendation scores',
    generation_time_ms INT UNSIGNED NULL COMMENT 'Time taken to generate (milliseconds)',
    is_cold_start BOOLEAN NOT NULL DEFAULT FALSE,
    user_has_history BOOLEAN NOT NULL DEFAULT FALSE,
    session_id VARCHAR(100) NULL,
    device_type VARCHAR(50) NULL,
    ip_address VARCHAR(45) NULL,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_timestamp (user_id, timestamp DESC),
    INDEX idx_strategy (strategy, timestamp DESC),
    INDEX idx_timestamp (timestamp DESC),
    INDEX idx_cold_start (is_cold_start, timestamp DESC),
    INDEX idx_user_strategy (user_id, strategy, timestamp DESC),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
PARTITION BY RANGE (YEAR(timestamp) * 100 + MONTH(timestamp)) (
    PARTITION p202401 VALUES LESS THAN (202402),
    PARTITION p202402 VALUES LESS THAN (202403),
    PARTITION p202403 VALUES LESS THAN (202404),
    PARTITION p202404 VALUES LESS THAN (202405),
    PARTITION p202405 VALUES LESS THAN (202406),
    PARTITION p202406 VALUES LESS THAN (202407),
    PARTITION p202407 VALUES LESS THAN (202408),
    PARTITION p202408 VALUES LESS THAN (202409),
    PARTITION p202409 VALUES LESS THAN (202410),
    PARTITION p202410 VALUES LESS THAN (202411),
    PARTITION p202411 VALUES LESS THAN (202412),
    PARTITION p202412 VALUES LESS THAN (202501),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);
```

**Indexing Strategy:**
- `idx_user_timestamp`: User's recommendation history
- `idx_strategy`: Analyze strategy performance
- `idx_cold_start`: Cold-start vs personalized analysis
- `idx_user_strategy`: User-specific strategy performance

**JSON Storage:** Product IDs and scores stored as JSON for flexibility

---

### 5. product_categories (Product-Category Mapping)

Enhanced product-category mapping with hierarchical support and metadata.

```sql
CREATE TABLE product_categories (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT UNSIGNED NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    category_path VARCHAR(500) NULL COMMENT 'Hierarchical path: Electronics > Audio > Headphones',
    is_primary BOOLEAN NOT NULL DEFAULT TRUE COMMENT 'Primary category for product',
    confidence DECIMAL(3,2) DEFAULT 1.00 COMMENT 'Confidence score 0.00-1.00',
    assigned_by VARCHAR(50) DEFAULT 'SYSTEM' COMMENT 'SYSTEM, ADMIN, ML_MODEL',
    assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_product_category (product_id, category_name),
    INDEX idx_category (category_name),
    INDEX idx_product (product_id),
    INDEX idx_primary (is_primary, category_name),
    INDEX idx_category_path (category_path(100)),
    
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

**Indexing Strategy:**
- `uk_product_category`: Unique constraint + fast lookup
- `idx_category`: Fast category-based queries
- `idx_primary`: Primary category queries
- `idx_category_path`: Hierarchical category queries

---

### 6. recommendation_performance (Performance Metrics)

Aggregated performance metrics for recommendations (CTR, conversion, etc.).

```sql
CREATE TABLE recommendation_performance (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    recommendation_log_id BIGINT UNSIGNED NOT NULL,
    product_id BIGINT UNSIGNED NOT NULL,
    position INT UNSIGNED NOT NULL COMMENT 'Position in recommendation list',
    was_clicked BOOLEAN NOT NULL DEFAULT FALSE,
    was_purchased BOOLEAN NOT NULL DEFAULT FALSE,
    click_time_ms INT UNSIGNED NULL COMMENT 'Time from recommendation to click (ms)',
    purchase_time_ms INT UNSIGNED NULL COMMENT 'Time from recommendation to purchase (ms)',
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_recommendation (recommendation_log_id, position),
    INDEX idx_product (product_id, timestamp DESC),
    INDEX idx_clicked (was_clicked, timestamp DESC),
    INDEX idx_purchased (was_purchased, timestamp DESC),
    INDEX idx_timestamp (timestamp DESC),
    
    FOREIGN KEY (recommendation_log_id) REFERENCES recommendation_logs(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
PARTITION BY RANGE (YEAR(timestamp) * 100 + MONTH(timestamp)) (
    PARTITION p202401 VALUES LESS THAN (202402),
    PARTITION p202402 VALUES LESS THAN (202403),
    PARTITION p202403 VALUES LESS THAN (202404),
    PARTITION p202404 VALUES LESS THAN (202405),
    PARTITION p202405 VALUES LESS THAN (202406),
    PARTITION p202406 VALUES LESS THAN (202407),
    PARTITION p202407 VALUES LESS THAN (202408),
    PARTITION p202408 VALUES LESS THAN (202409),
    PARTITION p202409 VALUES LESS THAN (202410),
    PARTITION p202410 VALUES LESS THAN (202411),
    PARTITION p202411 VALUES LESS THAN (202412),
    PARTITION p202412 VALUES LESS THAN (202501),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);
```

**Purpose:** Track individual product performance within recommendations for CTR analysis

---

## Indexing Strategy

### Composite Indexes

Composite indexes are ordered by selectivity (most selective first):

1. **User + Timestamp**: Most queries filter by user first, then time
   ```sql
   INDEX idx_user_timestamp (user_id, timestamp DESC)
   ```

2. **User + Product**: Check if user interacted with specific product
   ```sql
   INDEX idx_user_product (user_id, product_id)
   ```

3. **User + Type + Timestamp**: User's specific interaction types
   ```sql
   INDEX idx_user_type_timestamp (user_id, interaction_type, timestamp DESC)
   ```

### Covering Indexes

Indexes that include all columns needed for a query:

```sql
-- Example: Get user interactions with product info
CREATE INDEX idx_user_product_covering 
ON user_interactions (user_id, product_id, interaction_type, timestamp DESC, rating);
```

### Partial Indexes (MySQL 8.0+)

Index only relevant rows:

```sql
-- Index only purchases
CREATE INDEX idx_purchases_only 
ON user_interactions (user_id, product_id, timestamp DESC)
WHERE interaction_type = 'PURCHASE';
```

---

## Performance Optimization

### 1. Partitioning Strategy

**Monthly Partitioning:**
- Efficient data archiving
- Faster queries on recent data
- Easy partition management

**Partition Maintenance:**
```sql
-- Add new partition
ALTER TABLE user_interactions 
ADD PARTITION (PARTITION p202501 VALUES LESS THAN (202502));

-- Drop old partition (archive first!)
ALTER TABLE user_interactions 
DROP PARTITION p202401;
```

### 2. Query Optimization

**Use EXPLAIN:**
```sql
EXPLAIN SELECT * FROM user_interactions 
WHERE user_id = 1 AND timestamp > DATE_SUB(NOW(), INTERVAL 30 DAY);
```

**Limit Result Sets:**
```sql
-- Always use LIMIT
SELECT * FROM user_interactions 
WHERE user_id = 1 
ORDER BY timestamp DESC 
LIMIT 100;
```

**Avoid SELECT *:**
```sql
-- Select only needed columns
SELECT user_id, product_id, interaction_type, timestamp 
FROM user_interactions 
WHERE user_id = 1;
```

### 3. Caching Strategy

**Materialized Views (via Scheduled Jobs):**
```sql
-- Daily aggregated user preferences
CREATE TABLE user_preferences_daily AS
SELECT 
    user_id,
    product_id,
    COUNT(*) as interaction_count,
    MAX(timestamp) as last_interaction
FROM user_interactions
WHERE timestamp >= DATE_SUB(CURDATE(), INTERVAL 1 DAY)
GROUP BY user_id, product_id;

CREATE INDEX idx_user_pref ON user_preferences_daily (user_id, interaction_count DESC);
```

### 4. Archiving Strategy

**Archive Old Data:**
```sql
-- Archive data older than 1 year
CREATE TABLE user_interactions_archive LIKE user_interactions;

INSERT INTO user_interactions_archive
SELECT * FROM user_interactions
WHERE timestamp < DATE_SUB(NOW(), INTERVAL 1 YEAR);

DELETE FROM user_interactions
WHERE timestamp < DATE_SUB(NOW(), INTERVAL 1 YEAR);
```

### 5. Connection Pooling

**HikariCP Configuration (application.properties):**
```properties
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
spring.datasource.hikari.max-lifetime=1800000
```

### 6. Read Replicas

For read-heavy workloads:
```sql
-- Route read queries to replica
-- Write queries to primary
```

---

## Query Examples

### Get User's Recent Interactions

```sql
SELECT 
    ui.*,
    p.name as product_name,
    p.category
FROM user_interactions ui
JOIN products p ON ui.product_id = p.id
WHERE ui.user_id = 1
  AND ui.timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
ORDER BY ui.timestamp DESC
LIMIT 100;
```

### Get Top Clicked Products from Recommendations

```sql
SELECT 
    cb.product_id,
    p.name,
    COUNT(*) as click_count,
    SUM(CASE WHEN cb.converted_to_purchase THEN 1 ELSE 0 END) as purchase_count
FROM click_behavior cb
JOIN products p ON cb.product_id = p.id
WHERE cb.source_type = 'RECOMMENDATION'
  AND cb.timestamp >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY cb.product_id, p.name
ORDER BY click_count DESC
LIMIT 20;
```

### Get Recommendation CTR by Strategy

```sql
SELECT 
    rl.strategy,
    COUNT(DISTINCT rl.id) as total_recommendations,
    COUNT(DISTINCT rp.id) as total_products_recommended,
    SUM(CASE WHEN rp.was_clicked THEN 1 ELSE 0 END) as total_clicks,
    SUM(CASE WHEN rp.was_purchased THEN 1 ELSE 0 END) as total_purchases,
    ROUND(SUM(CASE WHEN rp.was_clicked THEN 1 ELSE 0 END) * 100.0 / COUNT(DISTINCT rp.id), 2) as ctr_percentage,
    ROUND(SUM(CASE WHEN rp.was_purchased THEN 1 ELSE 0 END) * 100.0 / SUM(CASE WHEN rp.was_clicked THEN 1 ELSE 0 END), 2) as conversion_rate
FROM recommendation_logs rl
LEFT JOIN recommendation_performance rp ON rl.id = rp.recommendation_log_id
WHERE rl.timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
GROUP BY rl.strategy;
```

### Get User's Search-to-Purchase Funnel

```sql
SELECT 
    sh.query,
    COUNT(DISTINCT sh.id) as search_count,
    COUNT(DISTINCT sh.clicked_product_id) as click_count,
    COUNT(DISTINCT o.id) as purchase_count
FROM search_history sh
LEFT JOIN orders o ON o.user_id = sh.user_id 
    AND o.order_date BETWEEN sh.timestamp AND DATE_ADD(sh.timestamp, INTERVAL 7 DAY)
WHERE sh.user_id = 1
  AND sh.timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
GROUP BY sh.query
ORDER BY search_count DESC;
```

---

## Maintenance Scripts

### Daily Maintenance

```sql
-- Update statistics
ANALYZE TABLE user_interactions;
ANALYZE TABLE search_history;
ANALYZE TABLE click_behavior;
ANALYZE TABLE recommendation_logs;

-- Check partition health
SELECT 
    TABLE_NAME,
    PARTITION_NAME,
    TABLE_ROWS,
    DATA_LENGTH,
    INDEX_LENGTH
FROM INFORMATION_SCHEMA.PARTITIONS
WHERE TABLE_SCHEMA = 'your_database'
  AND TABLE_NAME IN ('user_interactions', 'search_history', 'click_behavior', 'recommendation_logs')
ORDER BY TABLE_NAME, PARTITION_NAME;
```

### Weekly Maintenance

```sql
-- Optimize tables
OPTIMIZE TABLE user_interactions;
OPTIMIZE TABLE search_history;
OPTIMIZE TABLE click_behavior;
OPTIMIZE TABLE recommendation_logs;

-- Check index usage
SELECT 
    OBJECT_SCHEMA,
    OBJECT_NAME,
    INDEX_NAME,
    COUNT_FETCH,
    COUNT_INSERT,
    COUNT_UPDATE,
    COUNT_DELETE
FROM performance_schema.table_io_waits_summary_by_index_usage
WHERE OBJECT_SCHEMA = 'your_database'
ORDER BY COUNT_FETCH DESC;
```

---

## Data Retention Policy

### Recommended Retention Periods

| Table | Retention Period | Archive Strategy |
|-------|-----------------|------------------|
| user_interactions | 2 years | Archive to separate table |
| search_history | 1 year | Archive to separate table |
| click_behavior | 1 year | Archive to separate table |
| recommendation_logs | 6 months | Archive to separate table |
| recommendation_performance | 1 year | Archive to separate table |
| product_categories | Permanent | No archiving needed |

### Archive Script

```sql
-- Create archive tables
CREATE TABLE user_interactions_archive LIKE user_interactions;
CREATE TABLE search_history_archive LIKE search_history;
CREATE TABLE click_behavior_archive LIKE click_behavior;
CREATE TABLE recommendation_logs_archive LIKE recommendation_logs;

-- Archive old data (run monthly)
INSERT INTO user_interactions_archive
SELECT * FROM user_interactions
WHERE timestamp < DATE_SUB(NOW(), INTERVAL 2 YEAR);

DELETE FROM user_interactions
WHERE timestamp < DATE_SUB(NOW(), INTERVAL 2 YEAR);
```

---

## Monitoring Queries

### Table Sizes

```sql
SELECT 
    TABLE_NAME,
    ROUND(((DATA_LENGTH + INDEX_LENGTH) / 1024 / 1024), 2) AS "Size (MB)",
    TABLE_ROWS
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'your_database'
  AND TABLE_NAME IN (
    'user_interactions',
    'search_history',
    'click_behavior',
    'recommendation_logs',
    'product_categories'
  )
ORDER BY (DATA_LENGTH + INDEX_LENGTH) DESC;
```

### Index Usage

```sql
SELECT 
    TABLE_NAME,
    INDEX_NAME,
    SEQ_IN_INDEX,
    COLUMN_NAME,
    CARDINALITY
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'your_database'
  AND TABLE_NAME IN (
    'user_interactions',
    'search_history',
    'click_behavior',
    'recommendation_logs'
  )
ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX;
```

---

## Best Practices

1. **Always use indexes** on foreign keys and frequently queried columns
2. **Partition large tables** by date for better performance
3. **Archive old data** regularly to maintain performance
4. **Monitor query performance** using EXPLAIN and slow query log
5. **Use connection pooling** to manage database connections
6. **Normalize data** but denormalize for read-heavy queries when needed
7. **Use JSON columns** sparingly (only for flexible schema needs)
8. **Regular maintenance** (ANALYZE, OPTIMIZE) for optimal performance
9. **Set appropriate data types** (use appropriate INT sizes, avoid TEXT when VARCHAR suffices)
10. **Use transactions** for data consistency

---

## Summary

This schema design provides:
- ✅ Comprehensive user behavior tracking
- ✅ Efficient search history storage
- ✅ Detailed click logging with conversion tracking
- ✅ Complete recommendation generation logging
- ✅ Flexible product-category mapping
- ✅ Optimized indexing for common queries
- ✅ Partitioning for scalability
- ✅ Performance optimization strategies
- ✅ Data retention and archiving policies

The schema is production-ready and optimized for high-volume recommendation systems.

