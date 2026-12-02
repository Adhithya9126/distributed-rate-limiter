# Distributed API Rate Limiter

Horizontally scalable HTTP rate-limiting gateway built with **Java 21 (Spring Boot 4.2)**, **Redis Lua scripting**, **Nginx**, and **Docker**.

## Architecture
## Load Test Results (k6 — 50 VUs, 15s)

| Metric | Measured Result |
|---|---|
| Total Requests | 82,542 (100% checks passed) |
| Throughput | 5,499 req/s |
| Median Latency (`p50`) | 6.56 ms |
| `p95` Latency | 20.69 ms |
| Atomic Accuracy | 3,936 allowed / 78,606 rate-limited (`429`) across 2 replicas |
| Redis Outage Behavior | Fail-Open (`X-RateLimit-Fail-Open: true`) |