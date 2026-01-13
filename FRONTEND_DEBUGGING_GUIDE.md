# Frontend Debugging Guide - Recommendations Not Changing

## Quick Test Steps

### 1. Check if Data is Being Saved

**Open Browser Console (F12) and run:**
```javascript
// After logging in, check debug info
checkDebugInfo()
```

**Or use the "Debug Info" button** on the homepage recommendations section.

**Expected Output:**
```json
{
  "user": {
    "id": 1,
    "name": "Your Name",
    "age": 86,
    "gender": "FEMALE"
  },
  "interactions": {
    "total": 5,
    "byType": {
      "CART_ADD": 3,
      "VIEW": 2
    },
    "recent": [...]
  },
  "searchHistory": {
    "total": 2,
    "recent": [
      {"query": "toys", "timestamp": "..."}
    ]
  },
  "cartItems": {
    "total": 2,
    "items": [...]
  },
  "coldStart": {
    "isColdStart": false,
    "status": "PERSONALIZED"
  }
}
```

### 2. Check Console Logs

**After adding item to cart, you should see:**
```
[CART] Adding product 5 to cart for user 1...
[CART] ✓ Product 5 added to cart
[RECOMMENDATIONS] Refreshing after cart addition...
[RECOMMENDATIONS] Fetching for user 1...
[RECOMMENDATIONS] API returned: [...]
[RECOMMENDATIONS] ✓ Loaded 6 recommendations for user 1
[RECOMMENDATIONS] Product IDs: [1, 5, 8, 12, 15, 20]
```

**After searching, you should see:**
```
[SEARCH] Recording search query: "toys" for user 1
[SEARCH] ✓ Search query "toys" recorded successfully
```

### 3. Test API Directly

**Open Browser Console and run:**
```javascript
// Get recommendations
fetch('http://localhost:8080/api/recommendations/1?limit=6')
  .then(r => r.json())
  .then(data => {
    console.log('Recommendations:', data);
    if (data.products) {
      console.log('Product IDs:', data.products.map(p => p.id));
    }
  });

// Check debug info
fetch('http://localhost:8080/api/recommendations/debug/user/1')
  .then(r => r.json())
  .then(data => console.log('Debug Info:', data));
```

## Common Issues & Fixes

### Issue 1: Recommendations Always Show Same Products

**Check:**
1. Open browser console (F12)
2. Look for `[RECOMMENDATIONS]` logs
3. Check if product IDs are changing

**If product IDs are NOT changing:**
- Check backend logs for recommendation pipeline
- Verify Mahout is refreshing (check logs for "Building new Mahout DataModel")
- Check if user has enough interactions (need 3+ CART_ADD/PURCHASE/RATING)

**Solution:**
```javascript
// Force refresh recommendations
refreshRecommendations();
```

### Issue 2: No Interactions Being Recorded

**Check:**
1. Click "Debug Info" button
2. Check `interactions.total` - should be > 0 after adding to cart

**If interactions.total is 0:**
- Check backend logs for: `"Recorded CART_ADD interaction"`
- Verify CartService is calling UserInteractionService
- Check database: `SELECT * FROM user_interactions WHERE user_id = 1;`

**Solution:**
- Restart Spring Boot application
- Clear browser cache
- Try adding to cart again

### Issue 3: Search Queries Not Recorded

**Check:**
1. Search for "toys" on products page
2. Check console for: `[SEARCH] ✓ Search query "toys" recorded`
3. Click "Debug Info" button
4. Check `searchHistory.total` - should be > 0

**If searchHistory.total is 0:**
- Check browser console for errors
- Verify user is logged in
- Check network tab for failed API calls

**Solution:**
- Make sure you're logged in
- Check API base URL is correct: `http://localhost:8080/api`

### Issue 4: Recommendations Not Updating After Cart Addition

**Check:**
1. Add item to cart
2. Check console for: `[RECOMMENDATIONS] Refreshing after cart addition...`
3. Wait 1-2 seconds
4. Check if recommendations section updates

**If not updating:**
- Check if `refreshRecommendations()` is being called
- Check for JavaScript errors in console
- Verify API is returning different products

**Solution:**
```javascript
// Manually refresh
const user = getCurrentUser();
if (user) {
  refreshRecommendations();
}
```

