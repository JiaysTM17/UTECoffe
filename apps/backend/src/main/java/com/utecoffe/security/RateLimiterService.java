package com.utecoffe.security;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * High-performance enterprise Token Bucket Rate Limiter with Idle-Bucket Eviction
 * and O(1) cleanup throttling under burst/DDoS traffic.
 */
@Service
public class RateLimiterService {

    private static final long IDLE_EVICTION_NANOS = 30L * 60L * 1_000_000_000L; // 30 minutes
    private static final long MIN_CLEANUP_INTERVAL_NANOS = 10L * 1_000_000_000L; // 10 seconds
    private static final int MAX_BUCKETS = 10_000;
    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicInteger acquireCounter = new AtomicInteger(0);
    private final AtomicLong lastCleanupNanos = new AtomicLong(System.nanoTime());

    public record AcquireResult(boolean allowed, int remainingTokens, long retryAfterSeconds) {}

    public static class TokenBucket {
        private final double capacity;
        private final double refillRatePerSecond;
        private double availableTokens;
        private long lastRefillNanos;

        public TokenBucket(double capacity, double refillRatePerSecond) {
            double safeCap = (Double.isFinite(capacity) && capacity > 0.0) ? capacity : 1.0;
            double safeRate = (Double.isFinite(refillRatePerSecond) && refillRatePerSecond > 0.0) ? refillRatePerSecond : 0.01;
            this.capacity = Math.max(1.0, safeCap);
            this.refillRatePerSecond = Math.max(0.01, safeRate);
            this.availableTokens = this.capacity;
            this.lastRefillNanos = System.nanoTime();
        }

        public synchronized boolean tryConsume(double tokens) {
            return tryConsumeWithMeta(tokens).allowed();
        }

        public synchronized AcquireResult tryConsumeWithMeta(double tokens) {
            refill();
            if (availableTokens >= tokens) {
                availableTokens -= tokens;
                return new AcquireResult(true, (int) Math.floor(availableTokens), 0L);
            }
            double deficit = tokens - availableTokens;
            long retryAfterSec = Math.max(1L, (long) Math.ceil(deficit / refillRatePerSecond));
            return new AcquireResult(false, 0, retryAfterSec);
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
        return tryAcquireWithMeta(key, capacity, refillPerSecond).allowed();
    }

    public AcquireResult tryAcquireWithMeta(String key, double capacity, double refillPerSecond) {
        if (key == null || key.isEmpty()) {
            return new AcquireResult(true, (int) capacity, 0L);
        }
        long now = System.nanoTime();
        long prevCleanup = lastCleanupNanos.get();
        if (((acquireCounter.incrementAndGet() & 255) == 0 || buckets.size() >= MAX_BUCKETS)
                && (now - prevCleanup) >= MIN_CLEANUP_INTERVAL_NANOS
                && lastCleanupNanos.compareAndSet(prevCleanup, now)) {
            cleanup();
        }
        if (buckets.size() >= MAX_BUCKETS && !buckets.containsKey(key)) {
            return new AcquireResult(false, 0, 5L);
        }
        TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(capacity, refillPerSecond));
        return bucket.tryConsumeWithMeta(1.0);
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
