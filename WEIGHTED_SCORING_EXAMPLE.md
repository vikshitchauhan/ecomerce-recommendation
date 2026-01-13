# Weighted Recommendation Scoring - Example Calculation

## Scenario Setup

### User Profile

**User ID:** 101

**Demographics:**
- **Age:** 28 years old (Age Group: 25-34)
- **Gender:** Female

**Behavior:**
- **Recent Searches (last 30 days):**
  - "laptop" - 10 days ago
  - "iphone" - 5 days ago
  - "phone case" - 2 days ago
  
- **Purchase History:**
  - Electronics: 10 purchases (last purchase: 7 days ago)
  - Clothing: 5 purchases
  - Books: 2 purchases
  - Total: 17 purchases

### Product to Score

**Product:** iPhone 15 Pro
- **Category:** Electronics
- **Mahout CF Raw Score:** 0.85 (from Mahout recommendation engine)
- **Trending:** 100 purchases in last 30 days (max in category: 500)

---

## Signal Extraction

### Step 1: Extract Mahout CF Score

```
mahoutCFScore = normalize(0.85)
              = 0.85 (already normalized)
```

**Result:** 0.85

---

### Step 2: Extract Age Group Score

```
User age: 28 → Age Group: 25-34

Products in age group 25-34:
- 200 total users in age group
- 50 users purchased iPhone 15 Pro

Calculation:
score = log(1 + 50) / log(1 + 200)
     = log(51) / log(201)
     = 3.93 / 5.30
     = 0.74
```

**Result:** 0.74

---

### Step 3: Extract Gender Preference Score

```
Category check: Electronics
Gender-relevant categories: Clothing, Fashion, Accessories, Shoes, Beauty

Electronics NOT in gender-relevant categories
→ Ethical: Don't use gender signal
→ Return 0.0
```

**Result:** 0.0 (ethical filtering applied)

---

### Step 4: Extract Search History Category Score

```
Recent searches:
- "laptop" (10 days ago) → Electronics
- "iphone" (5 days ago) → Electronics  
- "phone case" (2 days ago) → Electronics

Product category: Electronics
Match: YES ✓

Most recent Electronics search: 2 days ago
Recency calculation:
  recencyFactor = 1.0 - (daysSinceSearch / 60)
                = 1.0 - (2 / 60)
                = 1.0 - 0.033
                = 0.967

score = max(0.5, 0.967)
      = 0.967
```

**Result:** 0.967

---

### Step 5: Extract Purchase History Priority Score

```
Purchase history:
- Electronics: 10 purchases
- Clothing: 5 purchases
- Books: 2 purchases
- Total: 17 purchases

Product category: Electronics

Base score = Electronics purchases / Total purchases
           = 10 / 17
           = 0.588

Recent purchase check:
- Last Electronics purchase: 7 days ago (< 90 days)
- Apply 30% boost

Boosted score = 0.588 × 1.3
              = 0.764
              (capped at 1.0)
```

**Result:** 0.764

---

### Step 6: Extract Trending Score

```
Product purchases (last 30 days): 100
Max product purchases (30 days): 500

Raw score = 100 / 500
         = 0.2

Log scaling:
score = log(1 + 0.2 × 10) / log(11)
     = log(3) / log(11)
     = 1.099 / 2.398
     = 0.458
```

**Result:** 0.458

---

## Weighted Formula Application

### Default Weights

| Signal | Weight | Score | Contribution |
|--------|--------|-------|--------------|
| Mahout CF | 40% | 0.85 | 0.340 |
| Search Category | 20% | 0.967 | 0.193 |
| Age Group | 15% | 0.74 | 0.111 |
| Purchase History | 10% | 0.764 | 0.076 |
| Gender Preference | 10% | 0.0 | 0.000 |
| Trending | 5% | 0.458 | 0.023 |
| **TOTAL** | **100%** | | **0.743** |

### Calculation

```
final_score = (0.40 × 0.85)      // Mahout CF
            + (0.20 × 0.967)     // Search Category
            + (0.15 × 0.74)      // Age Group
            + (0.10 × 0.764)     // Purchase History
            + (0.10 × 0.0)       // Gender (filtered out)
            + (0.05 × 0.458)     // Trending

            = 0.340
            + 0.193
            + 0.111
            + 0.076
            + 0.000
            + 0.023

            = 0.743 (74.3%)
```

