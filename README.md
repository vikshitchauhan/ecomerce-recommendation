# Ecommerce Full-Stack Application

A complete ecommerce application built with HTML, CSS, JavaScript (frontend) and Java Spring Boot (backend).

## Features

- **Product Management**: Browse, search, and filter products by category
- **User Authentication**: Register and login functionality
- **Shopping Cart**: Add, update, and remove items from cart
- **Order Management**: Place orders and view order history
- **Responsive Design**: Modern, mobile-friendly UI

## Tech Stack

### Frontend
- HTML5
- CSS3 (with modern styling and gradients)
- Vanilla JavaScript (ES6+)

### Backend
- Java 17
- Spring Boot 3.2.0
- Spring Data JPA
- H2 Database (in-memory, can be switched to MySQL)
- Lombok

## Project Structure

```
Ecommerce/
├── src/
│   ├── main/
│   │   ├── java/com/example/Ecommerce/
│   │   │   ├── model/          # Entity classes
│   │   │   ├── repository/     # JPA repositories
│   │   │   ├── service/        # Business logic
│   │   │   ├── controller/     # REST controllers
│   │   │   └── config/         # Configuration classes
│   │   └── resources/
│   │       ├── static/         # Frontend files
│   │       │   ├── css/
│   │       │   ├── js/
│   │       │   └── *.html
│   │       └── application.properties
│   └── test/
└── pom.xml
```

## Getting Started

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Running the Application

1. **Clone or navigate to the project directory**

2. **Build the project**
   ```bash
   mvn clean install
   ```

3. **Run the Spring Boot application**
   ```bash
   mvn spring-boot:run
   ```
   Or run `EcommerceApplication.java` from your IDE

4. **Access the application**
   - Frontend: http://localhost:8080
   - H2 Console: http://localhost:8080/h2-console
     - JDBC URL: `jdbc:h2:mem:testdb`
     - Username: `sa`
     - Password: (leave empty)

## API Endpoints

### Products
- `GET /api/products` - Get all products
- `GET /api/products/{id}` - Get product by ID
- `GET /api/products/category/{category}` - Get products by category
- `GET /api/products/search?keyword={keyword}` - Search products
- `POST /api/products` - Create product (admin)
- `DELETE /api/products/{id}` - Delete product (admin)

### Users
- `POST /api/users/register` - Register new user
- `POST /api/users/login` - Login user
- `GET /api/users/{id}` - Get user by ID
- `PUT /api/users/{id}` - Update user

### Cart
- `GET /api/cart/{userId}` - Get user's cart
- `POST /api/cart/add` - Add item to cart
- `PUT /api/cart/{cartItemId}` - Update cart item quantity
- `DELETE /api/cart/{cartItemId}` - Remove item from cart
- `DELETE /api/cart/clear/{userId}` - Clear cart

### Orders
- `POST /api/orders/create` - Create order
- `GET /api/orders/user/{userId}` - Get user's orders
- `GET /api/orders/{orderId}` - Get order by ID
- `PUT /api/orders/{orderId}/status` - Update order status

## Sample Data

The application automatically initializes with sample products on first run:
- Electronics (Laptop, Smartphone, Headphones)
- Clothing (T-Shirt, Jeans, Sneakers)
- Books (Novel, Cookbook)
- Home (Coffee Maker, Lamp)
- Sports (Basketball, Yoga Mat)

## Database Configuration

The application uses H2 in-memory database by default. To switch to MySQL:

1. Update `application.properties`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/ecommerce
   spring.datasource.username=your_username
   spring.datasource.password=your_password
   spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
   ```

2. Make sure MySQL is running and the database exists

## Frontend Pages

- **index.html** - Homepage with featured products
- **products.html** - Browse all products with search and filter
- **cart.html** - Shopping cart and checkout
- **orders.html** - Order history

## Development Notes

- CORS is enabled for all origins (configure in `CorsConfig.java` for production)
- User authentication is basic (password stored in plain text - enhance for production)
- Session management uses localStorage (consider JWT tokens for production)
- H2 database data is lost on application restart (use file-based H2 or MySQL for persistence)

## Future Enhancements

- JWT-based authentication
- Password encryption
- Payment integration
- Admin panel
- Product images upload
- Email notifications
- Order tracking
- Product reviews and ratings

## License

This project is open source and available for educational purposes.

