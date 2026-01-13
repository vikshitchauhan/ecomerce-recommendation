# Mahout DataModel Data Format Examples

## CSV Format Specification

Mahout expects CSV files with the format: `userId,itemId,preference`

### Basic Format
```csv
userId,itemId,preference
1,1,8.5000
1,2,2.3400
1,3,10.0000
2,1,1.5000
2,4,5.2000
```

---

## Example 1: Single User Interactions

### Raw Database Data
```
User ID: 101
Interactions:
  - Product 501: PURCHASE (2024-01-10)
  - Product 502: VIEW (2024-01-05)
  - Product 502: CART_ADD (2024-01-07)
  - Product 503: VIEW (2024-01-01) [45 days ago]
  - Product 504: RATING 4/5 (2024-01-08)
```

### Conversion Process

**Step 1: Convert Individual Interactions**
```
Product 501, PURCHASE (10 days ago):
  base_weight = 10.0
  temporal_decay = 1.0 (recent)
  preference = 10.0 × 1.0 = 10.0

Product 502, VIEW (5 days ago):
  base_weight = 1.0
  temporal_decay = 1.0
  preference = 1.0

Product 502, CART_ADD (7 days ago):
  base_weight = 5.0
  temporal_decay = 1.0
  preference = 5.0

Product 503, VIEW (45 days ago):
  base_weight = 1.0
  temporal_decay = exp(-0.01 × (45-30)) = 0.86
  preference = 1.0 × 0.86 = 0.86

Product 504, RATING 4/5 (8 days ago):
  base_weight = 8.0
  rating_scale = 4/5 = 0.8
  temporal_decay = 1.0
  preference = 8.0 × 0.8 × 1.0 = 6.4
```

**Step 2: Aggregate Multiple Interactions for Same Product**
```
Product 502 (VIEW + CART_ADD):
  interactions = [1.0, 5.0]
  average = (1.0 + 5.0) / 2 = 3.0
  frequency_multiplier = log(1 + 2) = 1.099
  aggregated = 3.0 × 1.099 = 3.297
```

**Step 3: Map to Mahout IDs**
```
DB IDs → Mahout IDs:
  User 101 → 1
  Product 501 → 1
  Product 502 → 2
  Product 503 → 3
  Product 504 → 4
```

**Final Mahout CSV**
```csv
1,1,10.0000    # User 101 → Product 501 (single purchase)
1,2,3.2970     # User 101 → Product 502 (aggregated: view + cart)
1,3,0.8600     # User 101 → Product 503 (single view, decayed)
1,4,6.4000     # User 101 → Product 504 (rating 4/5)
```

---

## Example 2: Multiple Users, Complex Interactions

### Raw Database Data
```
User 101:
  - Product 201: PURCHASE × 2 (different dates)
  - Product 202: VIEW × 5, CART_ADD × 1
  - Product 203: RATING 5/5

User 102:
  - Product 201: VIEW × 3
  - Product 202: PURCHASE × 1
  - Product 204: CART_ADD × 2
```

### Conversion with Aggregation

**User 101, Product 201 (2 purchases):**
```
Purchases: [10.0, 9.8] (one recent, one slightly older)
Average: 9.9
Frequency: log(1 + 2) = 1.099
Aggregated: 9.9 × 1.099 = 10.88 → capped at 10.0
Result: 10.0
```

**User 101, Product 202 (5 views + 1 cart add):**
```
Individual scores:
  Views: [1.0, 1.0, 0.99, 0.98, 0.95]
  Cart: [5.0]
  Average: (1.0×5 + 5.0) / 6 = 1.67
  Frequency: log(1 + 6) = 1.946
  Diversity bonus: 1.0 + (2-1)×0.1 = 1.1 (multiple types)
  Aggregated: 1.67 × 1.946 × 1.1 = 3.57
```

**User 102, Product 204 (2 cart adds):**
```
Both recent: [5.0, 5.0]
Average: 5.0
Frequency: log(1 + 2) = 1.099
Aggregated: 5.0 × 1.099 = 5.495
```

