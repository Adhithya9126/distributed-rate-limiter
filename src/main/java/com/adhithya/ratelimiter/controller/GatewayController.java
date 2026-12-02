package com.adhithya.ratelimiter.controller;

import com.adhithya.ratelimiter.service.RateLimiterService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Map;

@RestController
public class GatewayController {

    private final RateLimiterService rateLimiterService;

    public GatewayController(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @GetMapping({"/", "/api/resource"})
    public Map<String, String> resource() {
        return Map.of(
                "message", "Request accepted",
                "served_by_instance", resolveHostname()
        );
    }

    @GetMapping("/metrics/summary")
    public Map<String, Long> metricsSummary() {
        return Map.of("fail_open_events", rateLimiterService.getFailOpenCount());
    }

    private String resolveHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "unknown-instance";
        }
    }
}