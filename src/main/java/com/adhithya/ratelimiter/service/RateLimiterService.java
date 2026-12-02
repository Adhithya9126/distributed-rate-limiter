package com.adhithya.ratelimiter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RateLimiterService {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);
    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List<?>> tokenBucketScript;
    private final AtomicLong failOpenCounter = new AtomicLong(0);

    public record RateLimitResult(boolean allowed, long remaining, long retryAfterMs, boolean failOpen) {}

    public RateLimiterService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.tokenBucketScript = new DefaultRedisScript<>();
        this.tokenBucketScript.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.tokenBucketScript.setResultType(listResultType());
    }

    public RateLimitResult tryConsume(String clientId, int capacity, double refillRatePerSec) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("clientId must not be blank");
        }
        if (capacity <= 0 || !Double.isFinite(refillRatePerSec) || refillRatePerSec <= 0) {
            throw new IllegalArgumentException("capacity and refill rate must be positive");
        }

        String key = "rate_limit:" + clientId;

        try {
            List<?> response = redisTemplate.execute(
                    tokenBucketScript,
                    List.of(key),
                    String.valueOf(capacity),
                    String.valueOf(refillRatePerSec),
                    "1"
            );

            if (response == null || response.size() < 3) {
                return failOpen(clientId, capacity, "Empty Redis Lua response");
            }

            boolean allowed = asLong(response.get(0)) == 1L;
            long remaining = asLong(response.get(1));
            long retryAfterMs = asLong(response.get(2));

            return new RateLimitResult(allowed, remaining, retryAfterMs, false);
        } catch (Exception ex) {
            return failOpen(clientId, capacity, ex.toString());
        }
    }

    private long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    @SuppressWarnings("unchecked")
    private Class<List<?>> listResultType() {
        return (Class<List<?>>) (Class<?>) List.class;
    }

    private RateLimitResult failOpen(String clientId, int capacity, String reason) {
        long count = failOpenCounter.incrementAndGet();
        log.warn("Redis unavailable for client={} (failOpenCount={}): {}", clientId, count, reason);
        return new RateLimitResult(true, capacity, 0, true);
    }

    public long getFailOpenCount() {
        return failOpenCounter.get();
    }
}