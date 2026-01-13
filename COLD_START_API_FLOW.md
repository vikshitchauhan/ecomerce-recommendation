# Cold-Start Recommendation API Flow

## Complete API Flow Documentation

### Overview

This document describes the complete API flow for the cold-start recommendation system, from user onboarding to getting recommendations and transitioning to Mahout.

---

## Flow 1: New User Onboarding

### Step 1: User Registration

```http
POST /api/users/register
Content-Type: application/json

{
    "email": "user@example.com",
    "password": "password123",
    "name": "John Doe",
    "age": 28,
    "gender": "MALE"
}
```

**Response**:
```json
{
    "id": 1,
    "email": "user@example.com",
    "name": "John Doe",
    "age": 28,
    "gender": "MALE",
    "createdAt": "2024-01-15T10:00:00"
}
```

### Step 2: Add User Interests (Optional but Recommended)

```http
POST /api/user-interests/add-category
Content-Type: application/json

{
    "userId": 1,
    "category": "Electronics",
    "weight": 1.0
}
```

**Response**:
```json
{
    "id": 1,
    "userId": 1,
    "interestType": "CATEGORY",
    "value": "Electronics",
    "weight": 1.0,
    "source": "MANUAL",
    "createdAt": "2024-01-15T10:05:00"
}
```

**Add More Interests**:
```http
POST /api/user-interests/add-keyword
Content-Type: application/json

{
    "userId": 1,
    "keyword": "wireless",
    "weight": 0.8
}
```

### Step 3: Get Cold-Start Recommendations

```http
GET /api/recommendations/cold-start/1?limit=10
```

**Response**:
```json
[
    {
        "id": 123,
        "name": "Wireless Bluetooth Headphones",
        "category": "Electronics",
        "price": 99.99,
        "stock": 50,
        "description": "Premium wireless headphones...",
        "imageUrl": "/images/headphones.jpg"
    },
    {
        "id": 456,
        "name": "Smart Watch",
        "category": "Electronics",
        "price": 199.99,
        "stock": 30,
        "description": "Feature-rich smart watch...",
        "imageUrl": "/images/smartwatch.jpg"
    },
    ...
]
```

---

## Flow 2: Check Cold-Start Status

### Check if User is in Cold-Start State

```http
GET /api/recommendations/cold-start/1/status
```

**Response (Cold-Start User)**:
```json
{
    "userId": 1,
    "isColdStart": true,
    "canTransitionToMahout": false
}
```

**Response (Transitioned User)**:
```json
{
    "userId": 1,
    "isColdStart": false,
    "canTransitionToMahout": true
}
```

---

## Flow 3: Get Recommendation Explanation

### Understand Why Recommendations Were Made

```http
GET /api/recommendations/cold-start/1/explanation
```

**Response**:
```json
{
    "userId": 1,
    "isColdStart": true,
    "age": 28,
    "gender": "MALE",
    "ageGroup": "Adult",
    "interests": [
        {
            "type": "CATEGORY",
            "value": "Electronics",
            "weight": 1.0
        },
        {
            "type": "KEYWORD",
            "value": "wireless",
            "weight": 0.8
        }
    ],
    "strategyWeights": {
        "demographic": 0.35,
        "interest": 0.30,
        "trending": 0.20,
        "bestSelling": 0.15
    }
}
```

---

## Flow 4: Hybrid Recommendations (Auto-Transition)

### Get Recommendations with Automatic Mahout Transition

```http
GET /api/recommendations/hybrid-cold-start/1?limit=10
```

**Behavior**:
- If user has data → Uses Mahout CF
- If user is cold-start → Uses cold-start strategies
- Seamless transition as user data accumulates

**Response**: Same as regular recommendations (Product list)

---

## Flow 5: User Interaction (Building History)

### User Views a Product

```http
POST /api/recommendations/interaction/view
Content-Type: application/json

{
    "userId": 1,
    "productId": 123
}
```

### User Adds to Cart

```http
POST /api/cart/add
Content-Type: application/json

{
    "userId": 1,
    "productId": 123,
    "quantity": 1
}
```

### User Makes a Purchase

```http
POST /api/orders/create
Content-Type: application/json

{
    "userId": 1,
    "items": [
        {
            "productId": 123,
            "quantity": 1
        }
    ]
}
```

**After Purchase**: User transitions from cold-start to Mahout-enabled

---

