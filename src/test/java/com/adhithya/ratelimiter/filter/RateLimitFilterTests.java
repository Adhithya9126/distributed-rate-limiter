package com.adhithya.ratelimiter.filter;

import com.adhithya.ratelimiter.config.QuotaConfig;
import com.adhithya.ratelimiter.service.RateLimiterService;
import com.adhithya.ratelimiter.service.RateLimiterService.RateLimitResult;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitFilterTests {

    @Test
    void allowedRequestContinuesWithTierQuotaHeaders() throws Exception {
        RateLimiterService rateLimiterService = mock(RateLimiterService.class);
        RateLimitFilter filter = new RateLimitFilter(rateLimiterService, new QuotaConfig());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/resource");
        request.addHeader("X-Client-Id", "client-123");
        request.addHeader("X-Plan-Tier", "pro");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(rateLimiterService.tryConsume("client-123", 100, 20.0))
                .thenReturn(new RateLimitResult(true, 99, 0, false));

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertEquals("100", response.getHeader("X-RateLimit-Limit"));
        assertEquals("99", response.getHeader("X-RateLimit-Remaining"));
        assertNull(response.getHeader("X-RateLimit-Fail-Open"));
    }

    @Test
    void exhaustedBucketReturns429AndRetryAfter() throws Exception {
        RateLimiterService rateLimiterService = mock(RateLimiterService.class);
        RateLimitFilter filter = new RateLimitFilter(rateLimiterService, new QuotaConfig());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/resource");
        request.addHeader("X-Client-Id", "client-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(rateLimiterService.tryConsume("client-123", 10, 2.0))
                .thenReturn(new RateLimitResult(false, 0, 1500, false));

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        assertEquals(429, response.getStatus());
        assertEquals("2", response.getHeader("Retry-After"));
        assertEquals("application/json", response.getContentType());
    }
}