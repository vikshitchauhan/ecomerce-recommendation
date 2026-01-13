# Personalization Layer for Mahout Recommendations

## Overview

This personalization layer adds demographic-based scoring on top of Apache Mahout collaborative filtering recommendations. It segments users by age groups and optionally applies gender-based category preferences to boost or reduce recommendation scores.

## Architecture

The personalization layer consists of the following components:

1. **AgeGroup Enum** - Defines age group segments (18-25, 26-35, 36-45, 46-55, 56+)
2. **PersonalizationConfig** - Configuration for boost factors and ethical guidelines
3. **PersonalizedRecommendationResult** - Result object containing product, scores, and boost explanations
4. **PersonalizedRecommendationService** - Main service that applies personalization logic

## Age Group Segmentation

Users are segmented into the following age groups:

- **Young Adult (18-25)**: Often interested in technology, fashion, entertainment
- **Adult (26-35)**: Career-focused, home setup, lifestyle
- **Middle-Aged (36-45)**: Family-oriented, quality products
- **Mature (46-55)**: Quality, comfort, hobbies
- **Senior (56+)**: Health, comfort, accessibility

### Age Group Category Preferences

Each age group has subtle boosts (1.05-1.15x) for certain categories based on general life stage needs:

```java
// Example: Young Adult preferences
youngAdultBoosts.put("Electronics", 1.1);  // 10% boost
youngAdultBoosts.put("Fashion", 1.1);      // 10% boost
youngAdultBoosts.put("Books", 1.05);       // 5% boost
```

**Note**: These preferences are based on general life stage needs, not stereotypes. They are subtle boosts that enhance recommendations, not hard filters.

## Gender-Based Preferences (Optional)

Gender-based category preferences are **optional** and can be disabled. When enabled, they apply very small boosts (max 1.05x) based on actual purchase patterns, not assumptions.

### Ethical Considerations

- Gender personalization can be disabled via `PersonalizationConfig.setGenderPersonalizationEnabled(false)`
- Only applies to MALE and FEMALE genders (OTHER and unspecified get no gender-based boost)
- Boosts are very small (5% max) to avoid stereotyping
- In production, these should be derived from actual purchase data analysis

## Score Boosting Logic

### Boost Calculation

The personalized score is calculated as:

```
personalizedScore = originalMahoutScore × ageBoost × genderBoost
```

Where:
- `ageBoost` = boost factor based on user's age group and product category (1.0-1.15)
- `genderBoost` = boost factor based on user's gender and product category (1.0-1.05, if enabled)

### Boost Capping

To prevent over-personalization, combined boosts are capped at **1.2x** (20% maximum boost).

### Example

For a 28-year-old male user viewing an Electronics product:
- Original Mahout score: 0.85
- Age boost (Adult, Electronics): 1.05
- Gender boost (MALE, Electronics): 1.05
- Combined boost: min(1.05 × 1.05, 1.2) = 1.1025
- Personalized score: 0.85 × 1.1025 = 0.937

## Ethical Guidelines

The personalization layer follows these ethical principles:

1. **No Exclusion**: All users receive base recommendations regardless of demographics
2. **Subtle Boosts**: Maximum boost is 1.2x to avoid over-personalization
3. **Transparency**: Boost reasons are provided for each recommendation
4. **Fair Treatment**: No demographic group is penalized or excluded
5. **Optional Gender**: Gender-based personalization can be disabled
6. **Data-Driven**: Preferences should be based on actual purchase patterns, not assumptions

## API Endpoints

### Get Personalized Recommendations

**GET** `/api/recommendations/personalized/{userId}`

Parameters:
- `userId` (path): User ID
- `limit` (query, default: 10): Number of recommendations
- `detailed` (query, default: false): Return detailed results with scores

**Response (simple mode):**
```json
[
  {
    "id": 1,
    "name": "Product Name",
    "category": "Electronics",
    "price": 99.99,
    ...
  }
]
```

**Response (detailed mode):**
```json
[
  {
    "product": { ... },
    "originalScore": 0.85,
    "personalizedScore": 0.937,
    "boostFactor": 1.1025,
    "boostReason": "Age group Adult (26-35): 5.0% boost for Electronics; Gender preference: 5.0% boost for Electronics"
  }
]
```

### Get Personalization Statistics

**GET** `/api/recommendations/personalized/{userId}/stats`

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

## Usage Examples

### Java Code Example

