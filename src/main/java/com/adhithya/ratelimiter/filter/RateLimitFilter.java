package com.adhithya.ratelimiter.filter;

import com.adhithya.ratelimiter.config.QuotaConfig;
import com.adhithya.ratelimiter.config.QuotaConfig.TierQuota;
import com.adhithya.ratelimiter.service.RateLimiterService;
import com.adhithya.ratelimiter.service.RateLimiterService.RateLimitResult;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

	private final RateLimiterService rateLimiterService;
	private final QuotaConfig quotaConfig;

	public RateLimitFilter(RateLimiterService rateLimiterService, QuotaConfig quotaConfig) {
		this.rateLimiterService = rateLimiterService;
		this.quotaConfig = quotaConfig;
	}

@Override
protected boolean shouldNotFilter(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String ctx = request.getContextPath();
    return uri.startsWith(ctx + "/actuator/") || uri.equals(ctx + "/metrics/summary");
}
	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain
	) throws ServletException, IOException {
		String clientId = firstNonBlank(
				request.getHeader("X-Client-Id"),
				request.getHeader("X-Real-IP"),
				request.getRemoteAddr()
		);
		TierQuota quota = quotaConfig.resolve(request.getHeader("X-Plan-Tier"));
		RateLimitResult result = rateLimiterService.tryConsume(
				clientId,
				quota.capacity(),
				quota.refillRatePerSec()
		);

		response.setHeader("X-RateLimit-Limit", String.valueOf(quota.capacity()));
		response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));
		if (result.failOpen()) {
			response.setHeader("X-RateLimit-Fail-Open", "true");
		}

		if (!result.allowed()) {
			long retryAfterSeconds = Math.max(1, (result.retryAfterMs() + 999) / 1000);
			response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
			response.setStatus(429);
			response.setContentType("application/json");
			response.getWriter().write("{\"error\":\"rate limit exceeded\"}");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private String firstNonBlank(String... values) {
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				return value.trim();
			}
		}
		return "unknown";
	}
}
