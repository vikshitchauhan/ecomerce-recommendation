# Demo-Friendly Real-Time Recommendation System

## 🎯 Overview

This is a **TWO-LAYER** recommendation system designed for **FINAL-YEAR PROJECT DEMOS**:

- **LAYER 1: Real-Time Intent Filtering** (INSTANT) - Changes immediately based on filters
- **LAYER 2: Mahout Personalization** (Background) - Learns over time

## 🚀 Key Features

✅ **INSTANT** recommendation changes (no waiting for Mahout retraining)  
✅ **70-80%** of recommendations match active filters  
✅ **Demo-friendly** logging with clear reasons  
✅ **Filter-based** (category, search, price, brand)  
✅ **Works immediately** during demo  

---

## 📋 Architecture

```
┌─────────────────────────────────────────┐

│   API Request with Filters              │
│   ?category=TOYS&searchKeyword=blocks  │
└──────────────┬──────────────────────────┘
               │
               ▼
┌─────────────────────────────────────────┐
│   LAYER 1: Real-Time Intent Detection  │
│   - Detects current filters             │
│   - Extracts intent (category, keyword) │
│   - Confidence scoring                  │
└──────────────┬──────────────────────────┘
               │
               ▼
┌─────────────────────────────────────────┐
│   LAYER 1: Real-Time Filter Service    │
│   - Filters products by intent          │
│   - Ranks by relevance                  │
│   - Ensures 75% match filters           │
└──────────────┬──────────────────────────┘
               │
               ▼
┌─────────────────────────────────────────┐
│   LAYER 2: Mahout (if no filters)     │
│   - Background learning                 │
│   - Used for ranking only               │
└──────────────┬──────────────────────────┘
               │
               ▼
┌─────────────────────────────────────────┐
│   Final Recommendations                 │
│   + Reason metadata                     │
└─────────────────────────────────────────┘
```

---

## 🔧 Configuration

### application.properties

```properties
# Enable demo mode
recommendation.demo.mode=true

# Percentage of recommendations matching filters (70-80% recommended)
recommendation.realtime.filter-match-percentage=75
```

---

## 📡 API Endpoint

### Get Recommendations with Filters

```http
GET /api/recommendations/{userId}?limit=10&category=TOYS&searchKeyword=blocks&minPrice=10&maxPrice=100&brand=Nike
```

#### Query Parameters

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `userId` | Long | Yes | User ID (path parameter) |
| `limit` | Integer | No | Number of recommendations (default: 10, max: 50) |
| `category` | String | No | Filter by category (e.g., "TOYS", "Electronics") |
| `searchKeyword` | String | No | Search keyword |
| `minPrice` | Double | No | Minimum price |
| `maxPrice` | Double | No | Maximum price |
| `brand` | String | No | Brand filter |

#### Response Format

```json
{
  "products": [
    {
      "id": 5,
      "name": "Building Blocks",
      "category": "TOYS",
      "price": 34.99,
      "description": "...",
      "stock": 50
    }
  ],
  "count": 6,
  "userId": 1,
  "strategy": "REAL_TIME_FILTER",
  "isColdStart": false,
  "timestamp": 1705312800000,
  "reason": "Recommended because you filtered category: TOYS and searched for: \"blocks\""
}
```

#### Response Fields

| Field | Type | Description |
|-------|------|-------------|
| `products` | Array[Product] | Ranked list of recommended products |
| `count` | Integer | Number of recommendations |
| `userId` | Long | User ID |
| `strategy` | String | Strategy used: `REAL_TIME_FILTER`, `PERSONALIZED_MAHOUT`, or `COLD_START` |
| `isColdStart` | Boolean | Whether user is in cold-start state |
| `timestamp` | Long | Timestamp when generated |
| `reason` | String | **Human-readable reason for demo** |

---

## 🎬 Demo Steps (Postman)

### Step 1: Get Recommendations Without Filters

```http
GET http://localhost:8080/api/recommendations/1?limit=6
```

**Expected:** General recommendations (Mahout or cold-start)

---

### Step 2: Filter by Category (INSTANT CHANGE)

```http
GET http://localhost:8080/api/recommendations/1?limit=6&category=TOYS
```

**Expected:**
- ✅ **75% of products** are in TOYS category
- ✅ Response includes: `"reason": "Recommended because you filtered category: TOYS"`
- ✅ Strategy: `"REAL_TIME_FILTER"`

