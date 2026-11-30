package com.utecoffe.security;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * High-performance enterprise Token Bucket Rate Limiter with Idle-Bucket Eviction.
 * Prevents API abuse, DDoS, credential stuffing, and duplicate rapid submissions.
 */
@Service
public class RateLimiterService {

    private static final long IDLE_EVICTION_NANOS = 30L * 60L * 1_000_000_000L; // 30 minutes
    private static final int MAX_BUCKETS = 10_000;
    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicInteger acquireCounter = new AtomicInteger(0);

    public static class TokenBucket {
        private final double capacity;
        private final double refillRatePerSecond;
        private double availableTokens;
        private long lastRefillNanos;

        public TokenBucket(double capacity, double refillRatePerSecond) {
            this.capacity = Math.max(1.0, capacity);
            this.refillRatePerSecond = Math.max(0.01, refillRatePerSecond);
            this.availableTokens = this.capacity;
            this.lastRefillNanos = System.nanoTime();
        }

        public synchronized boolean tryConsume(double tokens) {
            refill();
            if (availableTokens >= tokens) {
                availableTokens -= tokens;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.nanoTime();
            double secondsElapsed = (now - lastRefillNanos) / 1_000_000_000.0;
            if (secondsElapsed > 0) {
                availableTokens = Math.min(capacity, availableTokens + (secondsElapsed * refillRatePerSecond));
                lastRefillNanos = now;
            }
        }

        public synchronized double getAvailableTokens() {
            refill();
            return availableTokens;
        }

        public synchronized boolean isIdle(long nowNanos, long thresholdNanos) {
            return (nowNanos - lastRefillNanos) > thresholdNanos;
        }
    }

    public boolean tryAcquire(String key, double capacity, double refillPerSecond) {
        if (key == null || key.isEmpty()) return true;
        if ((acquireCounter.incrementAndGet() & 255) == 0 || buckets.size() >= MAX_BUCKETS) {
            cleanup();
        }
        if (buckets.size() >= MAX_BUCKETS && !buckets.containsKey(key)) {
            return false;
        }
        TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(capacity, refillPerSecond));
        return bucket.tryConsume(1.0);
    }

    public int activeBucketCount() {
        return buckets.size();
    }

    /**
     * Evicts only stale/idle buckets (> 30 minutes inactive) so active rate-limited attackers remain throttled.
     */
    public void cleanup() {
        long now = System.nanoTime();
        buckets.entrySet().removeIf(entry -> entry.getValue().isIdle(now, IDLE_EVICTION_NANOS));
    }
}
