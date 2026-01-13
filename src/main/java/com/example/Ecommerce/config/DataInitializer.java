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
            productRepository.save(new Product(null, "Remote Control Car",
        "High-speed RC car with 2.4GHz remote control",
        39.99, 60,
        "https://images.unsplash.com/photo-1758964087156-0eac97044f84?q=80&w=1974&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D",
        "Toys"));

            productRepository.save(new Product(null, "Action Figure Set", "Collectible action figures, premium quality", 24.99, 120, "https://images.unsplash.com/photo-1606092195730-5d7b9af1efc5?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Board Game Collection", "Family board games set with 5 popular games", 59.99, 50, "https://images.unsplash.com/photo-1606092195730-5d7b9af1efc5?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Puzzle Set", "1000-piece jigsaw puzzle, challenging and fun", 19.99, 100, "https://images.unsplash.com/photo-1605559424843-9e4c228bf1c2?w=400&h=400&fit=crop", "Toys"));
            
            // Books
            productRepository.save(new Product(null, "The Great Novel", "Bestselling fiction novel, captivating story", 14.99, 300, "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "Cookbook Collection", "Delicious recipes for home cooking, 500+ recipes", 29.99, 100, "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "Programming Guide", "Complete guide to modern programming languages", 39.99, 150, "https://images.unsplash.com/photo-1532012197267-da84d127e765?w=400&h=400&fit=crop", "Books"));
            
            // Home
            productRepository.save(new Product(null, "Coffee Maker", "Automatic drip coffee maker, makes perfect coffee", 79.99, 80, "https://images.unsplash.com/photo-1620807773206-49c1f2957417?q=80&w=1470&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D", "Home"));
            productRepository.save(new Product(null, "Modern Desk Lamp", "LED desk lamp with adjustable brightness", 49.99, 90, "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Throw Pillow Set", "Decorative throw pillows, set of 4", 34.99, 70, "https://images.unsplash.com/photo-1654801816121-2beac3d9af53?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8VGhyb3clMjBQaWxsb3clMjBTZXR8ZW58MHx8MHx8fDA%3D", "Home"));
            
            // Sports
            productRepository.save(new Product(null, "Basketball", "Official size basketball, premium quality", 29.99, 60, "https://images.unsplash.com/photo-1519861531473-9200262188bf?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Yoga Mat", "Non-slip yoga mat, eco-friendly material", 24.99, 70, "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Dumbbell Set", "Adjustable dumbbells, 5-50 lbs each", 149.99, 40, "https://plus.unsplash.com/premium_photo-1723921356647-2a3c6b6016c9?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8RHVtYmJlbGwlMjBTZXR8ZW58MHx8MHx8fDA%3D", "Sports"));
            
            // Additional Electronics (10 more)
            productRepository.save(new Product(null, "Apple Watch Series 9", "Advanced smartwatch with health tracking and fitness features", 399.99, 80, "https://images.unsplash.com/photo-1434493789847-2f02dc6ca35d?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "AirPods Pro", "Wireless earbuds with active noise cancellation", 249.99, 150, "https://images.unsplash.com/photo-1572569511254-d8f925fe2cbb?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Nintendo Switch", "Hybrid gaming console for home and portable play", 299.99, 100, "https://images.unsplash.com/photo-1606144042614-b2417e99c4e3?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Canon EOS R6", "Professional mirrorless camera with 20MP sensor", 2499.99, 25, "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "DJI Mini 3 Drone", "Compact drone with 4K video recording", 759.99, 45, "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Samsung 4K TV 55", "55-inch 4K Ultra HD Smart TV with HDR", 699.99, 35, "https://images.unsplash.com/photo-1593359677879-a4bb92f829d1?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Google Pixel 8", "Flagship Android phone with exceptional camera", 699.99, 60, "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Microsoft Surface Pro", "2-in-1 laptop tablet with detachable keyboard", 999.99, 50, "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Sony PlayStation 5", "Next-gen gaming console with ray tracing", 499.99, 30, "https://images.unsplash.com/photo-1606813907291-d86efa9b94db?w=400&h=400&fit=crop", "Electronics"));
            productRepository.save(new Product(null, "Bose SoundLink Speaker", "Portable Bluetooth speaker with premium sound", 129.99, 90, "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?w=400&h=400&fit=crop", "Electronics"));
            
            // Additional Clothing (10 more)
            productRepository.save(new Product(null, "Winter Parka", "Warm insulated winter coat, waterproof", 199.99, 55, "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Sneakers Casual", "Comfortable everyday sneakers, multiple colors", 89.99, 130, "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Summer Dress", "Light and breezy summer dress, floral pattern", 39.99, 95, "https://images.unsplash.com/photo-1595777457583-95e059d581b8?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Leather Boots", "Durable leather boots, perfect for hiking", 159.99, 65, "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Wool Sweater", "Cozy wool sweater for winter, soft and warm", 69.99, 110, "https://images.unsplash.com/photo-1576566588028-4147f3842f27?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Athletic Shorts", "Breathable athletic shorts for sports and gym", 34.99, 140, "https://images.unsplash.com/photo-1586790170083-2f9ceadc732d?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Blazer Men", "Classic navy blazer for formal occasions", 149.99, 75, "https://images.unsplash.com/photo-1740710370552-a49b5b01f80a?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8OHx8QmxhemVyJTIwTWVufGVufDB8fDB8fHww", "Clothing"));
            productRepository.save(new Product(null, "Baseball Cap", "Adjustable baseball cap, multiple team logos", 24.99, 160, "https://images.unsplash.com/photo-1588850561407-ed78c282e89b?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Swim Trunks", "Quick-dry swim trunks for beach and pool", 29.99, 85, "https://images.unsplash.com/photo-1578662996442-48f60103fc96?w=400&h=400&fit=crop", "Clothing"));
            productRepository.save(new Product(null, "Polo Shirt", "Classic polo shirt, cotton blend", 44.99, 125, "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=400&h=400&fit=crop", "Clothing"));
            
            // Additional Toys (8 more)
            productRepository.save(new Product(null, "Doll House", "Large wooden doll house with furniture set", 89.99, 40, "https://images.unsplash.com/photo-1606092195730-5d7b9af1efc5?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Train Set", "Electric train set with tracks and stations", 79.99, 35, "https://plus.unsplash.com/premium_photo-1684980182025-cdc9629e32db?q=80&w=747&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D", "Toys"));
            productRepository.save(new Product(null, "Building Blocks", "Colorful building blocks for creative play", 34.99, 95, "https://images.unsplash.com/photo-1558618666-fcd25c85cd64?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Art Set", "Complete art set with paints, brushes, and canvas", 49.99, 70, "https://images.unsplash.com/photo-1513364776144-60967b0f800f?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Science Kit", "Educational science experiment kit for kids", 59.99, 55, "https://images.unsplash.com/photo-1629155362659-c2cf95a01e45?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8MTR8fEtpdCUyMFNjaWVuY2UlMjBLaXR8ZW58MHx8MHx8fDA%3D", "Toys"));
            productRepository.save(new Product(null, "Musical Keyboard", "Electronic keyboard for kids to learn music", 129.99, 45, "https://images.unsplash.com/photo-1514320291840-2e0a9bf2a9ae?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Stuffed Animal Bear", "Soft plush teddy bear, huggable and cute", 19.99, 150, "https://images.unsplash.com/photo-1605559424843-9e4c228bf1c2?w=400&h=400&fit=crop", "Toys"));
            productRepository.save(new Product(null, "Scooter Kids", "Three-wheeled scooter for children, safe and fun", 69.99, 60, "https://images.unsplash.com/photo-1736994706383-9f667601931a?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8NHx8U2Nvb3RlciUyMEtpZHN8ZW58MHx8MHx8fDA%3D", "Toys"));
            
            // Additional Books (5 more)
            productRepository.save(new Product(null, "Mystery Thriller", "Gripping mystery novel with unexpected twists", 16.99, 200, "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "Children's Storybook", "Colorful illustrated storybook collection", 12.99, 250, "https://images.unsplash.com/photo-1689289850611-2e2514c058f1?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8N3x8U3Rvcnlib29rfGVufDB8fDB8fHww", "Books"));
            productRepository.save(new Product(null, "Business Strategy", "Guide to modern business strategies and leadership", 34.99, 120, "https://images.unsplash.com/photo-1532012197267-da84d127e765?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "History Encyclopedia", "Comprehensive history reference book", 49.99, 80, "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=400&h=400&fit=crop", "Books"));
            productRepository.save(new Product(null, "Poetry Collection", "Beautiful collection of contemporary poetry", 18.99, 140, "https://images.unsplash.com/photo-1610282475397-fa89b00c4d5f?q=80&w=1470&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D", "Books"));
            
            // Additional Home (8 more)
            productRepository.save(new Product(null, "Stand Mixer", "Professional stand mixer with multiple attachments", 299.99, 40, "https://images.unsplash.com/photo-1556910096-6f5e72db6803?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Vacuum Cleaner", "Powerful cordless vacuum with HEPA filter", 199.99, 50, "https://images.unsplash.com/photo-1722710070534-e31f0290d8de?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8VmFjdXVtJTIwQ2xlYW5lcnxlbnwwfHwwfHx8MA%3D%3D", "Home"));
            productRepository.save(new Product(null, "Air Fryer", "Healthy cooking with rapid air technology", 89.99, 75, "https://images.unsplash.com/photo-1695089028114-ce28248f0ab9?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8QWlyJTIwRnJ5ZXJ8ZW58MHx8MHx8fDA%3D", "Home"));
            productRepository.save(new Product(null, "Bedding Set", "Luxury cotton bedding set, king size", 119.99, 55, "https://images.unsplash.com/photo-1609587639086-b4cbf85e4355?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8QmVkZGluZyUyMFNldHxlbnwwfHwwfHx8MA%3D%3D", "Home"));
            productRepository.save(new Product(null, "Area Rug", "Modern area rug, 8x10 feet, soft and durable", 249.99, 30, "https://images.unsplash.com/photo-1583847268964-b28dc8f51f92?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Wall Clock", "Minimalist wall clock, battery operated", 39.99, 100, "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Storage Baskets", "Decorative storage baskets set of 3", 44.99, 85, "https://images.unsplash.com/photo-1556228578-0d85b1a4d571?w=400&h=400&fit=crop", "Home"));
            productRepository.save(new Product(null, "Smart Thermostat", "WiFi enabled smart thermostat for home", 179.99, 45, "https://images.unsplash.com/photo-1545259742-b4fd8fea67e4?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8NHx8U21hcnQlMjBUaGVybW9zdGF0fGVufDB8fDB8fHww", "Home"));
            
            // Additional Sports (8 more)
            productRepository.save(new Product(null, "Tennis Racket", "Professional tennis racket with carbon fiber", 129.99, 50, "https://plus.unsplash.com/premium_photo-1666913667023-4bfd0f6cff0a?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8MXx8VGVubmlzJTIwUmFja2V0fGVufDB8fDB8fHww", "Sports"));
            productRepository.save(new Product(null, "Soccer Ball", "FIFA approved soccer ball, professional grade", 34.99, 80, "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Cycling Helmet", "Lightweight bike helmet with ventilation", 59.99, 90, "https://images.unsplash.com/photo-1701522814856-056f1f6125f1?q=80&w=1472&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D", "Sports"));
            productRepository.save(new Product(null, "Fitness Tracker", "Advanced fitness tracker with heart rate monitor", 79.99, 110, "https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Resistance Bands", "Set of 5 resistance bands for home workout", 24.99, 130, "https://images.unsplash.com/photo-1584735935682-2f2b69dff9d2?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8UmVzaXN0YW5jZSUyMEJhbmRzfGVufDB8fDB8fHww", "Sports"));
            productRepository.save(new Product(null, "Golf Clubs Set", "Complete golf club set with bag and accessories", 399.99, 25, "https://images.unsplash.com/photo-1535131749006-b7f58c99034b?w=400&h=400&fit=crop", "Sports"));
            productRepository.save(new Product(null, "Swimming Goggles", "Anti-fog swimming goggles, UV protection", 19.99, 140, "https://images.unsplash.com/photo-1533060629428-48484ce98a74?w=600&auto=format&fit=crop&q=60&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxzZWFyY2h8Mnx8U3dpbW1pbmclMjBHb2dnbGVzfGVufDB8fDB8fHww", "Sports"));
            productRepository.save(new Product(null, "Jump Rope", "Speed jump rope for cardio workout", 14.99, 150, "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=400&h=400&fit=crop", "Sports"));
        }
    }
}