**Check Logs:**
```
🎯 DETECTED USER INTENT: Recommended because you filtered category: TOYS
🚀 REAL-TIME FILTER: Applying intent-based filtering
   Intent: Recommended because you filtered category: TOYS
   Confidence: 40%
✅ REAL-TIME FILTER: Returning 6 recommendations (75% match intent)
```

---

### Step 3: Add Search Keyword (INSTANT CHANGE)

```http
GET http://localhost:8080/api/recommendations/1?limit=6&category=TOYS&searchKeyword=blocks
```

**Expected:**
- ✅ Products contain "blocks" in name/description
- ✅ Response includes: `"reason": "Recommended because you filtered category: TOYS and searched for: \"blocks\""`
- ✅ **INSTANT** change (no delay)

**Check Logs:**
```
🎯 DETECTED USER INTENT: Recommended because you filtered category: TOYS and searched for: "blocks"
🚀 REAL-TIME FILTER: Applying intent-based filtering
   Intent: Recommended because you filtered category: TOYS and searched for: "blocks"
   Confidence: 70%
✅ REAL-TIME FILTER: Returning 6 recommendations (75% match intent)
```

---

### Step 4: Add Price Filter (INSTANT CHANGE)

```http
GET http://localhost:8080/api/recommendations/1?limit=6&category=TOYS&minPrice=20&maxPrice=50
```

**Expected:**
- ✅ All products priced between $20-$50
- ✅ Response includes price filter in reason
- ✅ **INSTANT** change

---

### Step 5: Change Category (INSTANT CHANGE)

```http
GET http://localhost:8080/api/recommendations/1?limit=6&category=Electronics
```

**Expected:**
- ✅ **75% of products** are Electronics
- ✅ **INSTANT** change from TOYS to Electronics
- ✅ Clear reason in response

---

## 📊 Expected Log Output

### When Filter is Applied:

```
=== RECOMMENDATION PIPELINE START ===
User ID: 1, Limit: 6, Demo Mode: true
🎯 DEMO MODE: Set filters - category=TOYS, keyword=blocks, price=null-null, brand=null
🎯 DETECTED USER INTENT: Recommended because you filtered category: TOYS and searched for: "blocks"
   Intent details: category=TOYS, keyword=blocks, price=null-null, brand=null, confidence=70%
🚀 REAL-TIME FILTER: Applying intent-based filtering
   Intent: Recommended because you filtered category: TOYS and searched for: "blocks"
   Confidence: 70%
✅ REAL-TIME FILTER: Returning 6 recommendations (75% match intent)
   Product IDs: [5, 12, 18, 23, 29, 35]
🎯 REAL-TIME FILTER: 6 products returned (INSTANT)
=== RECOMMENDATION PIPELINE END: 6 products (REAL_TIME_FILTER) ===
```

### When No Filter (Falls Back to Mahout):

```
=== RECOMMENDATION PIPELINE START ===
User ID: 1, Limit: 6, Demo Mode: true
Real-time filter returned empty, falling back to Mahout
Cold-start check: isColdStart=false
User 1 has history, using personalized recommendations with Mahout
=== RECOMMENDATION PIPELINE END: 6 products returned (PERSONALIZED_MAHOUT) ===
```

---

## 🧪 Testing Scenarios

### Scenario 1: Category Filter Demo

1. **Initial State:** `GET /api/recommendations/1?limit=6`
   - Shows general recommendations

2. **Apply TOYS Filter:** `GET /api/recommendations/1?limit=6&category=TOYS`
   - ✅ **INSTANT** change to TOYS products
   - ✅ 75% match TOYS category
   - ✅ Reason: "Recommended because you filtered category: TOYS"

3. **Change to Electronics:** `GET /api/recommendations/1?limit=6&category=Electronics`
   - ✅ **INSTANT** change to Electronics
   - ✅ Clear visual difference

### Scenario 2: Search + Category Demo

1. **Search for "toys":** `GET /api/recommendations/1?limit=6&searchKeyword=toys`
   - ✅ Products contain "toys" keyword

2. **Add Category Filter:** `GET /api/recommendations/1?limit=6&category=TOYS&searchKeyword=blocks`
   - ✅ Products in TOYS category AND contain "blocks"
   - ✅ **INSTANT** refinement

