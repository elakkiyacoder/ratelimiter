# ratelimiter
Distributed rate limiter in Java and Spring Boot. Redis + Lua for atomic token bucket and sliding window checks across multiple nodes, with fail-open fallback and circuit breaker.

# Distributed Rate Limiter

A distributed rate limiter built with **Java 21, Spring Boot, and Redis**. It enforces request limits consistently across multiple application instances using atomic Lua scripts, and it keeps working when Redis fails.

> **Status:** In development. See the [roadmap](#roadmap) for what's done.

## Why this project

With a single server, a rate limiter can keep counters in memory. With several servers behind a load balancer, each has its own memory, so a client can send the full limit to every server. This project solves that with shared state in Redis, and addresses the problems that come with it:

- **Race conditions** in check-then-update logic (fixed with atomic Lua scripts)
- **Clock skew** between servers (Redis `TIME` is the single time source)
- **Redis outages** (configurable fail-open/fail-closed, circuit breaker, local fallback)

## Features

- Pluggable algorithms behind one `RateLimiter` interface
  - Token bucket
  - Sliding window counter
- In-memory and Redis-backed implementations
- Atomic Redis operations via Lua
- HTTP filter returning `429 Too Many Requests` with `Retry-After` and `X-RateLimit-*` headers
- Per-key rules (capacity, refill rate, algorithm), updated at runtime
- Resilience: Redis timeouts, circuit breaker, local fallback limiter
- Metrics and health via Spring Boot Actuator and Micrometer
- Docker Compose setup: 3 app instances, nginx, Redis

## Architecture

```
Client --> nginx (load balancer)
              |-- App instance 1 --\
              |-- App instance 2 ---+--> Redis (shared state, Lua scripts)
              |-- App instance 3 --/
```

_A proper diagram will go here (draw.io or Excalidraw export)._

## Tech stack

| Purpose | Tool |
|---|---|
| Language / framework | Java 21, Spring Boot 3.x, Maven |
| Shared state | Redis 7 (Lettuce client) |
| Atomic operations | Redis Lua scripts |
| Resilience | Resilience4j |
| Testing | JUnit 5, Testcontainers |
| Load testing | k6 |
| Deployment | Docker, Docker Compose, nginx |

## Getting started

### Prerequisites
- JDK 21
- Docker

### Run locally
```bash
# start Redis
docker run -d --name redis -p 6379:6379 redis:7

# start the app
./mvnw spring-boot:run
```

Check health: http://localhost:8080/actuator/health

### Run the full setup (3 instances + nginx + Redis)
```bash
docker compose up --build
```
_Coming in Week 3._

## API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/ratelimit/check` | Check a key against its limit |
| PUT | `/api/config/{key}` | Create or update a rule |

_Details and examples will be added as endpoints are built._

## Design decisions

See [DESIGN.md](DESIGN.md) for algorithm tradeoffs, fail-open vs. fail-closed, and why Lua scripts are used.

## Testing

```bash
./mvnw test
```

Includes unit tests, concurrency tests, and Testcontainers integration tests against a real Redis.

## Benchmarks

_To be filled in with measured results (throughput, p99 latency, over-admission rate), including the test setup and how to reproduce it._

## Roadmap

- [x] Project setup
- [x] `RateLimiter` interface and result type
- [x] In-memory token bucket
- [x] Sliding window counter
- [x] HTTP filter with 429 and headers
- [ ] Redis + Lua implementations
- [ ] Race condition test (naive vs. Lua)
- [ ] Per-key rule configuration
- [ ] Fail-open / fail-closed, circuit breaker, local fallback
- [ ] Docker Compose (3 instances + nginx)
- [ ] k6 load tests and recorded results
- [ ] Metrics

## Acknowledgements

Algorithm descriptions follow the rate limiter chapter in *System Design Interview* by Alex Xu.
