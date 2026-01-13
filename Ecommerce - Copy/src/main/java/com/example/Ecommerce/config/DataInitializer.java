package com.example.Ecommerce.config;

import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    
    @Autowired
    private ProductRepository productRepository;
    
    @Override
    public void run(String... args) throws Exception {
        if (productRepository.count() == 0) {
            // Electronics
            productRepository.save(new Product(null, "iPhone 15 Pro", "Latest iPhone with A17 Pro chip, 48MP camera, and titanium design", 999.99, 50, "https://images.unsplash.com/photo-1592899677977-9c10ca588bbd?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Samsung Galaxy S24", "Premium Android smartphone with AI features and 200MP camera", 899.99, 75, "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "MacBook Pro 16", "Powerful laptop with M3 Max chip, perfect for professionals", 2499.99, 30, "https://images.unsplash.com/photo-1541807084-5c52b6b3adef?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Sony WH-1000XM5", "Premium noise-cancelling wireless headphones", 399.99, 100, "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "iPad Air", "10.9-inch iPad with M2 chip, perfect for work and creativity", 599.99, 60, "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=400&h=400&fit=crop", "Electronics"));
            
            // Clothing
            productRepository.save(new Product(null, "Classic White T-Shirt", "100% cotton comfortable t-shirt, perfect for everyday wear", 19.99, 200, "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Blue Denim Jeans", "Classic fit blue jeans, durable and stylish", 79.99, 150, "https://images.unsplash.com/photo-1542272604-787c3835535d?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Black Leather Jacket", "Genuine leather jacket, timeless style", 299.99, 40, "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Nike Running Shoes", "Comfortable athletic shoes for running and sports", 129.99, 120, "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Cotton Hoodie", "Warm and cozy hoodie, perfect for casual wear", 49.99, 180, "https://images.unsplash.com/photo-1556821840-3a63f95609a7?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Formal Dress Shirt", "Professional white dress shirt for business occasions", 59.99, 100, "https://images.unsplash.com/photo-1594938291221-94f313b2e0f4?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Cargo Pants", "Durable cargo pants with multiple pockets", 69.99, 90, "https://images.unsplash.com/photo-1473966968600-fa801b869a1a?w=400&h=400&fit=crop", "Clothing"));
            
            // Toys
            productRepository.save(new Product(null, "LEGO Classic Set", "Creative building blocks set for kids, 1000+ pieces", 49.99, 80, "https://images.unsplash.com/photo-1558618666-fcd25c85cd64?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Remote Control Car", "High-speed RC car with 2.4GHz remote control", 39.99, 60, "https://images.unsplash.com/photo-1558618047-3c8c76ca7d13?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Action Figure Set", "Collectible action figures, premium quality", 24.99, 120, "https://images.unsplash.com/photo-1606092195730-5d7b9af1efc5?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Board Game Collection", "Family board games set with 5 popular games", 59.99, 50, "https://images.unsplash.com/photo-1606092195730-5d7b9af1efc5?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Puzzle Set", "1000-piece jigsaw puzzle, challenging and fun", 19.99, 100, "https://images.unsplash.com/photo-1605559424843-9e4c228bf1c2?w=400&h=400&fit=crop", "Toys"));
            
            // Books
            productRepository.save(new Product(null, "The Great Novel", "Bestselling fiction novel, captivating story", 14.99, 300, "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "Cookbook Collection", "Delicious recipes for home cooking, 500+ recipes", 29.99, 100, "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "Programming Guide", "Complete guide to modern programming languages", 39.99, 150, "https://images.unsplash.com/photo-1532012197267-da84d127e765?w=400&h=400&fit=crop", "Books"));
            
            // Home
            productRepository.save(new Product(null, "Coffee Maker", "Automatic drip coffee maker, makes perfect coffee", 79.99, 80, "https://images.unsplash.com/photo-1517668808823-f6c0ec884108?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Modern Desk Lamp", "LED desk lamp with adjustable brightness", 49.99, 90, "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Throw Pillow Set", "Decorative throw pillows, set of 4", 34.99, 70, "https://images.unsplash.com/photo-1584100936595-8d8c6b0e8c3e?w=400&h=400&fit=crop", "Home"));
            
            // Sports
            productRepository.save(new Product(null, "Basketball", "Official size basketball, premium quality", 29.99, 60, "https://images.unsplash.com/photo-1519861531473-9200262188bf?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Yoga Mat", "Non-slip yoga mat, eco-friendly material", 24.99, 70, "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Dumbbell Set", "Adjustable dumbbells, 5-50 lbs each", 149.99, 40, "https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=400&h=400&fit=crop", "Sports"));
        }
    }
}

