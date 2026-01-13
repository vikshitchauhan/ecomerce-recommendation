# Postman Test Collection - Recommendation System

## Complete Postman Test Flow

### Base URL
```
http://localhost:8080/api
```

---

## Test Flow 1: Register Users with Demographics

### 1. Register User 1 (28, MALE)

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

**Expected Response:**
```json
{
  "id": 1,
  "email": "user1@test.com",
  "name": "User One",
  "age": 28,
  "gender": "MALE",
  "createdAt": "2024-01-15T10:00:00"
}
```

**Verify:** `age` and `gender` are present

---

### 2. Register User 2 (45, FEMALE)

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

**Expected Response:**
```json
{
  "id": 2,
  "email": "user2@test.com",
  "name": "User Two",
  "age": 45,
  "gender": "FEMALE",
  "createdAt": "2024-01-15T10:01:00"
}
```

---

### 3. Register User 3 (22, MALE) - Young Adult

```http
POST http://localhost:8080/api/users/register
Content-Type: application/json

{
  "email": "user3@test.com",
  "password": "password123",
  "name": "User Three",
  "age": 22,
  "gender": "MALE"
}
```

---

## Test Flow 2: Verify Demographics

### 4. Get Debug Info for User 1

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
  "canTransitionToMahout": false,
  "mahout": {
    "available": true,
    "stats": {...}
  },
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

**Verify:**
- ✅ `hasDemographics: true`
- ✅ `ageGroup: "Adult"`
- ✅ `categoryBoosts` shows different values (not all 1.0)

---

## Test Flow 3: Get Recommendations (Should Be Different)

### 5. Get Recommendations for User 1 (28, MALE)

```http
GET http://localhost:8080/api/recommendations/1?limit=5
```

**Save Response:** Note the product IDs

**Expected:**
```json
{
  "products": [
    {"id": 10, "name": "...", "category": "Electronics"},
    {"id": 15, "name": "...", "category": "Electronics"},
    ...
  ],
  "count": 5,
  "userId": 1,
  "strategy": "COLD_START",
  "isColdStart": true
}
```

---

### 6. Get Recommendations for User 2 (45, FEMALE)

```http
GET http://localhost:8080/api/recommendations/2?limit=5
```

**Compare with User 1:**
- ✅ Product IDs should be DIFFERENT
- ✅ Categories should reflect gender preferences
- ✅ Strategy may be different

---

### 7. Get Recommendations for User 3 (22, MALE)

```http
GET http://localhost:8080/api/recommendations/3?limit=5
```

**Compare:**
- ✅ Should be different from User 1 (different age group)
- ✅ Young Adult preferences should show

---

## Test Flow 4: Add Interactions & Verify Updates

### 8. Add View Interaction for User 1

```http
POST http://localhost:8080/api/recommendations/interaction/view
Content-Type: application/json

{
  "userId": 1,
  "productId": 5
}
```

### 9. Add Purchase for User 1

```http
POST http://api/orders/create
Content-Type: application/json

{
  "userId": 1,
  "items": [
    {"productId": 5, "quantity": 1}
  ]
}
```

### 10. Force Mahout Refresh

```http
POST http://localhost:8080/api/recommendations/debug/refresh-mahout
```

**Expected Response:**
```json
{
  "status": "success",
  "message": "Mahout data model refreshed",
  "stats": {
    "numUsers": 1,
    "numItems": 1,
    ...
  },
  "lastRefresh": "2024-01-15T10:05:00"
}
```

### 11. Get Recommendations Again for User 1

```http
GET http://localhost:8080/api/recommendations/1?limit=5
```

**Compare with Step 5:**
- ✅ Product IDs should be DIFFERENT
- ✅ Should include products similar to purchased product
- ✅ Strategy may change to "PERSONALIZED_MAHOUT"

---

## Test Flow 5: Verify Personalization

### 12. Test Recommendations for Different Age Groups

**User 1 (28, MALE - Adult):**
```http
GET http://localhost:8080/api/recommendations/1?limit=10
```

**User 3 (22, MALE - Young Adult):**
```http
GET http://localhost:8080/api/recommendations/3?limit=10
```

**Compare:**
- ✅ Different products
- ✅ Different category distributions
- ✅ Young Adult should have more Electronics/Fashion
- ✅ Adult should have more Home & Kitchen

---

## Test Flow 6: Verify Mahout Refresh

