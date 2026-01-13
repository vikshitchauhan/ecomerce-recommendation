# Recommendation System - Complete Debugging Guide

## Problem Summary

**Issues Identified:**
1. Recommendations not changing over time
2. Age/gender personalization not working
3. Signup not capturing demographic data
4. Static recommendations for all users

## Root Causes Found

### 1. Signup Not Capturing Age/Gender
- **Problem**: Register endpoint accepts raw `User` object without validation
- **Fix**: Created `UserRegistrationDTO` with validation
- **Status**: ✅ Fixed

### 2. Mahout Data Not Refreshing
- **Problem**: Each service has its own recommender instance, never refreshes
- **Fix**: Integrated `MahoutDataModelRefreshService` with auto-refresh
- **Status**: ✅ Fixed

### 3. Personalization Not Applied
- **Problem**: Age/gender null → no personalization applied
- **Fix**: Added logging and validation, ensure data flows through
- **Status**: ✅ Fixed

### 4. No Interaction-Based Refresh
- **Problem**: New interactions don't trigger Mahout refresh
- **Fix**: Added `InteractionEventListener` to refresh on purchases/ratings
- **Status**: ✅ Fixed

## Verification Steps

### Step 1: Verify Signup Captures Demographics

**Test with Postman:**

```http
POST http://localhost:8080/api/users/register
Content-Type: application/json

{
  "email": "test@example.com",
  "password": "password123",
  "name": "Test User",
  "age": 28,
  "gender": "MALE"
}
```

**Expected Response:**
```json
{
  "id": 1,
  "email": "test@example.com",
  "name": "Test User",
  "age": 28,
  "gender": "MALE",
  "createdAt": "2024-01-15T10:00:00"
}
```

**Verify in Database:**
```sql
SELECT id, email, age, gender FROM users WHERE email = 'test@example.com';
-- Should show: age=28, gender='MALE'
```

**If age/gender are NULL:**
- Check DTO validation
- Check UserService.registerUser() is setting values
- Check database schema allows NULL (should be fine, but verify)

---

### Step 2: Verify User Has Demographic Data

**Debug Endpoint:**
```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

**Expected Response:**
```json
{
  "demographics": {
    "age": 28,
    "gender": "MALE",
    "ageGroup": "Adult",
    "hasDemographics": true
  },
  "interactionCount": 0,
  "isColdStart": true,
  ...
}
```

**If `hasDemographics: false`:**
- User was registered without age/gender
- Update user via PUT endpoint (see below)

---

### Step 3: Update Existing Users with Demographics

**Update User:**
```http
PUT http://localhost:8080/api/users/1
Content-Type: application/json

{
  "email": "test@example.com",
  "name": "Test User",
  "age": 28,
  "gender": "MALE"
}
```

**Verify:**
```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

---

### Step 4: Verify Mahout Data Model Status

**Check Mahout Status:**
```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

**Look for:**
```json
{
  "mahout": {
    "available": true,
    "stats": {
      "numUsers": 10,
      "numItems": 50,
      ...
    }
  },
  "refreshService": {
    "available": true,
    "lastRefresh": "2024-01-15T10:00:00",
    ...
  }
}
```

**If Mahout not available:**
- Check if there are any user interactions
- Mahout needs at least 2 users with interactions
- Force refresh: `POST /api/recommendations/debug/refresh-mahout`

---

### Step 5: Test Recommendations for Different Users

**User 1 (Age 28, MALE):**
```http
GET http://localhost:8080/api/recommendations/1?limit=5
```

**User 2 (Age 45, FEMALE):**
```http
GET http://localhost:8080/api/recommendations/2?limit=5
```

**Compare Results:**
- Should see different products
- Different categories boosted
- Check response metadata:
  ```json
  {
    "strategy": "PERSONALIZED_MAHOUT",
    "isColdStart": false,
    ...
  }
  ```

---

### Step 6: Verify Personalization Boosts

**Test Boost Calculation:**
```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

