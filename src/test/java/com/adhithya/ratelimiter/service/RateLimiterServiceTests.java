package com.adhithya.ratelimiter.service;

import com.adhithya.ratelimiter.service.RateLimiterService.RateLimitResult;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class RateLimiterServiceTests {

    @Test
    void allowsRequestWhenLuaReturnsAllowed() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        doReturn(List.of(1L, 9L, 0L))
                .when(redis)
                .execute(any(), eq(List.of("rate_limit:client-1")), eq("10"), eq("2.0"), eq("1"));

        RateLimiterService service = new RateLimiterService(redis);
        RateLimitResult result = service.tryConsume("client-1", 10, 2.0);

        assertTrue(result.allowed());
        assertEquals(9L, result.remaining());
        assertEquals(0L, result.retryAfterMs());
        assertFalse(result.failOpen());
    }

    @Test
    void rejectsRequestWhenBucketIsExhausted() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        doReturn(List.of(0L, 0L, 500L))
                .when(redis)
                .execute(any(), eq(List.of("rate_limit:client-1")), eq("10"), eq("2.0"), eq("1"));

        RateLimiterService service = new RateLimiterService(redis);
        RateLimitResult result = service.tryConsume("client-1", 10, 2.0);

        assertFalse(result.allowed());
        assertEquals(0L, result.remaining());
        assertEquals(500L, result.retryAfterMs());
        assertFalse(result.failOpen());
    }

    @Test
    void failsOpenAndIncrementsCounterWhenRedisThrows() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        doThrow(new RedisConnectionFailureException("Redis down"))
                .when(redis)
                .execute(any(), eq(List.of("rate_limit:client-1")), eq("10"), eq("2.0"), eq("1"));

        RateLimiterService service = new RateLimiterService(redis);
        RateLimitResult result = service.tryConsume("client-1", 10, 2.0);

        assertTrue(result.allowed());
        assertTrue(result.failOpen());
        assertEquals(10L, result.remaining());
        assertEquals(1L, service.getFailOpenCount());
    }

    @Test
    void rejectsBlankClientOrInvalidQuotaArguments() {
        RateLimiterService service = new RateLimiterService(mock(StringRedisTemplate.class));

        assertThrows(IllegalArgumentException.class, () -> service.tryConsume("   ", 10, 2.0));
        assertThrows(IllegalArgumentException.class, () -> service.tryConsume("client-1", 0, 2.0));
        assertThrows(IllegalArgumentException.class, () -> service.tryConsume("client-1", 10, -1.0));
    }
}