### 13. Check Mahout Status

```http
GET http://localhost:8080/api/recommendations/debug/user/1
```

**Check:**
- `mahout.available: true`
- `refreshService.lastRefresh` is recent
- `mahout.stats.numUsers` > 0

### 14. Add More Interactions

```http
POST http://localhost:8080/api/recommendations/interaction/view
Content-Type: application/json

{
  "userId": 1,
  "productId": 8
}
```

### 15. Wait 5 minutes OR Force Refresh

```http
POST http://localhost:8080/api/recommendations/debug/refresh-mahout
```

### 16. Verify Recommendations Updated

```http
GET http://localhost:8080/api/recommendations/1?limit=5
```

**Should be different from previous call**

---

## Test Flow 7: Update Existing User Demographics

### 17. Update User Without Demographics

```http
PUT http://localhost:8080/api/users/4
Content-Type: application/json

{
  "email": "user4@test.com",
  "name": "User Four",
  "age": 30,
  "gender": "FEMALE"
}
```

### 18. Verify Update

```http
GET http://localhost:8080/api/recommendations/debug/user/4
```

**Check:**
- ✅ `demographics.hasDemographics: true`
- ✅ `age: 30`
- ✅ `gender: "FEMALE"`

### 19. Get Recommendations

```http
GET http://localhost:8080/api/recommendations/4?limit=5
```

**Should reflect new demographics**

---

## Verification Checklist

### ✅ Signup Captures Demographics
- [ ] Register user with age/gender → Response includes them
- [ ] Check database → age/gender stored correctly
- [ ] Debug endpoint → shows demographics

### ✅ Different Users Get Different Recommendations
- [ ] User 1 (28, MALE) → Get recommendations
- [ ] User 2 (45, FEMALE) → Get recommendations
- [ ] Compare → Product IDs are different

### ✅ Personalization Applied
- [ ] Debug endpoint → `boostTest.categoryBoosts` shows different values
- [ ] Different age groups → Different recommendations
- [ ] Different genders → Different category preferences

### ✅ Recommendations Change Over Time
- [ ] Get recommendations → Note product IDs
- [ ] Add interaction → Force refresh
- [ ] Get recommendations again → Product IDs different

### ✅ Mahout Refreshes
- [ ] Check `lastRefresh` timestamp
- [ ] Force refresh → Timestamp updates
- [ ] Recommendations reflect new data

---

## Expected Results Summary

| User | Age | Gender | Age Group | Expected Category Focus |
|------|-----|--------|-----------|------------------------|
| User 1 | 28 | MALE | Adult | Electronics, Home & Kitchen |
| User 2 | 45 | FEMALE | Middle-Aged | Home & Kitchen, Health & Personal Care |
| User 3 | 22 | MALE | Young Adult | Electronics, Fashion |

**Recommendations should reflect these preferences!**

---

## Troubleshooting

### If Recommendations Are Same for All Users

1. **Check demographics:**
   ```http
   GET /api/recommendations/debug/user/1
   GET /api/recommendations/debug/user/2
   ```
   Both should show different demographics

2. **Check boost calculation:**
   Look at `boostTest.categoryBoosts` - should be different

3. **Force Mahout refresh:**
   ```http
   POST /api/recommendations/debug/refresh-mahout
   ```

### If Age/Gender Not Working

1. **Verify in database:**
   ```sql
   SELECT id, age, gender FROM users;
   ```

2. **Update via API:**
   ```http
   PUT /api/users/1
   {
     "age": 28,
     "gender": "MALE"
   }
   ```

3. **Check debug endpoint:**
   ```http
   GET /api/recommendations/debug/user/1
   ```

### If Recommendations Never Change

1. **Check Mahout refresh:**
   ```http
   GET /api/recommendations/debug/user/1
   ```
   Check `refreshService.lastRefresh`

2. **Force refresh:**
   ```http
   POST /api/recommendations/debug/refresh-mahout
   ```

3. **Add interactions:**
   ```http
   POST /api/recommendations/interaction/view
   ```

4. **Check logs:**
   Look for "Mahout data model refreshed" messages

---

## Success Criteria

✅ **Different users → Different recommendations**
✅ **Age-based personalization works**
✅ **Gender-based personalization works**
✅ **Recommendations change after interactions**
✅ **Mahout refreshes automatically**
✅ **Debug endpoint shows correct data**

All tests should pass for the system to be working correctly!