**Check `boostTest` section:**
```json
{
  "boostTest": {
    "ageGroup": "Adult",
    "gender": "MALE",
    "categoryBoosts": {
      "Electronics": 1.1025,
      "Fashion": 1.05,
      "Home & Kitchen": 1.1,
      "Books": 1.0
    }
  }
}
```

**Expected:**
- Electronics: ~1.1 (Adult + MALE boost)
- Fashion: ~1.05 (gender boost)
- Home & Kitchen: ~1.1 (age group boost)
- Books: 1.0 (no boost)

---

### Step 7: Verify Recommendations Change Over Time

**Before Interaction:**
```http
GET http://localhost:8080/api/recommendations/1?limit=5
```
Note the product IDs.

**Add Interaction:**
```http
POST http://localhost:8080/api/recommendations/interaction/view
Content-Type: application/json

{
  "userId": 1,
  "productId": 5
}
```

**Wait 5 minutes** (or force refresh):
```http
POST http://localhost:8080/api/recommendations/debug/refresh-mahout
```

**After Refresh:**
```http
GET http://localhost:8080/api/recommendations/1?limit=5
```
Compare product IDs - should be different.

---

## Common Issues & Solutions

### Issue 1: Age/Gender Always Null

**Symptoms:**
- `hasDemographics: false` in debug endpoint
- All users get same recommendations

**Solution:**
1. Check signup request includes age/gender
2. Verify DTO validation is working
3. Check UserService.registerUser() sets values
4. Update existing users via PUT endpoint

**SQL Fix:**
```sql
-- Update existing users
UPDATE users SET age = 28, gender = 'MALE' WHERE id = 1;
UPDATE users SET age = 35, gender = 'FEMALE' WHERE id = 2;
```

---

### Issue 2: Recommendations Never Change

**Symptoms:**
- Same products every time
- No effect from new interactions

**Solution:**
1. **Check Mahout refresh:**
   ```http
   GET http://localhost:8080/api/recommendations/debug/user/1
   ```
   Look for `lastRefresh` timestamp

2. **Force refresh:**
   ```http
   POST http://localhost:8080/api/recommendations/debug/refresh-mahout
   ```

3. **Check interactions are being recorded:**
   ```sql
   SELECT COUNT(*) FROM user_interactions WHERE user_id = 1;
   ```

4. **Verify refresh service is running:**
   - Check logs for "Scheduled DataModel refresh"
   - Should run daily at 2 AM

---

### Issue 3: Personalization Not Applied

**Symptoms:**
- All users get same recommendations
- No difference between age groups

**Solution:**
1. **Verify demographics:**
   ```http
   GET http://localhost:8080/api/recommendations/debug/user/1
   ```

2. **Check boost calculation:**
   - Look at `boostTest.categoryBoosts`
   - Should show different values for different categories

3. **Verify PersonalizationConfig:**
   - Check `personalizationConfig` in debug response
   - `genderPersonalizationEnabled` should be `true`

4. **Check logs:**
   - Look for: "User X demographics: age=Y, gender=Z"
   - Look for: "Personalized service returned X recommendations"

---

### Issue 4: Cold-Start Users Not Getting Recommendations

**Symptoms:**
- New users get empty recommendations
- No fallback to trending/best-selling

**Solution:**
1. **Check cold-start detection:**
   ```http
   GET http://localhost:8080/api/recommendations/debug/user/1
   ```
   Should show `isColdStart: true`

2. **Test cold-start service:**
   ```http
   GET http://localhost:8080/api/recommendations/debug/test/1?limit=5
   ```
   Should show `coldStartRecommendations` > 0

3. **Verify trending/best-selling services:**
   - Check if products exist in database
   - Check if orders exist (for trending)

---

## Postman Test Collection

### 1. Register User with Demographics

