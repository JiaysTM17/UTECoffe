package com.utecoffe.service.impl;

import com.utecoffe.service.IdempotencyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enterprise Idempotency & Token Bucket Rate Limiting Engine.
 * Guarantees exact-once execution with TTL expiration (24h committed) and automatic
 * recovery from crashed in-flight locks (>120s stale lock timeout).
 */
@Service
public class IdempotencyServiceImpl implements IdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyServiceImpl.class);
    private static final Duration COMMITTED_TTL = Duration.ofHours(24);
    private static final Duration STALE_IN_FLIGHT_TIMEOUT = Duration.ofSeconds(120);

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.utecoffe.repository.IdempotencyKeyRepository idempotencyKeyRepository;

    private static class IdempotencyRecord {
        final String payloadHash;
        final Instant createdAt;
        volatile int httpStatus = 200;
        volatile String responsePayload;
        volatile boolean committed;

        IdempotencyRecord(String payloadHash) {
            this.payloadHash = payloadHash != null ? payloadHash : "";
            this.createdAt = Instant.now();
            this.committed = false;
        }

        boolean isExpired(Instant now) {
            Duration age = Duration.between(createdAt, now);
            return committed ? age.compareTo(COMMITTED_TTL) > 0 : age.compareTo(STALE_IN_FLIGHT_TIMEOUT) > 0;
        }
    }

    private static class TokenBucket {
        final long capacity;
        final double refillRatePerSecond;
        double currentTokens;
        long lastRefillTimestamp;

        TokenBucket(long capacity, double refillRatePerSecond) {
            this.capacity = capacity;
            this.refillRatePerSecond = refillRatePerSecond;
            this.currentTokens = capacity;
            this.lastRefillTimestamp = System.currentTimeMillis();
        }

        synchronized boolean tryConsume(int tokens) {
            refill();
            if (currentTokens >= tokens) {
                currentTokens -= tokens;
                return true;
            }
            return false;
        }

        synchronized boolean isIdleSince(long nowMs, long maxIdleMs) {
            return (nowMs - lastRefillTimestamp) > maxIdleMs;
        }

        private void refill() {
            long now = System.currentTimeMillis();
            double secondsElapsed = (now - lastRefillTimestamp) / 1000.0;
            if (secondsElapsed > 0) {
                currentTokens = Math.min(capacity, currentTokens + secondsElapsed * refillRatePerSecond);
                lastRefillTimestamp = now;
            }
        }
    }

    private final Map<String, IdempotencyRecord> idempotencyStore = new ConcurrentHashMap<>();
    private final Map<String, TokenBucket> rateLimiters = new ConcurrentHashMap<>();

    private static final long DEFAULT_BUCKET_CAPACITY = 60;
    private static final double DEFAULT_REFILL_RATE = 1.0;
    private static final int MAX_MEMORY_STORE_SIZE = 10_000;
    private static final long MIN_CLEANUP_INTERVAL_MS = 10_000L;
    private final java.util.concurrent.atomic.AtomicInteger opsCounter = new java.util.concurrent.atomic.AtomicInteger(0);
    private final java.util.concurrent.atomic.AtomicLong lastCleanupEpochMs = new java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis());

    private String normalizeKey(String key) {
        return key.length() > 200 ? computeSha256(key) : key;
    }

    private void maybeCleanup() {
        long nowMs = System.currentTimeMillis();
        long prev = lastCleanupEpochMs.get();
        if ((nowMs - prev) >= MIN_CLEANUP_INTERVAL_MS && lastCleanupEpochMs.compareAndSet(prev, nowMs)) {
            cleanupExpiredRecords();
        }
    }

    private String normalizeKey(String rawKey) {
        return rawKey.length() > 200 ? computeSha256(rawKey) : rawKey;
    }

    @Override
    public IdempotencyCheckResult checkAndLock(String idempotencyKey, String requestHash) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return IdempotencyCheckResult.acquired();
        }
        if ((opsCounter.incrementAndGet() & 255) == 0 || idempotencyStore.size() >= MAX_MEMORY_STORE_SIZE) {
            maybeCleanup();
        }
        String boundedKey = normalizeKey(idempotencyKey);

        String safeHash = requestHash != null ? requestHash : "";
        Instant now = Instant.now();

        while (true) {
            IdempotencyRecord newRecord = new IdempotencyRecord(safeHash);
            IdempotencyRecord existing = idempotencyStore.putIfAbsent(boundedKey, newRecord);

            if (existing == null) {
                log.info("Idempotency lock acquired for key: {}", boundedKey);
                return IdempotencyCheckResult.acquired();
            }

            // Evict expired committed record or stale crashed in-flight lock atomically
            if (existing.isExpired(now)) {
                if (idempotencyStore.remove(boundedKey, existing)) {
                    continue;
                }
            }

            if (!existing.payloadHash.equals(safeHash)) {
                log.warn("Idempotency conflict detected for key: {}", boundedKey);
                return IdempotencyCheckResult.conflict("IDEMPOTENCY_CONFLICT: Key was previously submitted with different payload parameters.");
            }

            if (existing.committed) {
                log.info("Returning cached idempotent response for key: {}", boundedKey);
                return IdempotencyCheckResult.cached(existing.httpStatus, existing.responsePayload);
            }

            log.warn("Concurrent in-flight duplicate request detected for key: {}", boundedKey);
            return IdempotencyCheckResult.conflict("IDEMPOTENCY_IN_FLIGHT: A request with this key is currently being processed.");
        }
    }

    @Override
    public void markSuccess(String idempotencyKey, int httpStatus, String responsePayload) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return;
        String boundedKey = normalizeKey(idempotencyKey);

        IdempotencyRecord record = idempotencyStore.get(boundedKey);
        if (record != null) {
            record.httpStatus = httpStatus;
            record.responsePayload = responsePayload;
            record.committed = true;
            log.info("Idempotency marked success for key: {}", boundedKey);
        }
    }

    @Override
    public void markFailed(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) return;
        String boundedKey = normalizeKey(idempotencyKey);
        idempotencyStore.remove(boundedKey);
        log.info("Idempotency lock released due to failure for key: {}", boundedKey);
    }

    @Override
    public boolean acquireIdempotencyLock(String key, String requestPayload) {
        if (key == null || key.isBlank()) {
            return true;
        }
        String boundedKey = normalizeKey(key);
        String hash = computeSha256(requestPayload);
        Instant now = Instant.now();
        IdempotencyRecord existing = idempotencyStore.get(boundedKey);
        if (existing != null && existing.isExpired(now)) {
            idempotencyStore.remove(boundedKey, existing);
        }

        existing = idempotencyStore.putIfAbsent(boundedKey, new IdempotencyRecord(hash));
        if (existing == null) {
            return true;
        }

        if (!existing.payloadHash.equals(hash)) {
            throw new IllegalStateException("IDEMPOTENCY_CONFLICT: Key was previously submitted with different request parameters.");
        }
        return false;
    }

    @Override
    public void commitIdempotencyResult(String key, String responsePayload) {
        if (key == null || key.isBlank()) return;
        String boundedKey = normalizeKey(key);

        IdempotencyRecord record = idempotencyStore.get(boundedKey);
        if (record != null) {
            record.responsePayload = responsePayload;
            record.committed = true;
        }
    }

    @Override
    public String getCachedResponse(String key) {
        if (key == null || key.isBlank()) return null;
        String boundedKey = normalizeKey(key);
        IdempotencyRecord record = idempotencyStore.get(boundedKey);
        if (record == null || record.isExpired(Instant.now())) {
            return null;
        }
        return record.committed ? record.responsePayload : null;
    }

    @Override
    public boolean tryAcquireRateLimitToken(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            clientId = "anonymous";
        }

        TokenBucket bucket = rateLimiters.computeIfAbsent(clientId,
                id -> new TokenBucket(DEFAULT_BUCKET_CAPACITY, DEFAULT_REFILL_RATE));

        boolean allowed = bucket.tryConsume(1);
        if (!allowed) {
            log.warn("Token Bucket rate limit exceeded for client: {}", clientId);
        }
        return allowed;
    }

    @Override
    public int cleanupExpiredRecords() {
        Instant now = Instant.now();
        int removed = 0;
        Iterator<Map.Entry<String, IdempotencyRecord>> it = idempotencyStore.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, IdempotencyRecord> e = it.next();
            if (e.getValue().isExpired(now)) {
                it.remove();
                removed++;
            }
        }
        long nowMs = System.currentTimeMillis();
        rateLimiters.entrySet().removeIf(e -> e.getValue().isIdleSince(nowMs, 30 * 60 * 1000L));
        if (idempotencyKeyRepository != null) {
            try {
                java.time.LocalDateTime cutoff = java.time.LocalDateTime.now();
                java.util.List<com.utecoffe.entity.IdempotencyKey> staleDbKeys = idempotencyKeyRepository.findAll().stream()
                        .filter(k -> k != null && k.getExpiresAt() != null && k.getExpiresAt().isBefore(cutoff))
                        .toList();
                if (!staleDbKeys.isEmpty()) {
                    idempotencyKeyRepository.deleteAll(staleDbKeys);
                    removed += staleDbKeys.size();
                }
            } catch (Exception ex) {
                log.warn("Could not prune expired DB idempotency keys: {}", ex.getMessage());
            }
        }
        return removed;
    }

    @Override
    public String computeSha256(String input) {
        if (input == null) input = "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
