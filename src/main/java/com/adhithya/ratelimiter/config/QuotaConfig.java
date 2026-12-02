package com.adhithya.ratelimiter.config;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;

@Component
public class QuotaConfig {

    public record TierQuota(int capacity, double refillRatePerSec) {}

    private static final Map<String, TierQuota> TIERS = Map.of(
            "free", new TierQuota(10, 2.0),
            "pro", new TierQuota(100, 20.0),
            "enterprise", new TierQuota(1000, 200.0)
    );

    public TierQuota resolve(String tierHeader) {
        if (tierHeader == null || tierHeader.isBlank()) {
            return TIERS.get("free");
        }
        return TIERS.getOrDefault(tierHeader.trim().toLowerCase(Locale.ROOT), TIERS.get("free"));
    }
}