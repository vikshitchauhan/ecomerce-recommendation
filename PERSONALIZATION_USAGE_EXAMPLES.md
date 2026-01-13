# Personalization Layer - Usage Examples

## Quick Start

### 1. Basic Usage - Get Personalized Recommendations

```java
@Autowired
private PersonalizedRecommendationService personalizedRecommendationService;

// Get personalized product recommendations
List<Product> recommendations = 
    personalizedRecommendationService.getPersonalizedProducts(userId, 10);
```

### 2. Detailed Results with Scores

```java
// Get detailed results with scores and boost explanations
List<PersonalizedRecommendationResult> results = 
    personalizedRecommendationService.getPersonalizedRecommendations(userId, 10);

for (PersonalizedRecommendationResult result : results) {
    Product product = result.getProduct();
    double originalScore = result.getOriginalScore();
    double personalizedScore = result.getPersonalizedScore();
    double boostFactor = result.getBoostFactor();
    String boostReason = result.getBoostReason();
    
    System.out.println("Product: " + product.getName());
    System.out.println("Category: " + product.getCategory());
    System.out.println("Original Mahout Score: " + originalScore);
    System.out.println("Personalized Score: " + personalizedScore);
    System.out.println("Boost Factor: " + boostFactor);
    System.out.println("Boost Reason: " + boostReason);
    System.out.println("---");
}
```

### 3. Get Personalization Statistics

```java
// Get user's personalization stats
Map<String, Object> stats = 
    personalizedRecommendationService.getPersonalizationStats(userId);

System.out.println("Age Group: " + stats.get("ageGroup"));
System.out.println("Gender: " + stats.get("gender"));
System.out.println("Gender Personalization Enabled: " + 
    stats.get("genderPersonalizationEnabled"));
```

## REST API Examples

### Get Personalized Recommendations (Simple)

```bash
# Get simple product list
curl -X GET "http://localhost:8080/api/recommendations/personalized/1?limit=10"
```

**Response:**
```json
[
  {
    "id": 1,
    "name": "Wireless Headphones",
    "category": "Electronics",
    "price": 99.99,
    "stock": 50,
    "description": "...",
    "imageUrl": "..."
  },
  {
    "id": 2,
    "name": "Smart Watch",
    "category": "Electronics",
    "price": 199.99,
    "stock": 30,
    "description": "...",
    "imageUrl": "..."
  }
]
```

### Get Personalized Recommendations (Detailed)

```bash
# Get detailed results with scores
curl -X GET "http://localhost:8080/api/recommendations/personalized/1?limit=10&detailed=true"
```

**Response:**
```json
[
  {
    "product": {
      "id": 1,
      "name": "Wireless Headphones",
      "category": "Electronics",
      "price": 99.99,
      ...
    },
    "originalScore": 0.85,
    "personalizedScore": 0.937,
    "boostFactor": 1.1025,
    "boostReason": "Age group Adult (26-35): 5.0% boost for Electronics; Gender preference: 5.0% boost for Electronics"
  },
  {
    "product": {
      "id": 2,
      "name": "Smart Watch",
      "category": "Electronics",
      ...
    },
    "originalScore": 0.82,
    "personalizedScore": 0.902,
    "boostFactor": 1.1,
    "boostReason": "Age group Adult (26-35): 5.0% boost for Electronics; Gender preference: 5.0% boost for Electronics"
  }
]
```

### Get Personalization Statistics

```bash
curl -X GET "http://localhost:8080/api/recommendations/personalized/1/stats"
```

**Response:**
```json
{
  "userId": 1,
  "age": 28,
  "ageGroup": "Adult",
  "gender": "MALE",
  "genderPersonalizationEnabled": true,
  "maxBoost": 1.2,
  "minBoost": 0.8
}
```

## Configuration Examples

### Disable Gender Personalization

```java
@Autowired
private PersonalizationConfig personalizationConfig;

@PostConstruct
public void init() {
    // Disable gender-based personalization for ethical reasons
    personalizationConfig.setGenderPersonalizationEnabled(false);
}
```

### Customize Age Group Preferences

```java
@PostConstruct
public void customizePreferences() {
    // Add custom preference for Young Adult users
    Map<String, Double> youngAdultBoosts = new HashMap<>();
    youngAdultBoosts.put("Gaming", 1.15);  // 15% boost for gaming products
    youngAdultBoosts.put("Electronics", 1.1);
    
    // Note: This requires modifying PersonalizationConfig.java
    // or creating a custom configuration service
}
```

## Integration Examples

### Use in Controller

```java
@RestController
@RequestMapping("/api/custom-recommendations")
public class CustomRecommendationController {
    
    @Autowired
    private PersonalizedRecommendationService personalizedService;
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Product>> getCustomRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        
        List<Product> recommendations = 
            personalizedService.getPersonalizedProducts(userId, limit);
        
        return ResponseEntity.ok(recommendations);
    }
}
```