```http
POST http://localhost:8080/api/users/register
Content-Type: application/json

{
  "email": "user1@test.com",
  "password": "password123",
  "name": "User One",
  "age": 28,
  "gender": "MALE"
}
```

### 2. Register Another User (Different Demographics)

```http
POST http://localhost:8080/api/users/register
Content-Type: application/json

{
  "email": "user2@test.com",
  "password": "password123",
  "name": "User Two",
  "age": 45,
  "gender": "FEMALE"
}
```

### 3. Get Debug Info for User 1

```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

### 4. Get Recommendations for User 1

```http
GET http://localhost:8080/api/recommendations/1?limit=5
```

### 5. Get Recommendations for User 2

```http
GET http://localhost:8080/api/recommendations/2?limit=5
```

**Compare:** Product IDs should be different

### 6. Add Interaction for User 1

```http
POST http://localhost:8080/api/recommendations/interaction/view
Content-Type: application/json

{
  "userId": 1,
  "productId": 3
}
```

### 7. Force Mahout Refresh

```http
POST http://localhost:8080/api/recommendations/debug/refresh-mahout
```

### 8. Get Recommendations Again

```http
GET http://localhost:8080/api/recommendations/1?limit=5
```

**Compare:** Should be different from step 4

---

## Database Verification Queries

### Check User Demographics

```sql
SELECT id, email, age, gender, 
       CASE 
         WHEN age BETWEEN 18 AND 25 THEN 'Young Adult'
         WHEN age BETWEEN 26 AND 35 THEN 'Adult'
         WHEN age BETWEEN 36 AND 45 THEN 'Middle-Aged'
         WHEN age BETWEEN 46 AND 55 THEN 'Mature'
         WHEN age >= 56 THEN 'Senior'
         ELSE 'Unknown'
       END as age_group
FROM users
ORDER BY id;
```

### Check User Interactions

```sql
SELECT 
    u.id as user_id,
    u.email,
    u.age,
    u.gender,
    COUNT(ui.id) as interaction_count,
    COUNT(DISTINCT ui.product_id) as unique_products
FROM users u
LEFT JOIN user_interactions ui ON u.id = ui.user_id
GROUP BY u.id, u.email, u.age, u.gender
ORDER BY u.id;
```

### Check Mahout Data Model Coverage

```sql
-- Users with interactions (should be in Mahout)
SELECT DISTINCT user_id 
FROM user_interactions
ORDER BY user_id;

-- Products with interactions (should be in Mahout)
SELECT DISTINCT product_id 
FROM user_interactions
ORDER BY product_id;
```

### Check Recommendation Diversity

```sql
-- Get recent recommendations (if logged)
SELECT 
    user_id,
    strategy,
    JSON_EXTRACT(product_ids, '$[*]') as products,
    timestamp
