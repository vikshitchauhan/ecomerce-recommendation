package com.example.Ecommerce.service.mahout;

import org.apache.mahout.cf.taste.common.TasteException;
import org.apache.mahout.cf.taste.model.DataModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Service for managing Mahout DataModel refresh
 * Handles periodic updates and caching
 */
@Service
public class MahoutDataModelRefreshService {
    
    private static final Logger logger = LoggerFactory.getLogger(MahoutDataModelRefreshService.class);
    
    @Autowired
    private MahoutDataModelBuilder dataModelBuilder;
    
    private volatile DataModel currentDataModel;
    private volatile LocalDateTime lastRefreshTime;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    
    /**
     * Get current DataModel, refresh if needed
     */
    public DataModel getCurrentDataModel() {
        lock.readLock().lock();
        try {
            if (currentDataModel == null || shouldRefresh()) {
                lock.readLock().unlock();
                lock.writeLock().lock();
                try {
                    // Double-check after acquiring write lock
                    if (currentDataModel == null || shouldRefresh()) {
                        refreshDataModel();
                    }
                } finally {
                    lock.writeLock().unlock();
                    lock.readLock().lock();
                }
            }
            return currentDataModel;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Scheduled refresh - runs daily at 2 AM
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledRefresh() {
        logger.info("Scheduled DataModel refresh started");
        refreshDataModel();
    }
    
    /**
     * Force immediate refresh
     */
    public void forceRefresh() {
        logger.info("Force refresh of DataModel requested");
        refreshDataModel();
    }
    
    /**
     * Refresh DataModel from database
     */
    private void refreshDataModel() {
        lock.writeLock().lock();
        try {
            logger.info("Building new Mahout DataModel...");
            DataModel newModel = dataModelBuilder.buildDataModel();
            
            currentDataModel = newModel;
            lastRefreshTime = LocalDateTime.now();
            
            Map<String, Object> stats = dataModelBuilder.getDataModelStats(newModel);
            logger.info("DataModel refresh completed successfully. Stats: {}", stats);
            
        } catch (IOException | TasteException e) {
            logger.error("Failed to refresh DataModel", e);
            // Keep old model if refresh fails
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Check if DataModel should be refreshed
     * Refresh if older than 24 hours
     */
    private boolean shouldRefresh() {
        if (lastRefreshTime == null) {
            return true;
        }
        return lastRefreshTime.isBefore(LocalDateTime.now().minusHours(24));
    }
    
    /**
     * Get last refresh time
     */
    public LocalDateTime getLastRefreshTime() {
        return lastRefreshTime;
    }
    
    /**
     * Get DataModel statistics
     */
    public Map<String, Object> getStats() {
        DataModel model = getCurrentDataModel();
        return dataModelBuilder.getDataModelStats(model);
    }
}



