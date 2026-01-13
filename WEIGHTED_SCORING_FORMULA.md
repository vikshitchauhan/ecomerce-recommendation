# Weighted Recommendation Scoring Formula

## Overview

This document describes the weighted scoring formula that combines Mahout Collaborative Filtering with business logic signals for e-commerce recommendations.

---

## Scoring Formula

### Final Score Calculation

```
final_score = (w1 × mahoutCF) 
            + (w2 × ageGroup) 
            + (w3 × genderPreference) 
            + (w4 × searchCategory) 
            + (w5 × purchaseHistory) 
            + (w6 × trending)
```

Where:
- All signals are normalized to **0.0 to 1.0** range
- All weights sum to **1.0**
- Final score is normalized to **0.0 to 1.0**

---

## Default Weights

| Signal | Weight | Rationale |
|--------|--------|-----------|
| **Mahout CF** | 40% | Primary ML signal, proven collaborative filtering |
| **Search History Category** | 20% | Strong intent signal (user explicitly searched) |
| **Age Group** | 15% | Demographic relevance |
| **Purchase History Priority** | 10% | Repeat purchase patterns |
| **Gender Preference** | 10% | Category-specific (ethical use only) |
| **Trending Products** | 5% | Fallback for cold-start/sparse data |
| **Total** | **100%** | |

---

## Signal Extraction

### 1. Mahout CF Score (0.0 to 1.0)

**Source:** Apache Mahout Collaborative Filtering engine

**Normalization:**
```java
mahoutCFScore = normalize(mahoutRawScore)
// Typically Mahout returns 0.0-1.0, ensure it's in this range
```

**Weight:** 40% (highest - primary signal)

---

### 2. Age Group Score (0.0 to 1.0)

**Logic:** Products popular with user's age group get higher scores

**Calculation:**
```
1. Determine user's age group (e.g., 25-34)
2. Find products purchased by users in same age group
3. Count purchases of target product by age group
4. Normalize using log scaling:
   score = log(1 + purchaseCount) / log(1 + ageGroupSize)
```

**Age Groups:**
- Under 18
- 18-24
- 25-34
- 35-44
- 45-54
- 55-64
- 65+

**Weight:** 15%

**Example:**
- User age: 28 (age group: 25-34)
- Product X purchased by 50 users in age group 25-34
- Age group has 200 users total
- Score = log(1 + 50) / log(1 + 200) = 0.78

---

### 3. Gender Preference Score (0.0 to 1.0)

**Ethical Use:** Only applied to non-sensitive categories:
- Clothing, Fashion, Accessories, Shoes, Beauty
- **NOT used for:** Health, Insurance, Financial products

**Logic:** Products in relevant categories get boost if popular with user's gender

**Calculation:**
```
IF product.category NOT IN genderRelevantCategories:
    return 0.0

1. Find products in same category purchased by same gender users
2. Count purchases of target product
3. Normalize: score = log(1 + purchaseCount) / log(1 + genderGroupSize)
```

**Weight:** 10% (lower weight to avoid bias)

**Example:**
- User: Female
- Product: Women's Shirt (category: Clothing)
- 30 female users purchased this shirt
- 150 female users total in Clothing category
- Score = log(1 + 30) / log(1 + 150) = 0.72

---

### 4. Search History Category Score (0.0 to 1.0)

**Logic:** Products in categories user has searched get higher scores

**Calculation:**
```
1. Extract categories from recent searches (last 30 days)
2. Check if product.category IN searchedCategories
3. IF match:
   - Base score = 0.5 (minimum for match)
   - Apply recency boost: 1.0 - (daysSinceSearch / 60)
   - Final score = max(0.5, recencyFactor)
4. ELSE: score = 0.0
```

**Recency Boost:**
- Searched today: 1.0
- Searched 15 days ago: 0.75
- Searched 30 days ago: 0.5

**Weight:** 20% (high weight - explicit user intent)

**Example:**
- User searched "laptop" 5 days ago
- Product: MacBook Pro (category: Electronics)
- Electronics in searched categories: YES
- Days since search: 5
- Recency factor: 1.0 - (5/60) = 0.917
- Score: max(0.5, 0.917) = 0.917

---

### 5. Purchase History Priority Score (0.0 to 1.0)

**Logic:** Products in categories user frequently purchases get higher scores

