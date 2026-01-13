# Recommendation Pipeline Fixes - Complete Guide

## Issues Fixed

### 1. ✅ Cart Additions Now Record Interactions
**Problem**: Adding items to cart didn't create UserInteraction records, so Mahout couldn't learn from cart behavior.

**Fix**: Updated `CartService.addToCart()` to record `CART_ADD` interactions.

**Files Changed**:
- `src/main/java/com/example/Ecommerce/service/CartService.java`

### 2. ✅ Search Queries Now Recorded
**Problem**: Frontend search didn't call the search history API, so search keywords weren't captured.

**Fix**: Updated `products.js` to record search queries via `/api/search-history/record`.

**Files Changed**:
- `src/main/resources/static/js/products.js`

### 3. ✅ Mahout Refresh on Cart Additions
**Problem**: Only PURCHASE and RATING triggered Mahout refresh. Cart additions were ignored.

**Fix**: Updated `InteractionEventListener` and `UserInteractionService` to trigger refresh on `CART_ADD`.

**Files Changed**:
- `src/main/java/com/example/Ecommerce/service/InteractionEventListener.java`
- `src/main/java/com/example/Ecommerce/service/UserInteractionService.java`

### 4. ✅ Search Behavior Service Integrated
**Problem**: `SearchBehaviorRecommendationService` existed but wasn't used in the orchestrator.

**Fix**: Integrated it as Priority 1 in `RecommendationOrchestratorService.getPersonalizedRecommendations()`.

**Files Changed**:
- `src/main/java/com/example/Ecommerce/service/recommendation/RecommendationOrchestratorService.java`

### 5. ✅ Cold-Start Check Includes Cart Items
**Problem**: Cold-start check only counted PURCHASE/RATING, not CART_ADD.

**Fix**: Updated `ColdStartRecommendationService.isColdStartUser()` to include CART_ADD interactions.

**Files Changed**:
- `src/main/java/com/example/Ecommerce/service/ColdStartRecommendationService.java`

### 6. ✅ Comprehensive Logging Added
**Problem**: No visibility into recommendation pipeline flow.

**Fix**: Added detailed logging at each step of the recommendation process.

**Files Changed**:
- `src/main/java/com/example/Ecommerce/service/recommendation/RecommendationOrchestratorService.java`
- `src/main/java/com/example/Ecommerce/service/ColdStartRecommendationService.java`

---

## Verification Steps

### Step 1: Verify Cart Additions Record Interactions

**Using Postman:**
```http
POST http://localhost:8080/api/cart/add
Content-Type: application/json

{
  "userId": 1,
  "productId": 5,
  "quantity": 1
}
```

**Check Database:**
```sql
SELECT * FROM user_interactions 
WHERE user_id = 1 AND interaction_type = 'CART_ADD' 
ORDER BY id DESC LIMIT 5;
```

**Expected**: Should see CART_ADD records for products added to cart.

---

### Step 2: Verify Search Queries Recorded

**Using Browser Console:**
1. Go to `products.html`
2. Login as a user
3. Search for "toys" in the search box
4. Check browser console for: `"Recorded search query: toys"`

**Check Database:**
```sql
SELECT * FROM search_history 
WHERE user_id = 1 
ORDER BY timestamp DESC LIMIT 5;
```

**Expected**: Should see search_history records with query = "toys".

---

### Step 3: Verify Mahout Refresh Triggered

**Check Application Logs:**
After adding item to cart, look for:
```
INFO  - Published interaction event for Mahout refresh: type=CART_ADD, userId=1, productId=5
INFO  - Significant interaction detected (CART_ADD), triggering Mahout refresh
INFO  - Force refresh of DataModel requested
INFO  - Building new Mahout DataModel...
```

**Expected**: Should see Mahout refresh triggered within 5 minutes of cart addition.

---

### Step 4: Verify Recommendations Change After Cart Addition

