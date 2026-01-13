# Product Recommendations REST API

## Overview

Clean architecture REST API for product recommendations that integrates Mahout collaborative filtering, personalization layer, and cold-start handling.

## Architecture

```
┌─────────────────────────────────────────┐
│   REST API Layer (Controller)           │
│   /api/recommendations/{userId}         │
└──────────────┬──────────────────────────┘
               │
               ▼
┌─────────────────────────────────────────┐
│   Application Layer (Orchestrator)      │
│   RecommendationOrchestratorService     │
└──────────────┬──────────────────────────┘
               │
       ┌───────┴───────┐
       │               │
       ▼               ▼
┌──────────────┐  ┌──────────────────────┐
│ Cold-Start   │  │ Personalized Service │
│ Service      │  │ (Mahout + Personal.) │
└──────────────┘  └──────────────────────┘
```

## Endpoint

### Get Recommendations

**GET** `/api/recommendations/{userId}`

Get ranked product recommendations for a user.

#### Path Parameters

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `userId` | Long | Yes | User ID |

#### Query Parameters

| Parameter | Type | Required | Default | Description |
|-----------|------|----------|---------|-------------|
| `limit` | Integer | No | 10 | Number of recommendations (1-50) |

#### Request Example

```http
GET /api/recommendations/1?limit=10
Host: localhost:8080
Accept: application/json
```

#### Response

**Status Code:** `200 OK`

**Response Body:**

```json
{
  "products": [
    {
      "id": 123,
      "name": "Wireless Headphones",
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
    }
  ],
  "count": 2,
  "userId": 1,
  "strategy": "PERSONALIZED_MAHOUT",
  "isColdStart": false,
  "timestamp": 1705312800000
}
```

#### Response Fields

| Field | Type | Description |
|-------|------|-------------|
| `products` | Array[Product] | Ranked list of recommended products |
| `count` | Integer | Number of recommendations returned |
| `userId` | Long | User ID for which recommendations were generated |
| `strategy` | String | Strategy used: `COLD_START` or `PERSONALIZED_MAHOUT` |
| `isColdStart` | Boolean | Whether user is in cold-start state |
| `timestamp` | Long | Timestamp when recommendations were generated (milliseconds) |

#### Error Responses

**400 Bad Request**

```json
{
  "error": "INVALID_USER_ID",
  "message": "User ID must be a positive number",
  "status": 400,
  "timestamp": 1705312800000
}
```

**500 Internal Server Error**

```json
{
  "error": "INTERNAL_ERROR",
  "message": "An error occurred while generating recommendations",
  "status": 500,
  "timestamp": 1705312800000
}
```

## Flow Logic

### 1. Cold-Start Detection

The API automatically detects if a user is in cold-start state:
- **Cold-Start**: User has no orders AND less than 3 interactions
- **Not Cold-Start**: User has at least 1 order OR 3+ interactions

### 2. Recommendation Strategy

#### Cold-Start Users

Uses `ColdStartRecommendationService`:
- **Demographic-based** (35%): Age and gender preferences
- **Interest-based** (30%): User's declared interests
- **Trending products** (20%): Recent purchase velocity
- **Best-selling** (15%): All-time best sellers

#### Existing Users

Uses `PersonalizedRecommendationService`:
1. **Mahout Collaborative Filtering**: Gets base recommendations with scores
2. **Personalization Layer**: Applies demographic boosts (age, gender)
3. **Re-ranking**: Sorts by personalized scores
4. **Returns**: Top N ranked products

### 3. Fallback Strategy

If any service fails:
- Falls back to cold-start recommendations
- Returns empty list if all strategies fail
- Logs errors for monitoring

## Usage Examples

### cURL

```bash
# Get 10 recommendations for user 1
curl -X GET "http://localhost:8080/api/recommendations/1?limit=10" \
  -H "Accept: application/json"

# Get 20 recommendations for user 2
curl -X GET "http://localhost:8080/api/recommendations/2?limit=20" \
  -H "Accept: application/json"
```

### JavaScript (Fetch)

```javascript
async function getRecommendations(userId, limit = 10) {
  const response = await fetch(
    `http://localhost:8080/api/recommendations/${userId}?limit=${limit}`,
    {
      method: 'GET',
      headers: {
        'Accept': 'application/json'
      }
    }
  );
  
  if (!response.ok) {
    const error = await response.json();
    throw new Error(error.message);
  }
  
  return await response.json();
}