```java
@Autowired
private PersonalizedRecommendationService personalizedRecommendationService;

// Get personalized recommendations
List<PersonalizedRecommendationResult> results = 
    personalizedRecommendationService.getPersonalizedRecommendations(userId, 10);

// Access results
for (PersonalizedRecommendationResult result : results) {
    Product product = result.getProduct();
    double originalScore = result.getOriginalScore();
    double personalizedScore = result.getPersonalizedScore();
    double boostFactor = result.getBoostFactor();
    String boostReason = result.getBoostReason();
    
    System.out.println("Product: " + product.getName());
    System.out.println("Original Score: " + originalScore);
    System.out.println("Personalized Score: " + personalizedScore);
    System.out.println("Boost Factor: " + boostFactor);
    System.out.println("Reason: " + boostReason);
}
```

### Disable Gender Personalization

```java
@Autowired
private PersonalizationConfig personalizationConfig;

// Disable gender-based personalization
personalizationConfig.setGenderPersonalizationEnabled(false);
```

## Configuration

### Customizing Age Group Preferences

Edit `PersonalizationConfig.java` to modify age group category preferences:

```java
// Example: Add preference for Middle-Aged users
Map<String, Double> middleAgedBoosts = new HashMap<>();
middleAgedBoosts.put("Home & Kitchen", 1.1);
middleAgedBoosts.put("Health & Personal Care", 1.1);
ageGroupCategoryBoosts.put(AgeGroup.MIDDLE_AGED, middleAgedBoosts);
```

### Adjusting Boost Limits

Modify constants in `PersonalizationConfig.java`:

```java
private static final double MAX_BOOST = 1.2;  // Maximum 20% boost
private static final double MIN_BOOST = 0.8;  // Minimum 80% (can reduce scores)
```

## Integration with Existing Services

The personalization layer integrates seamlessly with the existing Mahout recommendation service:

1. **Gets base recommendations** from Mahout collaborative filtering
2. **Applies demographic scoring** to boost/reduce scores
3. **Re-ranks recommendations** based on personalized scores
4. **Returns top N** personalized recommendations

## Best Practices

1. **Monitor Performance**: Track recommendation quality metrics (CTR, conversion rate)
2. **A/B Testing**: Compare personalized vs. non-personalized recommendations
3. **Regular Updates**: Update preferences based on actual purchase data analysis
4. **User Feedback**: Allow users to provide feedback on recommendations
5. **Transparency**: Show users why they're seeing certain recommendations (boost reasons)

## Limitations and Considerations

1. **Cold Start**: Users without age/gender data get base Mahout recommendations
2. **Stereotyping Risk**: Gender preferences should be based on data, not assumptions
3. **Privacy**: Ensure compliance with data protection regulations (GDPR, etc.)
4. **Bias**: Regularly audit recommendations for unintended bias
5. **Performance**: Personalization adds minimal overhead but should be monitored

## Future Enhancements

Potential improvements:

1. **Machine Learning**: Use ML models to learn optimal boost factors from user behavior
2. **Dynamic Preferences**: Update preferences based on user's recent activity
3. **Multi-Factor Personalization**: Include location, income, interests, etc.
4. **Fairness Metrics**: Implement fairness metrics to detect and mitigate bias
5. **User Control**: Allow users to adjust personalization preferences

## Troubleshooting

### No Personalization Applied

- Check if user has age/gender data: `GET /api/recommendations/personalized/{userId}/stats`
- Verify gender personalization is enabled (if using gender-based boosts)
- Check logs for errors in `PersonalizedRecommendationService`

### Recommendations Not Changing

- Ensure user has demographic data (age, optional gender)
- Verify boost factors are configured correctly in `PersonalizationConfig`
- Check that Mahout recommendations are being generated

### Performance Issues

- Monitor recommender initialization time
- Consider caching personalized recommendations
- Use async processing for large recommendation sets

## Code Structure

```
src/main/java/com/example/Ecommerce/service/personalization/
├── AgeGroup.java                          # Age group enum
├── PersonalizationConfig.java             # Configuration and boost factors
├── PersonalizedRecommendationResult.java  # Result object
└── PersonalizedRecommendationService.java # Main service
```

## References

- [Apache Mahout Documentation](https://mahout.apache.org/)
- [Fairness in Machine Learning](https://fairmlbook.org/)
- [Recommendation System Best Practices](https://developers.google.com/machine-learning/recommendation)