### Issue 5: Age/Gender Not Affecting Recommendations

**Check:**
1. Click "Debug Info" button
2. Verify `user.age` and `user.gender` are set
3. Check backend logs for: `"User X demographics: age=86, ageGroup=AGE_56_PLUS"`

**If age/gender are null:**
- Re-register user with age/gender
- Or update user profile via API

**Solution:**
```javascript
// Update user profile
fetch('http://localhost:8080/api/users/1', {
  method: 'PUT',
  headers: {'Content-Type': 'application/json'},
  body: JSON.stringify({
    age: 86,
    gender: 'FEMALE'
  })
});
```

## Step-by-Step Verification

### Step 1: Verify User Data
```javascript
// In browser console
const user = getCurrentUser();
console.log('Current User:', user);
console.log('User ID:', user?.id);
console.log('Age:', user?.age);
console.log('Gender:', user?.gender);
```

### Step 2: Add Item to Cart
1. Go to products page
2. Add "Building Blocks" to cart
3. Check console for: `[CART] ✓ Product X added to cart`
4. Check console for: `[RECOMMENDATIONS] Refreshing...`

### Step 3: Check Interactions
```javascript
// In browser console
fetch('http://localhost:8080/api/recommendations/debug/user/1')
  .then(r => r.json())
  .then(data => {
    console.log('Interactions:', data.interactions);
    console.log('Total:', data.interactions.total);
    console.log('By Type:', data.interactions.byType);
  });
```

### Step 4: Search for Products
1. Go to products page
2. Search for "toys"
3. Check console for: `[SEARCH] ✓ Search query "toys" recorded`
4. Check debug info: `searchHistory.total` should be > 0

### Step 5: Get Recommendations
```javascript
// In browser console
fetch('http://localhost:8080/api/recommendations/1?limit=6')
  .then(r => r.json())
  .then(data => {
    console.log('Response:', data);
    if (data.products) {
      console.log('Products:', data.products.map(p => p.name));
      console.log('Strategy:', data.strategy);
      console.log('Cold Start:', data.isColdStart);
    }
  });
```

## Expected Behavior

### After Adding to Cart:
1. ✅ Console shows: `[CART] ✓ Product X added to cart`
2. ✅ Console shows: `[RECOMMENDATIONS] Refreshing...`
3. ✅ Recommendations section updates within 1-2 seconds
4. ✅ New products appear (related to cart item)
5. ✅ Debug info shows `interactions.total` increased

### After Searching:
1. ✅ Console shows: `[SEARCH] ✓ Search query "X" recorded`
2. ✅ Debug info shows `searchHistory.total` increased
3. ✅ Recommendations include products matching search

### After Multiple Interactions:
1. ✅ User transitions from COLD_START to PERSONALIZED
2. ✅ Recommendations become more relevant
3. ✅ Product IDs change based on interactions

## Backend Logs to Check

**After adding to cart:**
```
INFO - Recorded CART_ADD interaction: userId=1, productId=5, quantity=1
INFO - Published interaction event for Mahout refresh: type=CART_ADD, userId=1, productId=5
INFO - Significant interaction detected (CART_ADD), triggering Mahout refresh
```

**When getting recommendations:**
```
=== RECOMMENDATION PIPELINE START ===
User ID: 1, Limit: 6
Cold-start check: isColdStart=false
User 1 has history, using personalized recommendations with Mahout
Attempting SearchBehaviorRecommendationService for user 1
✓ SearchBehavior service returned 6 recommendations for user 1
=== RECOMMENDATION PIPELINE END: 6 products returned (PERSONALIZED) ===
```

## Still Not Working?

1. **Restart Spring Boot application**
2. **Clear browser cache** (Ctrl+Shift+Delete)
3. **Check database directly:**
   ```sql
   SELECT * FROM user_interactions WHERE user_id = 1 ORDER BY created_at DESC;
   SELECT * FROM search_history WHERE user_id = 1 ORDER BY timestamp DESC;
   SELECT * FROM cart_items WHERE user_id = 1;
   ```
4. **Check backend logs** for errors
5. **Verify API endpoints** are accessible:
   ```javascript
   fetch('http://localhost:8080/api/recommendations/debug/user/1')
     .then(r => console.log('Status:', r.status));
   ```