**Mahout CSV Output**
```csv
# User 101
1,1,10.0000    # Product 201 (2 purchases)
1,2,3.5700     # Product 202 (5 views + 1 cart)
1,3,8.0000     # Product 203 (rating 5/5 = 8.0)

# User 102
2,1,1.0300     # Product 201 (3 views, aggregated)
2,2,10.0000    # Product 202 (1 purchase)
2,4,5.4950     # Product 204 (2 cart adds)
```

---

## Example 3: Time-Based Decay

### Scenario: Same action at different times

```
User 103 interactions with Product 305:
  - VIEW today (0 days)
  - VIEW 15 days ago
  - VIEW 35 days ago (decay starts)
  - VIEW 60 days ago (more decay)
  - VIEW 100 days ago (heavy decay)
```

### Decay Calculation
```java
decay(0 days)   = 1.0
decay(15 days)  = 1.0
decay(35 days)  = exp(-0.01 × (35-30)) = 0.951
decay(60 days)  = exp(-0.01 × (60-30)) = 0.741
decay(100 days) = exp(-0.01 × (100-30)) = 0.497
```

### Preference Scores
```
Preference scores:
  1.0 × 1.0 = 1.0
  1.0 × 1.0 = 1.0
  1.0 × 0.951 = 0.951
  1.0 × 0.741 = 0.741
  1.0 × 0.497 = 0.497

Average: (1.0 + 1.0 + 0.951 + 0.741 + 0.497) / 5 = 0.838
Frequency: log(1 + 5) = 1.792
Aggregated: 0.838 × 1.792 = 1.502
```

**CSV Entry**
```csv
3,5,1.5020
```

---

## Example 4: Rating Conversion

### Ratings with Base Weight

```
Product 401: RATING 5/5 → preference = 8.0 × (5/5) = 8.0
Product 402: RATING 4/5 → preference = 8.0 × (4/5) = 6.4
Product 403: RATING 3/5 → preference = 8.0 × (3/5) = 4.8
Product 404: RATING 2/5 → preference = 8.0 × (2/5) = 3.2
Product 405: RATING 1/5 → preference = 8.0 × (1/5) = 1.6
```

**CSV**
```csv
4,1,8.0000
4,2,6.4000
4,3,4.8000
4,4,3.2000
4,5,1.6000
```

---

## Complete Example File

```csv
# Mahout DataModel - Implicit Feedback
# Format: userId,itemId,preference
# Generated: 2024-01-15T10:30:00
# 
# User 101 interactions
1,1,10.0000
1,2,3.2970
1,3,0.8600
1,4,6.4000
#
# User 102 interactions
2,1,1.0300
2,2,10.0000
2,4,5.4950
#
# User 103 interactions
3,5,1.5020
#
# User 104 interactions
4,1,8.0000
4,2,6.4000
4,3,4.8000
```

---

## ID Mapping Example

### Database IDs → Mahout IDs

**User Mappings:**
```
DB User ID | Mahout User ID
-----------|----------------
101        | 1
102        | 2
103        | 3
104        | 4
```

**Product Mappings:**
```
DB Product ID | Mahout Item ID
--------------|----------------
201           | 1
202           | 2
203           | 3
204           | 4
205           | 5
301           | 6
401           | 1
402           | 2
403           | 3
```

**Note:** Mahout uses sequential 1-based IDs. The mapping ensures Mahout's requirements are met while preserving original database IDs.

---

## Preference Score Range

All preference scores are normalized to range: **0.1 to 10.0**

- **Minimum:** 0.1 (prevents zero values that Mahout might ignore)
- **Maximum:** 10.0 (cap prevents outliers)
- **Typical values:**
  - Purchase: 8.0 - 10.0
  - Rating 5/5: 8.0
  - Rating 4/5: 6.4
  - Cart add: 4.0 - 5.5
  - View: 0.8 - 1.5 (with aggregation)

---

## Summary

The Mahout CSV format is simple but powerful:

1. **One row per user-product pair** (aggregated from multiple interactions)
2. **Sequential IDs** (Mahout requirement)
3. **Preference scores** (0.1-10.0 range, weighted by action type, frequency, and recency)
4. **Comments allowed** (lines starting with # are ignored)

This format enables Mahout to build effective recommendation models from implicit user feedback.