// Usage
const recommendations = await getRecommendations(1, 10);
console.log(`Found ${recommendations.count} recommendations`);
console.log(`Strategy: ${recommendations.strategy}`);
recommendations.products.forEach(product => {
  console.log(`- ${product.name} (${product.category})`);
});
```

### Java (Spring RestTemplate)

```java
@Service
public class RecommendationClient {
    
    @Autowired
    private RestTemplate restTemplate;
    
    public RecommendationResponse getRecommendations(Long userId, int limit) {
        String url = String.format(
            "http://localhost:8080/api/recommendations/%d?limit=%d",
            userId, limit
        );
        
        return restTemplate.getForObject(url, RecommendationResponse.class);
    }
}
```

## Best Practices

### 1. Input Validation

- User ID must be positive
- Limit is clamped between 1 and 50
- Invalid inputs return 400 Bad Request

### 2. Error Handling

- All exceptions are caught and handled gracefully
- Errors are logged for monitoring
- User-friendly error messages returned

### 3. Performance

- Recommendations are generated on-demand
- Consider caching for frequently accessed users
- Limit maximum recommendations to prevent overload

### 4. Monitoring

- Log all recommendation requests
- Track strategy usage (cold-start vs personalized)
- Monitor error rates and response times

## Testing

### Test Cold-Start User

```bash
# User with no history
curl -X GET "http://localhost:8080/api/recommendations/999?limit=10"
# Expected: strategy = "COLD_START", isColdStart = true
```

### Test Existing User

```bash
# User with purchase history
curl -X GET "http://localhost:8080/api/recommendations/1?limit=10"
# Expected: strategy = "PERSONALIZED_MAHOUT", isColdStart = false
```

### Test Error Cases

```bash
# Invalid user ID
curl -X GET "http://localhost:8080/api/recommendations/-1?limit=10"
# Expected: 400 Bad Request

# Invalid limit
curl -X GET "http://localhost:8080/api/recommendations/1?limit=100"
# Expected: limit clamped to 50
```

## Integration

### With Frontend

```javascript
// React component example
function RecommendationList({ userId }) {
  const [recommendations, setRecommendations] = useState(null);
  const [loading, setLoading] = useState(true);
  
  useEffect(() => {
    fetch(`/api/recommendations/${userId}?limit=10`)
      .then(res => res.json())
      .then(data => {
        setRecommendations(data);
        setLoading(false);
      })
      .catch(err => {
        console.error('Error fetching recommendations:', err);
        setLoading(false);
      });
  }, [userId]);
  
  if (loading) return <div>Loading...</div>;
  if (!recommendations) return <div>No recommendations available</div>;
  
  return (
    <div>
      <h2>Recommendations ({recommendations.count})</h2>
      <p>Strategy: {recommendations.strategy}</p>
      {recommendations.products.map(product => (
        <ProductCard key={product.id} product={product} />
      ))}
    </div>
  );
}
```

## Performance Considerations

1. **Caching**: Consider caching recommendations for 5-10 minutes
2. **Async Processing**: For large recommendation sets, consider async generation
3. **Database Optimization**: Ensure proper indexes on user interactions
4. **Mahout Optimization**: Cache Mahout data model when possible

## Security

1. **Authentication**: Add authentication/authorization middleware
2. **Rate Limiting**: Implement rate limiting to prevent abuse
3. **Input Sanitization**: Validate and sanitize all inputs
4. **Privacy**: Ensure user data is not exposed in responses

## Monitoring & Logging

The API logs:
- All recommendation requests (info level)
- Strategy selection (info level)
- Errors (error level)
- Performance metrics (debug level)

Example log output:
```
INFO  - Getting recommendations for user: 1 (limit: 10)
INFO  - User 1 has history, using personalized recommendations with Mahout
INFO  - Personalized service returned 10 recommendations for user 1
```

## Future Enhancements

1. **Caching Layer**: Add Redis caching for recommendations
2. **Real-time Updates**: WebSocket support for real-time recommendations
3. **A/B Testing**: Support for A/B testing different strategies
4. **Analytics**: Detailed analytics endpoint for recommendation performance
5. **Batch Processing**: Support for batch recommendation requests

