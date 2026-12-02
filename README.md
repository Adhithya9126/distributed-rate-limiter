# Distributed Rate Limiter

Spring Boot gateway with an atomic Redis token bucket, per-tier quotas, and two application instances behind Nginx.

## Run with Docker Compose

```powershell
docker compose up --build
```

Send a request through Nginx:

```powershell
curl.exe -i http://localhost:8080/api/resource -H "X-Client-Id: demo-client" -H "X-Plan-Tier: pro"
```

The supported tiers are `free` (10-token capacity, 2 tokens/second), `pro` (100, 20/second), and `enterprise` (1000, 200/second). Missing or unknown tiers use `free`. Allowed responses include `X-RateLimit-Limit` and `X-RateLimit-Remaining`; rejected requests return `429` and `Retry-After`.

## Run Tests

```powershell
./mvnw.cmd clean test
```

## Trust Boundary

This sample does not authenticate callers. `X-Client-Id` and `X-Plan-Tier` are trusted inputs in the demo and can be forged by direct clients. Before public deployment, put an authenticated gateway in front of this service and have it overwrite these headers using the authenticated client identity and plan. Redis failures currently fail open, and the response marks that case with `X-RateLimit-Fail-Open: true`.