### Scenario 3: Price Range Demo

1. **Low Price:** `GET /api/recommendations/1?limit=6&minPrice=0&maxPrice=30`
   - ✅ All products under $30

2. **High Price:** `GET /api/recommendations/1?limit=6&minPrice=100&maxPrice=1000`
   - ✅ All products $100-$1000
   - ✅ **INSTANT** change

---

## 🔍 How It Works

### Intent Detection Priority:

1. **Request Filters** (Highest Priority - 40-100% confidence)
   - Category filter
   - Search keyword
   - Price range
   - Brand filter

2. **Recent Search** (25% confidence)
   - Last 5 minutes

3. **Recent Cart Item** (20% confidence)
   - Most recently added item's category

4. **Demographics** (10% confidence)
   - Age/gender-based suggestion

### Filtering Logic:

1. **Filter Products:**
   - Match category (if specified)
   - Match search keyword in name/description
   - Match price range
   - Match brand

2. **Rank Products:**
   - Category match: +100 points
   - Keyword in name: +50 points
   - Keyword in description: +20 points
   - Price range match: +20-30 points
   - Brand match: +30 points
   - Popularity boost: +price/100

3. **Ensure Match Percentage:**
   - 75% of results must match active filters
   - Remaining 25% filled with other products

---

## 📝 Code Structure

### Services Created:

1. **RealTimeIntentDetectionService**
   - Detects user intent from filters/search/cart
   - Builds confidence scores
   - Generates human-readable reasons

2. **RealTimeFilterRecommendationService**
   - Filters products by intent
   - Ranks by relevance
   - Ensures filter match percentage

### Integration Points:

1. **RecommendationOrchestratorService**
   - Checks real-time filter service FIRST
   - Falls back to Mahout if no filters

2. **RecommendationController**
   - Accepts filter query parameters
   - Sets request context
   - Returns reason in response

3. **RecommendationResponse**
   - Added `reason` field for demo display

---

## ✅ Verification Checklist

- [ ] Demo mode enabled: `recommendation.demo.mode=true`
- [ ] Filter match percentage set: `recommendation.realtime.filter-match-percentage=75`
- [ ] Category filter works: `?category=TOYS` → 75% TOYS products
- [ ] Search keyword works: `?searchKeyword=blocks` → products contain "blocks"
- [ ] Price filter works: `?minPrice=10&maxPrice=50` → all products in range
- [ ] Combined filters work: `?category=TOYS&searchKeyword=blocks`
- [ ] Response includes `reason` field
- [ ] Logs show `🎯 DETECTED USER INTENT` and `🚀 REAL-TIME FILTER`
- [ ] Strategy shows `REAL_TIME_FILTER` when filters applied
- [ ] **INSTANT** change (no delay, no Mahout wait)

---

## 🎓 Demo Presentation Tips

1. **Start with no filters** - Show general recommendations
2. **Apply category filter** - Show **INSTANT** change to filtered category
3. **Add search keyword** - Show **INSTANT** refinement
4. **Change category** - Show **INSTANT** switch
5. **Point out logs** - Show clear intent detection and filtering
6. **Show response reason** - Highlight human-readable explanation

---

## 🐛 Troubleshooting

### Issue: Recommendations not changing

**Check:**
1. Demo mode enabled? (`recommendation.demo.mode=true`)
2. Filters passed correctly? (check query parameters)
3. Logs show intent detection? (look for `🎯 DETECTED USER INTENT`)

**Solution:**
- Verify filters are in query string
- Check logs for intent detection
- Ensure RealTimeFilterRecommendationService is autowired

### Issue: Not enough matching products

**Check:**
1. Do products exist in that category?
2. Are products in stock?

**Solution:**
- Add more products to database
- Check product categories match filter values

### Issue: Reason field is null

**Check:**
1. Is intent detection working? (check logs)
2. Is reason being set in response?

**Solution:**
- Verify `getRecommendationReason()` is called
- Check intent detection service is working

---

## 📚 Summary

This system provides **INSTANT, DEMO-FRIENDLY** recommendations that:

✅ Change **immediately** based on filters  
✅ Show **clear reasons** in response  
✅ Log **everything** for demo visibility  
✅ Ensure **75% match** active filters  
✅ Work **without Mahout** retraining  

Perfect for final-year project demos! 🎓