**Final Score:** 0.743 / 1.0

---

## Interpretation

This product scores **74.3%**, making it a **strong recommendation** because:

✅ **High Mahout CF score (0.85)** - ML model has high confidence  
✅ **Strong search intent (0.967)** - User explicitly searched for similar items  
✅ **Good age group match (0.74)** - Popular with user's demographic  
✅ **Relevant purchase history (0.764)** - User frequently buys Electronics  

**Result:** Recommend this product with high priority.

---

## Example 2: Lower Score Product

### Product: Yoga Mat

**Product Details:**
- Category: Sports
- Mahout CF Score: 0.45
- Trending: 20 purchases / 30 days

### Signal Extraction

1. **Mahout CF:** 0.45 (moderate ML confidence)
2. **Age Group:** 0.35 (some 25-34 users buy yoga mats, but not many)
3. **Gender Preference:** 0.0 (Sports not in gender-relevant categories)
4. **Search Category:** 0.0 (user didn't search for sports/fitness items)
5. **Purchase History:** 0.0 (user never purchased Sports items)
6. **Trending:** 0.20 (low trending score)

### Weighted Calculation

```
final_score = (0.40 × 0.45)
            + (0.20 × 0.0)
            + (0.15 × 0.35)
            + (0.10 × 0.0)
            + (0.10 × 0.0)
            + (0.05 × 0.20)

            = 0.180 + 0.000 + 0.053 + 0.000 + 0.000 + 0.010
            = 0.243 (24.3%)
```

**Final Score:** 0.243 / 1.0

**Interpretation:** Low recommendation score. User has no interest signals (no search, no purchase history in category). Would not recommend unless other products score even lower.

---

## Example 3: Gender-Relevant Category

### Product: Women's Summer Dress

**Product Details:**
- Category: Clothing (gender-relevant)
- Mahout CF Score: 0.60
- Trending: 150 purchases / 30 days

### Signal Extraction

1. **Mahout CF:** 0.60
2. **Age Group:** 0.65
3. **Gender Preference:** 0.80 (strong signal - many female users buy dresses)
4. **Search Category:** 0.50 (user searched "clothing" 20 days ago)
5. **Purchase History:** 0.294 (5/17 purchases in Clothing category)
6. **Trending:** 0.55

### Weighted Calculation

```
final_score = (0.40 × 0.60)      // Mahout CF
            + (0.20 × 0.50)      // Search Category
            + (0.15 × 0.65)      // Age Group
            + (0.10 × 0.80)      // Gender Preference ✓
            + (0.10 × 0.294)     // Purchase History
            + (0.05 × 0.55)      // Trending

            = 0.240 + 0.100 + 0.098 + 0.080 + 0.029 + 0.028
            = 0.575 (57.5%)
```

**Final Score:** 0.575 / 1.0

**Note:** Gender preference signal is used here because Clothing is in gender-relevant categories.

---

## Code Example

```java
@Autowired
private WeightedRecommendationScorer weightedScorer;

// Get weighted recommendations
Long userId = 101L;
List<Product> recommendations = weightedScorer.getWeightedRecommendations(userId, 10);

// Get scoring breakdown for explanation
Long productId = 501L;
Map<String, Object> breakdown = weightedScorer.getScoringBreakdown(userId, productId, 0.85);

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
//   "weights": { ... }
// }
```

---

## Summary

The weighted scoring formula successfully combines:

✅ **Mahout CF (40%)** - Primary ML signal  
✅ **Search History (20%)** - Explicit user intent  
✅ **Age Group (15%)** - Demographic relevance  
✅ **Purchase History (10%)** - Behavioral patterns  
✅ **Gender Preference (10%)** - Ethical category-specific use  
✅ **Trending (5%)** - Fallback for cold-start  

The formula is:
- **Transparent** - Each signal clearly defined
- **Tunable** - Weights can be adjusted
- **Ethical** - Gender only used for appropriate categories
- **Production-ready** - Handles edge cases and sparse data