**Calculation:**
```
1. Count purchases by category from user's history
2. IF product.category in purchase history:
   score = categoryPurchaseCount / totalPurchases
3. IF recent purchase (last 90 days) in category:
   score = score × 1.3 (30% boost, capped at 1.0)
```

**Weight:** 10%

**Example:**
- User's purchase history:
  - Electronics: 10 purchases
  - Clothing: 5 purchases
  - Books: 2 purchases
  - Total: 17 purchases
- Product: iPhone (category: Electronics)
- Base score: 10/17 = 0.588
- Recent Electronics purchase: YES
- Boosted score: 0.588 × 1.3 = 0.764

---

### 6. Trending Score (0.0 to 1.0)

**Logic:** Fallback signal for popular/trending products

**Calculation:**
```
1. Count purchases of product in last 30 days
2. Find max purchases across all products
3. Normalize: score = purchaseCount / maxCount
4. Apply log scaling to prevent dominance:
   score = log(1 + score × 10) / log(11)
```

**Weight:** 5% (lowest - fallback only)

**Example:**
- Product purchases (30 days): 100
- Max product purchases: 500
- Raw score: 100/500 = 0.2
- Log-scaled: log(1 + 0.2×10) / log(11) = 0.48

---

## Complete Example Calculation

### Scenario

**User Profile:**
- Age: 28 (age group: 25-34)
- Gender: Female
- Recent searches: "laptop", "phone" (Electronics)
- Purchase history: 10 Electronics, 5 Clothing
- Recent Electronics purchase: YES

**Product:** iPhone 15 Pro (category: Electronics)

**Signal Extraction:**

1. **Mahout CF Score:** 0.85
   - Mahout recommends this product with high confidence

2. **Age Group Score:** 0.78
   - 50 users in age group 25-34 purchased this
   - Out of 200 users in age group

3. **Gender Preference Score:** 0.0
   - Electronics not in gender-relevant categories
   - Ethical: Not used for this category

4. **Search History Category Score:** 0.917
   - User searched "phone" 5 days ago
   - Product is in Electronics category
   - Recency boost applied

5. **Purchase History Priority Score:** 0.764
   - 10/17 purchases in Electronics
   - Recent purchase boost: ×1.3

6. **Trending Score:** 0.48
   - Product is trending (100 purchases/30 days)
   - Log-scaled normalization

### Weighted Calculation

```
final_score = (0.40 × 0.85)      // Mahout CF
            + (0.15 × 0.78)      // Age Group
            + (0.10 × 0.0)       // Gender (not applicable)
            + (0.20 × 0.917)     // Search Category
            + (0.10 × 0.764)     // Purchase History
            + (0.05 × 0.48)      // Trending

            = 0.340              // Mahout CF
            + 0.117              // Age Group
            + 0.000              // Gender
            + 0.183              // Search Category
            + 0.076              // Purchase History
            + 0.024              // Trending

            = 0.740 (74.0%)
```

**Result:** This product scores **0.74** out of 1.0, making it a strong recommendation candidate.

---

## Ethical Considerations

### Gender Preference Signal

**When to Use:**
- ✅ Clothing, Fashion, Accessories
- ✅ Beauty products
- ✅ Gender-specific items

**When NOT to Use:**
- ❌ Electronics, Books, Home goods
- ❌ Health products
- ❌ Financial services
- ❌ Any sensitive categories

**Implementation:**
```java
if (!GENDER_RELEVANT_CATEGORIES.contains(product.getCategory())) {
    return 0.0; // Don't use gender signal
}
```

---

## Weight Tuning

### Recommended Adjustments

**For More Personalized Recommendations:**
- Increase Mahout CF weight: 0.40 → 0.50
- Increase Purchase History: 0.10 → 0.15
- Decrease Trending: 0.05 → 0.02

**For More Diverse Recommendations:**
- Increase Trending weight: 0.05 → 0.10
- Increase Search Category: 0.20 → 0.25
- Decrease Mahout CF: 0.40 → 0.30

**For E-commerce Focus:**
- Increase Search Category: 0.20 → 0.25 (intent matters)
- Increase Purchase History: 0.10 → 0.15 (repeat purchases)
- Keep Mahout CF: 0.40 (proven ML signal)

---

## Implementation in Java

See:
- `WeightedRecommendationScorer` - Main scoring service
- `SignalExtractor` - Signal extraction logic
- `RecommendationScoringWeights` - Weight configuration
- `RecommendationSignal` - Signal data structure









