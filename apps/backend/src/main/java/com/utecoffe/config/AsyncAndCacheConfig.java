package com.utecoffe.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * Configures lightweight in-memory TTL caching for read-heavy catalog queries
 * and a bounded async executor with graceful shutdown draining.
 */
@Configuration
@EnableCaching
public class AsyncAndCacheConfig {

    private static final Logger log = LoggerFactory.getLogger(AsyncAndCacheConfig.class);
    private static final long CACHE_TTL_MS = 5 * 60 * 1000L; // 5 minutes
    private static final int MAX_ENTRIES_PER_CACHE = 500;

    @Bean
    public CacheManager cacheManager() {
        return new TtlConcurrentMapCacheManager(
                CACHE_TTL_MS,
                MAX_ENTRIES_PER_CACHE,
                "catalog_products",
                "catalog_featured",
                "catalog_categories",
                "catalog_products_by_cat",
                "active_stores"
        );
    }

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("utecoffe-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(15);
        executor.setRejectedExecutionHandler((runnable, poolExecutor) ->
                log.warn("Async background executor saturated (active={}, queue={}); dropping non-critical task",
                        poolExecutor.getActiveCount(), poolExecutor.getQueue().size()));
        executor.initialize();
        return executor;
    }

    public static class TtlConcurrentMapCacheManager extends ConcurrentMapCacheManager {
        private final long ttlMs;
        private final int maxEntries;

        public TtlConcurrentMapCacheManager(long ttlMs, int maxEntries, String... cacheNames) {
            super(cacheNames);
            this.ttlMs = Math.max(1000L, ttlMs);
            this.maxEntries = Math.max(16, maxEntries);
        }

        @Override
        protected Cache createConcurrentMapCache(String name) {
            return new TtlConcurrentMapCache(name, ttlMs, maxEntries);
        }
    }

    static class TtlConcurrentMapCache extends ConcurrentMapCache {
        private final long ttlMs;
        private final int maxEntries;
        private final Map<Object, Long> expirations = new ConcurrentHashMap<>();

        TtlConcurrentMapCache(String name, long ttlMs, int maxEntries) {
            super(name, new ConcurrentHashMap<>(), true);
            this.ttlMs = ttlMs;
            this.maxEntries = maxEntries;
        }

        @Override
        protected Object lookup(Object key) {
            Long expiresAt = expirations.get(key);
            if (expiresAt != null && System.currentTimeMillis() > expiresAt) {
                super.evict(key);
                expirations.remove(key);
                return null;
            }
            return super.lookup(key);
        }

        @Override
        public void put(Object key, Object value) {
            enforceBoundsBeforePut();
            super.put(key, value);
            expirations.put(key, System.currentTimeMillis() + ttlMs);
        }

        @Override
        public ValueWrapper putIfAbsent(Object key, Object value) {
            Object existing = lookup(key);
            if (existing != null) {
                return toValueWrapper(existing);
            }
            enforceBoundsBeforePut();
            ValueWrapper wrapper = super.putIfAbsent(key, value);
            if (wrapper == null) {
                expirations.put(key, System.currentTimeMillis() + ttlMs);
            }
            return wrapper;
        }

        @Override
        public synchronized <T> T get(Object key, Callable<T> valueLoader) {
            ValueWrapper existing = get(key);
            if (existing != null) {
                @SuppressWarnings("unchecked")
                T val = (T) existing.get();
                return val;
            }
            T loaded = super.get(key, valueLoader);
            expirations.put(key, System.currentTimeMillis() + ttlMs);
            return loaded;
        }

        @Override
        public void evict(Object key) {
            expirations.remove(key);
            super.evict(key);
        }

        @Override
        public void clear() {
            expirations.clear();
            super.clear();
        }

        private void enforceBoundsBeforePut() {
            if (getNativeCache().size() >= maxEntries) {
                long now = Instant.now().toEpochMilli();
                expirations.entrySet().removeIf(entry -> {
                    if (entry.getValue() < now) {
                        super.evict(entry.getKey());
                        return true;
                    }
                    return false;
                });
                if (getNativeCache().size() >= maxEntries) {
                    clear();
                }
            }
        }
    }
}