**Before Cart Addition:**
```http
GET http://localhost:8080/api/recommendations/1?limit=10
```

**After Adding "Building Blocks" to Cart:**
1. Add product to cart via frontend or Postman
2. Wait 5-10 seconds (for Mahout refresh)
3. Call recommendations API again

**Check Logs:**
```
=== RECOMMENDATION PIPELINE START ===
User ID: 1, Limit: 10
Cold-start check: isColdStart=false
User 1 has history, using personalized recommendations with Mahout
Attempting SearchBehaviorRecommendationService for user 1
✓ SearchBehavior service returned 10 recommendations for user 1
=== RECOMMENDATION PIPELINE END: 10 products returned (PERSONALIZED) ===
```

**Expected**: Recommendations should include products similar to "Building Blocks" (toys category).

---

### Step 5: Verify Search Keywords Influence Recommendations

**Test Flow:**
1. User searches for "toys" → recorded in search_history
2. User adds "Building Blocks" to cart → CART_ADD interaction recorded
3. Get recommendations

**Check Logs:**
```
INFO  - Extracted keywords: [toys, building, blocks]
INFO  - Category scores: {Toys=0.85, ...}
INFO  - Calculating combined score for product 5 (Building Blocks)
INFO  - Final score: 0.72 (Mahout: 0.4, Keyword: 0.2, Category: 0.12)
```

**Expected**: Products in "Toys" category should have boosted scores.

---

### Step 6: Verify Age/Gender Personalization

**Test with User (age=86, gender=FEMALE):**
```http
GET http://localhost:8080/api/recommendations/1?limit=10
```

**Check Logs:**
```
INFO  - User 1 demographics: age=86, ageGroup=AGE_56_PLUS, gender=FEMALE
INFO  - Age group AGE_56_PLUS (56-999): 15.0% boost for Home
INFO  - Gender preference: 10.0% boost for Clothing
```

**Expected**: Products in Home and Clothing categories should be boosted for 86-year-old female.

---

## SQL Verification Queries

### Check All User Interactions
```sql
SELECT 
    ui.id,
    ui.user_id,
    u.name as user_name,
    p.name as product_name,
    ui.interaction_type,
    ui.rating,
    ui.created_at
FROM user_interactions ui
JOIN users u ON ui.user_id = u.id
JOIN products p ON ui.product_id = p.id
WHERE ui.user_id = 1
ORDER BY ui.created_at DESC;
```

### Check Search History
```sql
SELECT 
    sh.id,
    sh.user_id,
    u.name as user_name,
    sh.query,
    p.name as clicked_product,
    sh.timestamp
FROM search_history sh
JOIN users u ON sh.user_id = u.id
LEFT JOIN products p ON sh.clicked_product_id = p.id
WHERE sh.user_id = 1
ORDER BY sh.timestamp DESC;
```

### Check Cold-Start Status
```sql
-- Count significant interactions
SELECT 
    u.id,
    u.name,
    u.age,
    u.gender,
    COUNT(CASE WHEN ui.interaction_type IN ('CART_ADD', 'PURCHASE', 'RATING') THEN 1 END) as interaction_count,
    CASE 
        WHEN COUNT(CASE WHEN ui.interaction_type IN ('CART_ADD', 'PURCHASE', 'RATING') THEN 1 END) < 3 
        THEN 'COLD_START' 
        ELSE 'PERSONALIZED' 
    END as status
FROM users u
LEFT JOIN user_interactions ui ON u.id = ui.user_id
WHERE u.id = 1
GROUP BY u.id, u.name, u.age, u.gender;
```

### Check Mahout Data Model Stats
```sql
-- Count total interactions in Mahout model
SELECT 
    interaction_type,
    COUNT(*) as count
FROM user_interactions
WHERE interaction_type IN ('PURCHASE', 'RATING', 'CART_ADD')
GROUP BY interaction_type;
```

---

## Frontend Testing Guide

### Test Cart Addition → Recommendations Update

