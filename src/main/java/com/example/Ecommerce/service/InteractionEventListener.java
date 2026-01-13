package com.example.Ecommerce.service;

import com.example.Ecommerce.model.UserInteraction;
import com.example.Ecommerce.service.mahout.MahoutDataModelRefreshService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Event listener for user interactions
 * Triggers Mahout data model refresh when significant interactions occur
 * 
 * This ensures recommendations stay up-to-date as users interact with products
 */
@Component
public class InteractionEventListener {
    
    private static final Logger logger = LoggerFactory.getLogger(InteractionEventListener.class);
    
    @Autowired(required = false)
    private MahoutDataModelRefreshService refreshService;
    
    private volatile long lastRefreshTime = 0;
    private static final long MIN_REFRESH_INTERVAL_MS = 300000; // 5 minutes minimum between refreshes
    
    /**
     * Listen for user interaction events
     * Triggers Mahout refresh after significant interactions (purchases, ratings)
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleUserInteraction(UserInteraction interaction) {
        if (refreshService == null) {
            return;
        }
        
        // Refresh for significant interactions: PURCHASE, RATING, and CART_ADD
        // CART_ADD is important because it indicates strong user interest
        String interactionType = interaction.getInteractionType();
        if (!"PURCHASE".equals(interactionType) && !"RATING".equals(interactionType) 
            && !"CART_ADD".equals(interactionType)) {
            return; // Skip views only
        }
        
        // Throttle refreshes (max once per 5 minutes)
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastRefreshTime < MIN_REFRESH_INTERVAL_MS) {
            logger.debug("Skipping Mahout refresh (too soon since last refresh)");
            return;
        }
        
        try {
            logger.info("Significant interaction detected ({}), triggering Mahout refresh", interactionType);
            refreshService.forceRefresh();
            lastRefreshTime = currentTime;
        } catch (Exception e) {
            logger.error("Error refreshing Mahout data model after interaction", e);
        }
    }
}

