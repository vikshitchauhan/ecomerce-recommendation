package com.example.Ecommerce.service;

import com.example.Ecommerce.model.Order;
import com.example.Ecommerce.model.OrderItem;
import com.example.Ecommerce.model.Product;
import com.example.Ecommerce.repository.OrderRepository;
import com.example.Ecommerce.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for calculating and retrieving best-selling products
 * 
 * Best-selling products are determined by:
 * - Total quantity sold (all-time)
 * - Total revenue generated
 * - Purchase frequency
 */
@Service
public class BestSellingProductService {
    
    private static final Logger logger = LoggerFactory.getLogger(BestSellingProductService.class);
    
    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    /**
     * Get best-selling products based on total quantity sold
     * 
     * @param limit Number of products to return
     * @return List of best-selling products sorted by total sales
     */
    public List<Product> getBestSellingProducts(int limit) {
        List<Order> allOrders = orderRepository.findAll();
        
        if (allOrders.isEmpty()) {
            logger.debug("No orders found, returning empty best-selling products");
            return Collections.emptyList();
        }
        
        // Calculate total quantity sold per product
        Map<Long, Long> productSales = allOrders.stream()
            .flatMap(order -> order.getOrderItems().stream())
            .collect(Collectors.groupingBy(
                item -> item.getProduct().getId(),
                Collectors.summingLong(OrderItem::getQuantity)
            ));
        
        // Sort by sales quantity and get top products
        List<Product> bestSelling = productSales.entrySet().stream()
            .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
            .map(entry -> productRepository.findById(entry.getKey()).orElse(null))
            .filter(Objects::nonNull)
            .filter(p -> p.getStock() > 0) // Only in-stock products
            .limit(limit)
            .collect(Collectors.toList());
        
        logger.debug("Found {} best-selling products", bestSelling.size());
        return bestSelling;
    }
    
    /**
     * Get best-selling products by category
     */
    public List<Product> getBestSellingProductsByCategory(String category, int limit) {
        List<Product> allBestSelling = getBestSellingProducts(limit * 2);
        return allBestSelling.stream()
            .filter(p -> p.getCategory().equalsIgnoreCase(category))
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Get best-selling products with sales statistics
     * 
     * @param limit Number of products to return
     * @return Map of Product -> total quantity sold
     */
    public Map<Product, Long> getBestSellingProductsWithStats(int limit) {
        List<Order> allOrders = orderRepository.findAll();
        
        if (allOrders.isEmpty()) {
            return Collections.emptyMap();
        }
        
        // Calculate total quantity sold per product
        Map<Long, Long> productSales = allOrders.stream()
            .flatMap(order -> order.getOrderItems().stream())
            .collect(Collectors.groupingBy(
                item -> item.getProduct().getId(),
                Collectors.summingLong(OrderItem::getQuantity)
            ));
        
        // Get products and create map
        Map<Product, Long> result = new LinkedHashMap<>();
        productSales.entrySet().stream()
            .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
            .limit(limit)
            .forEach(entry -> {
                Product product = productRepository.findById(entry.getKey()).orElse(null);
                if (product != null && product.getStock() > 0) {
                    result.put(product, entry.getValue());
                }
            });
        
        return result;
    }
    
    /**
     * Calculate sales score for a specific product
     * 
     * @param productId Product ID
     * @return Sales score (0.0 to 1.0), normalized
     */
    public double calculateSalesScore(Long productId) {
        List<Order> allOrders = orderRepository.findAll();
        
        if (allOrders.isEmpty()) {
            return 0.0;
        }
        
        // Calculate total purchases for this product
        long productSales = allOrders.stream()
            .flatMap(order -> order.getOrderItems().stream())
            .filter(item -> item.getProduct().getId().equals(productId))
            .mapToLong(OrderItem::getQuantity)
            .sum();
        
        // Calculate max sales across all products for normalization
        Map<Long, Long> allProductSales = allOrders.stream()
            .flatMap(order -> order.getOrderItems().stream())
            .collect(Collectors.groupingBy(
                item -> item.getProduct().getId(),
                Collectors.summingLong(OrderItem::getQuantity)
            ));
        
        if (allProductSales.isEmpty()) {
            return 0.0;
        }
        
        long maxSales = allProductSales.values().stream()
            .mapToLong(Long::longValue)
            .max()
            .orElse(1L);
        
        // Normalize to 0.0-1.0 range with log scaling
        double rawScore = (double) productSales / maxSales;
        return Math.log1p(rawScore * 10) / Math.log1p(10);
    }
}

