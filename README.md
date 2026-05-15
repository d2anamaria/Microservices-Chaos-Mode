# Microservices Chaos Mode

A simplified distributed system built with Spring Boot that demonstrates resiliency patterns in a microservices architecture.

## [ Architecture ]

Client  
↓  
API Gateway :8080  
↓  
Movie Service :8081  
↓  
Recommendation Service :8082  

## [ Services ]

### API Gateway
Routes requests to the Movie Service and returns a fallback response if the service is unavailable.

### Movie Service
- Fetches movie data from a local JSON database
- Calls the Recommendation Service for similar movies
- Implements:
  - strict 1.5s timeout
  - graceful degradation
  - circuit breaker
  - optional cache fallback

### Recommendation Service
Returns recommended movie IDs.

Chaos mode can simulate:
- random HTTP 503 failures
- latency spikes between 3–10 seconds



## [ Features ]

### - Circuit Breaker (`CLOSED`, `OPEN`, `HALF_OPEN`) -
Prevents cascading failures when the Recommendation Service becomes slow or unavailable.

- `CLOSED` → normal operation, requests are forwarded normally
- `OPEN` → requests are blocked temporarily and fallback data is returned immediately
- `HALF_OPEN` → the system tests if the Recommendation Service has recovered

This improves system stability and prevents the Movie Service from wasting resources waiting on failing requests.

### - Graceful Fallback -
If the Recommendation Service fails or times out, the system returns hardcoded trending movies instead of an error page.

This ensures the application still provides useful responses and never appears completely broken to the user.

### - Strict Timeouts -
The Movie Service uses a strict 1.5-second timeout when calling the Recommendation Service.

This prevents requests from hanging indefinitely during latency spikes or network issues and keeps the application responsive.

### - Chaos Engineering Simulation -
The Recommendation Service includes a runtime chaos mode controlled through an environment variable.

When enabled, it randomly introduces:
- HTTP 503 failures
- artificial latency between 3–10 seconds

This allows testing how resilient the system is under unstable conditions.

### - Optional Recommendation Cache -
Previously successful recommendation results can be cached and reused if the Recommendation Service becomes unavailable later.

This improves fault tolerance and allows the system to continue serving meaningful recommendations even during failures.



## [ Environment Variables ]

Enable chaos mode (Recommendation Service)  : CHAOS_MODE=true

Enable cache fallback (Movie Service)       : CACHE_ENABLED=true