### Combine with Other Services

```java
@Service
public class HybridPersonalizedService {
    
    @Autowired
    private PersonalizedRecommendationService personalizedService;
    
    @Autowired
    private SearchBasedRecommendationService searchService;
    
    public List<Product> getHybridRecommendations(Long userId, int limit) {
        // Get personalized recommendations
        List<Product> personalized = 
            personalizedService.getPersonalizedProducts(userId, limit / 2);
        
        // Get search-based recommendations
        List<Product> searchBased = 
            searchService.getRecommendations(userId, limit / 2);
        
        // Combine and deduplicate
        Set<Long> seenIds = new HashSet<>();
        List<Product> combined = new ArrayList<>();
        
        for (Product p : personalized) {
            if (!seenIds.contains(p.getId())) {
                combined.add(p);
                seenIds.add(p.getId());
            }
        }
        
        for (Product p : searchBased) {
            if (!seenIds.contains(p.getId()) && combined.size() < limit) {
                combined.add(p);
                seenIds.add(p.getId());
            }
        }
        
        return combined;
    }
}
```

## Testing Examples

### Unit Test

```java
@SpringBootTest
class PersonalizedRecommendationServiceTest {
    
    @Autowired
    private PersonalizedRecommendationService service;
    
    @Test
    void testPersonalizedRecommendations() {
        Long userId = 1L;
        int limit = 10;
        
        List<PersonalizedRecommendationResult> results = 
            service.getPersonalizedRecommendations(userId, limit);
        
        assertNotNull(results);
        assertTrue(results.size() <= limit);
        
        // Verify all results have required fields
        for (PersonalizedRecommendationResult result : results) {
            assertNotNull(result.getProduct());
            assertTrue(result.getOriginalScore() >= 0);
            assertTrue(result.getPersonalizedScore() >= 0);
            assertTrue(result.getBoostFactor() >= 0.8);
            assertTrue(result.getBoostFactor() <= 1.2);
            assertNotNull(result.getBoostReason());
        }
    }
    
    @Test
    void testPersonalizationStats() {
        Long userId = 1L;
        
        Map<String, Object> stats = service.getPersonalizationStats(userId);
        
        assertNotNull(stats);
        assertTrue(stats.containsKey("userId"));
        assertTrue(stats.containsKey("ageGroup"));
    }
}
```

## Real-World Scenarios

### Scenario 1: Young Adult User (Age 22, Male)

```java
// User: 22 years old, MALE
// Age Group: YOUNG_ADULT (18-25)
// Expected: Electronics and Fashion products boosted

List<PersonalizedRecommendationResult> results = 
    service.getPersonalizedRecommendations(22L, 10);

// Electronics products should have ~10% boost
// Fashion products should have ~10% boost
// Combined with gender: ~15% boost for Electronics
```

### Scenario 2: Middle-Aged User (Age 40, Female)

```java
// User: 40 years old, FEMALE
// Age Group: MIDDLE_AGED (36-45)
// Expected: Home & Kitchen and Health products boosted

List<PersonalizedRecommendationResult> results = 
    service.getPersonalizedRecommendations(40L, 10);

// Home & Kitchen products should have ~10% boost
// Health & Personal Care should have ~10% boost
// Combined with gender: ~15% boost for Health & Personal Care
```

### Scenario 3: User Without Demographic Data

```java
// User: No age or gender specified
// Expected: Base Mahout recommendations (no personalization)

List<PersonalizedRecommendationResult> results = 
    service.getPersonalizedRecommendations(userId, 10);

// All boost factors should be 1.0
// All boost reasons should be "No personalization applied"
```

## Performance Considerations

### Caching Recommendations

```java
@Service
public class CachedPersonalizedService {
    
    @Autowired
    private PersonalizedRecommendationService personalizedService;
    
    private final Cache<Long, List<Product>> cache = 
        Caffeine.newBuilder()
            .expireAfterWrite(30, TimeUnit.MINUTES)
            .maximumSize(1000)
            .build();
    
    public List<Product> getCachedRecommendations(Long userId, int limit) {
        return cache.get(userId, key -> 
            personalizedService.getPersonalizedProducts(key, limit));
    }
}
```

### Async Processing

```java
@Async
public CompletableFuture<List<Product>> getRecommendationsAsync(
        Long userId, int limit) {
    List<Product> recommendations = 
        personalizedService.getPersonalizedProducts(userId, limit);
    return CompletableFuture.completedFuture(recommendations);
}
```

## Error Handling

```java
public List<Product> getRecommendationsSafely(Long userId, int limit) {
    try {
        return personalizedService.getPersonalizedProducts(userId, limit);
    } catch (Exception e) {
        logger.error("Error getting personalized recommendations", e);
        // Fallback to base Mahout recommendations
        return mahoutService.getRecommendations(userId, limit);
    }
}
```

