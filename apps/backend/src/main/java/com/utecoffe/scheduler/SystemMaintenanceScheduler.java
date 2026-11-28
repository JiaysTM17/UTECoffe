package com.utecoffe.scheduler;

import com.utecoffe.security.RateLimiterService;
import com.utecoffe.service.TableReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Enterprise Background Worker & Automated Task Maintenance.
 * Handles auto-cancellation of no-show table reservations,
 * evicts stale rate-limiting token buckets, and ensures system cleanliness.
 */
@Component
public class SystemMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(SystemMaintenanceScheduler.class);

    private final TableReservationService tableReservationService;
    private final RateLimiterService rateLimiterService;

    @Autowired(required = false)
    private com.utecoffe.service.IdempotencyService idempotencyService;

    @Autowired(required = false)
    private com.utecoffe.service.OrderService orderService;

    @Autowired
    public SystemMaintenanceScheduler(TableReservationService tableReservationService,
                                      RateLimiterService rateLimiterService) {
        this.tableReservationService = tableReservationService;
        this.rateLimiterService = rateLimiterService;
    }

    /**
     * Runs every 10 minutes (600,000 ms).
     * Automatically scans and cancels overdue table reservations (> 30 mins after reservation time)
     * and expires abandoned unpaid online-gateway orders (> 30 mins).
     */
    @Scheduled(fixedRate = 600000, initialDelay = 60000)
    public void sweepOverdueReservations() {
        try {
            int expiredCount = tableReservationService.autoExpireOverdueReservations();
            if (expiredCount > 0) {
                log.info("SystemMaintenance: Auto-expired {} overdue table reservations (No-show)", expiredCount);
            }
            if (orderService != null) {
                int expiredOrders = orderService.autoExpireStaleUnpaidOrders(30);
                if (expiredOrders > 0) {
                    log.info("SystemMaintenance: Auto-expired {} abandoned unpaid gateway orders", expiredOrders);
                }
            }
        } catch (Exception e) {
            log.error("SystemMaintenance: Error sweeping overdue reservations/orders: {}", e.getMessage());
        }
    }

    /**
     * Runs every 1 hour (3,600,000 ms).
     * Cleans up stale token buckets and expired idempotency records.
     */
    @Scheduled(fixedRate = 3600000, initialDelay = 120000)
    public void cleanupRateLimiterBuckets() {
        try {
            rateLimiterService.cleanup();
            if (idempotencyService != null) {
                idempotencyService.cleanupExpiredRecords();
            }
            log.info("SystemMaintenance: Cleaned up expired rate-limiter token buckets & idempotency cache");
        } catch (Exception e) {
            log.error("SystemMaintenance: Error cleaning rate limiter buckets: {}", e.getMessage());
        }
    }
}