1. **Login** as user (age=86, gender=FEMALE)
2. **Go to products page**
3. **Add "Building Blocks" to cart**
4. **Go to homepage**
5. **Check recommendations section**

**Expected Behavior:**
- Recommendations should refresh automatically after 1 second
- Should see products related to "Building Blocks" (toys category)
- Logs should show: `Recorded CART_ADD interaction: userId=1, productId=X`

### Test Search → Recommendations Update

1. **Login** as user
2. **Go to products page**
3. **Search for "toys"**
4. **Check browser console** for: `"Recorded search query: toys"`
5. **Go to homepage**
6. **Check recommendations**

**Expected Behavior:**
- Recommendations should include toy products
- Logs should show keyword matching and category boosts

---

## Common Issues & Solutions

### Issue: Recommendations Still Not Changing

**Check:**
1. Are interactions being recorded? (SQL query above)
2. Is Mahout refresh happening? (Check logs for "Building new Mahout DataModel")
3. Is user in cold-start? (SQL query above - should be false after 3+ interactions)

**Solution:**
- Wait 5 minutes after cart addition (Mahout refresh throttled)
- Or manually trigger refresh via API (if available)

### Issue: Search Keywords Not Affecting Recommendations

**Check:**
1. Is search_history table populated? (SQL query above)
2. Is SearchBehaviorRecommendationService being used? (Check logs)

**Solution:**
- Ensure user has at least 3 interactions (CART_ADD/PURCHASE/RATING)
- Check that SearchBehaviorRecommendationService is autowired (not null)

### Issue: Age/Gender Not Affecting Recommendations

**Check:**
1. Does user have age/gender set? (SQL: `SELECT age, gender FROM users WHERE id = 1`)
2. Is PersonalizedRecommendationService being used? (Check logs)

**Solution:**
- Ensure user registered with age/gender
- Check logs for: `"User X demographics: age=86, ageGroup=AGE_56_PLUS, gender=FEMALE"`

---

## Postman Test Collection

### 1. Register User with Age/Gender
```http
POST http://localhost:8080/api/users/register
Content-Type: application/json

{
  "name": "Test User",
  "email": "test@example.com",
  "password": "password123",
  "age": 86,
  "gender": "FEMALE"
}
```

### 2. Search for "toys"
```http
POST http://localhost:8080/api/search-history/record
Content-Type: application/json

{
  "userId": 1,
  "query": "toys"
}
```

### 3. Add Product to Cart
```http
POST http://localhost:8080/api/cart/add
Content-Type: application/json

{
  "userId": 1,
  "productId": 5,
  "quantity": 1
}
```

### 4. Get Recommendations
```http
GET http://localhost:8080/api/recommendations/1?limit=10
```

### 5. Check User Interactions
```http
GET http://localhost:8080/api/users/1
```

---

## Expected Log Output

When recommendations are generated, you should see:

```
=== RECOMMENDATION PIPELINE START ===
User ID: 1, Limit: 10
Cold-start check: isColdStart=false
User 1 has history, using personalized recommendations with Mahout
Getting personalized recommendations for user 1
Attempting SearchBehaviorRecommendationService for user 1
Extracted keywords: [toys, building, blocks]
Category scores: {Toys=0.85}
Calculating combined score for product 5
✓ SearchBehavior service returned 10 recommendations for user 1
=== RECOMMENDATION PIPELINE END: 10 products returned (PERSONALIZED) ===
```

---

## Summary

All critical issues have been fixed:

1. ✅ Cart additions now create interactions
2. ✅ Search queries are recorded
3. ✅ Mahout refreshes on cart additions
4. ✅ Search behavior service integrated
5. ✅ Cold-start includes cart items
6. ✅ Comprehensive logging added

**Next Steps:**
1. Restart the Spring Boot application
2. Test with the verification steps above
3. Check logs to verify the pipeline is working
4. Use SQL queries to verify data persistence