## Flow 6: Transition to Mahout

### After User Has History

```http
GET /api/recommendations/cold-start/1/status
```

**Response**:
```json
{
    "userId": 1,
    "isColdStart": false,
    "canTransitionToMahout": true
}
```

### Get Hybrid Recommendations (Now Uses Mahout)

```http
GET /api/recommendations/hybrid-cold-start/1?limit=10
```

**Now Returns**: Mahout collaborative filtering recommendations

---

## Flow 7: Manage User Interests

### Get All Interests

```http
GET /api/user-interests/user/1
```

**Response**:
```json
[
    {
        "id": 1,
        "userId": 1,
        "interestType": "CATEGORY",
        "value": "Electronics",
        "weight": 1.0,
        "source": "MANUAL",
        "createdAt": "2024-01-15T10:05:00",
        "updatedAt": "2024-01-15T10:05:00"
    },
    {
        "id": 2,
        "userId": 1,
        "interestType": "KEYWORD",
        "value": "wireless",
        "weight": 0.8,
        "source": "MANUAL",
        "createdAt": "2024-01-15T10:06:00",
        "updatedAt": "2024-01-15T10:06:00"
    }
]
```

### Update Interest Weight

```http
PUT /api/user-interests/1/weight
Content-Type: application/json

{
    "weight": 0.9
}
```

### Remove Interest

```http
DELETE /api/user-interests/1
```

---

## Complete User Journey Example

### Day 1: New User

1. **Register**: `POST /api/users/register`
2. **Add Interests**: `POST /api/user-interests/add-category`
3. **Get Recommendations**: `GET /api/recommendations/cold-start/1`
   - Returns: Demographic + Interest + Trending + Best-Selling

### Day 2-7: Building History

1. **View Products**: `POST /api/recommendations/interaction/view`
2. **Add to Cart**: `POST /api/cart/add`
3. **Make Purchase**: `POST /api/orders/create`
4. **Get Recommendations**: `GET /api/recommendations/hybrid-cold-start/1`
   - Still uses cold-start (not enough data)

### Day 8+: Transitioned User

1. **Check Status**: `GET /api/recommendations/cold-start/1/status`
   - Returns: `canTransitionToMahout: true`
2. **Get Recommendations**: `GET /api/recommendations/hybrid-cold-start/1`
   - Now uses Mahout CF (seamless transition)

---

## Error Handling

### User Not Found

```http
GET /api/recommendations/cold-start/999?limit=10
```

**Response** (400 Bad Request):
```json
{
    "error": "User not found"
}
```

### Service Unavailable

```http
GET /api/recommendations/cold-start/1?limit=10
```

**Response** (200 OK with error):
```json
{
    "error": "Cold-start recommendation service not available"
}
```

---

## Performance Considerations

### Caching Recommendations

Recommendations can be cached for a short period (e.g., 5 minutes) to reduce database load:

```http
GET /api/recommendations/cold-start/1?limit=10
Cache-Control: max-age=300
```

### Pagination

For large result sets, use pagination:

```http
GET /api/recommendations/cold-start/1?limit=10&offset=0
```

---

## Testing the Flow

### 1. Test Cold-Start User

```bash
# Create user
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"pass","name":"Test","age":28,"gender":"MALE"}'

# Add interest
curl -X POST http://localhost:8080/api/user-interests/add-category \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"category":"Electronics","weight":1.0}'

# Get recommendations
curl http://localhost:8080/api/recommendations/cold-start/1?limit=10

# Check status
curl http://localhost:8080/api/recommendations/cold-start/1/status
```

### 2. Test Transition

```bash
# Simulate purchase (build history)
curl -X POST http://localhost:8080/api/orders/create \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"items":[{"productId":123,"quantity":1}]}'

# Check transition status
curl http://localhost:8080/api/recommendations/cold-start/1/status

# Get hybrid recommendations (should use Mahout now)
curl http://localhost:8080/api/recommendations/hybrid-cold-start/1?limit=10
```

---

## Summary

The cold-start recommendation system provides:

1. **Immediate Recommendations**: Even for new users with no history
2. **Multiple Strategies**: Demographic, interest, trending, best-selling
3. **Seamless Transition**: Automatically switches to Mahout when data is available
4. **Transparency**: Explanation endpoint shows why recommendations were made
5. **Flexibility**: Users can manage their interests

The system ensures users always get relevant recommendations, regardless of their history level.

