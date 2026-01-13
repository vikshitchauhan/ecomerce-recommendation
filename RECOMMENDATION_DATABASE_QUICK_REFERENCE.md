# Recommendation Database - Quick Reference

## Table Summary

| Table | Purpose | Key Indexes | Partitioning |
|-------|---------|-------------|--------------|
| `user_interactions` | Track all user-product interactions | user_id+timestamp, product_id+timestamp | Monthly |
| `search_history` | Store search queries and clicks | user_id+timestamp, query_normalized | Monthly |
| `click_behavior` | Detailed click tracking | user_id+product_id+timestamp, source_type | Monthly |
| `recommendation_logs` | Log recommendation generation | user_id+timestamp, strategy | Monthly |
| `recommendation_performance` | Track recommendation CTR/conversion | recommendation_log_id+position | Monthly |
| `product_categories` | Product-category mapping | product_id+category_name | None |

## Common Queries

### Get User's Recent Interactions
```sql
SELECT * FROM user_interactions 
WHERE user_id = ? AND timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
ORDER BY timestamp DESC LIMIT 100;
```

### Get Top Searched Keywords
```sql
SELECT query_normalized, COUNT(*) as count 
FROM search_history 
WHERE timestamp >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY query_normalized 
ORDER BY count DESC LIMIT 20;
```

### Get Recommendation CTR
```sql
SELECT 
    strategy,
    COUNT(*) as total,
    SUM(CASE WHEN was_clicked THEN 1 ELSE 0 END) as clicks,
    ROUND(SUM(CASE WHEN was_clicked THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2) as ctr
FROM recommendation_performance rp
JOIN recommendation_logs rl ON rp.recommendation_log_id = rl.id
WHERE rl.timestamp >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY strategy;
```

## Index Checklist

✅ All foreign keys indexed
✅ All timestamp columns indexed (for time-based queries)
✅ Composite indexes on common query patterns
✅ Full-text index on search queries
✅ Unique constraints where needed

## Performance Tips

1. **Always use LIMIT** in queries
2. **Filter by timestamp** to use partition pruning
3. **Use covering indexes** when possible
4. **Monitor slow queries** regularly
5. **Archive old data** monthly
6. **Analyze tables** weekly

## Maintenance Schedule

- **Daily**: ANALYZE TABLE
- **Weekly**: OPTIMIZE TABLE
- **Monthly**: Archive old partitions
- **Quarterly**: Review and optimize indexes