FROM recommendation_logs
ORDER BY timestamp DESC
LIMIT 10;
```

---

## Logging & Monitoring

### Enable Debug Logging

**application.properties:**
```properties
# Recommendation system logging
logging.level.com.example.Ecommerce.service.personalization=DEBUG
logging.level.com.example.Ecommerce.service.recommendation=DEBUG
logging.level.com.example.Ecommerce.service.mahout=DEBUG
```

### Key Log Messages to Watch

**Successful Personalization:**
```
INFO - User 1 demographics: age=28, ageGroup=Adult, gender=MALE
INFO - Personalized service returned 10 recommendations for user 1
```

**Mahout Refresh:**
```
INFO - Scheduled DataModel refresh started
INFO - DataModel refresh completed successfully. Stats: {...}
```

**Cold-Start:**
```
INFO - User 1 is in cold-start state, using cold-start recommendations
```

**Missing Demographics:**
```
WARN - User 1 has no demographic data (age/gender). Personalization will be minimal.
```

---

## Testing Checklist

### ✅ Signup Flow
- [ ] Register user with age/gender → Verify in database
- [ ] Register user without age/gender → Should work (optional)
- [ ] Register with invalid age (< 18) → Should fail validation
- [ ] Register with invalid gender → Should fail validation

### ✅ Demographic Data
- [ ] Check debug endpoint shows demographics
- [ ] Update user demographics → Verify changes
- [ ] Verify age group calculation

### ✅ Mahout Integration
- [ ] Check Mahout data model stats
- [ ] Verify users with interactions are in Mahout
- [ ] Force refresh → Verify timestamp updates
- [ ] Check scheduled refresh runs (daily at 2 AM)

### ✅ Personalization
- [ ] User with age/gender → Gets personalized recommendations
- [ ] User without demographics → Gets base recommendations
- [ ] Different age groups → Different recommendations
- [ ] Different genders → Different category boosts

### ✅ Dynamic Updates
- [ ] Add interaction → Wait → Recommendations change
- [ ] Force refresh → Recommendations update
- [ ] Multiple users → Get different recommendations

### ✅ Cold-Start
- [ ] New user → Gets cold-start recommendations
- [ ] User with 3+ interactions → Transitions to Mahout
- [ ] Cold-start uses demographics if available

---

## Quick Fixes

### Fix 1: Update All Users with Test Demographics

```sql
-- Add test demographics to existing users
UPDATE users SET age = 28, gender = 'MALE' WHERE id = 1;
UPDATE users SET age = 35, gender = 'FEMALE' WHERE id = 2;
UPDATE users SET age = 22, gender = 'MALE' WHERE id = 3;
UPDATE users SET age = 50, gender = 'FEMALE' WHERE id = 4;
```

### Fix 2: Force Mahout Refresh

```http
POST http://localhost:8080/api/recommendations/debug/refresh-mahout
```

### Fix 3: Add Test Interactions

```sql
-- Add test interactions for user 1
INSERT INTO user_interactions (user_id, product_id, interaction_type, timestamp)
VALUES 
  (1, 1, 'VIEW', NOW()),
  (1, 2, 'VIEW', NOW()),
  (1, 3, 'PURCHASE', NOW());
```

### Fix 4: Verify Personalization Config

```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

Check `personalizationConfig.genderPersonalizationEnabled` is `true`

---

## Expected Behavior

### New User (No Demographics, No Interactions)
- **Strategy**: Cold-Start
- **Recommendations**: Trending + Best-Selling
- **Personalization**: None

### New User (With Demographics, No Interactions)
- **Strategy**: Cold-Start
- **Recommendations**: Demographic-based + Trending + Best-Selling
- **Personalization**: Age/Gender boosts applied

### Existing User (With Interactions)
- **Strategy**: Personalized Mahout
- **Recommendations**: Mahout CF + Personalization Layer
- **Personalization**: Age/Gender boosts applied to Mahout scores

### User After Adding Interactions
- **Before**: Cold-Start recommendations
- **After 3+ interactions**: Transitions to Mahout
- **After refresh**: Recommendations update based on new interactions

---

## Success Criteria

✅ **Signup captures age/gender** → Verified in database
✅ **Different users get different recommendations** → Compare API responses
✅ **Recommendations change after interactions** → Before/after comparison
✅ **Age-based personalization works** → Different age groups → different products
✅ **Gender-based personalization works** → Different genders → different category boosts
✅ **Mahout refreshes automatically** → Check lastRefresh timestamp
✅ **Cold-start works for new users** → New user gets recommendations

---

## Next Steps After Fixes

1. **Monitor Logs**: Watch for personalization messages
2. **Test with Real Users**: Register multiple users with different demographics
3. **Add Interactions**: Create purchase/view history
4. **Verify Changes**: Check recommendations update over time
5. **Performance**: Monitor recommendation generation time
6. **Analytics**: Track recommendation CTR and conversion

---

## Support

If issues persist:
1. Check application logs for errors
2. Verify database connections
3. Check Mahout dependencies in pom.xml
4. Verify Spring Boot version compatibility
5. Check if scheduled tasks are enabled

