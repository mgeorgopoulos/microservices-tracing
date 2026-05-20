# Microservices Tracing — Correlation ID & MDC

This project demonstrates how to trace requests **across multiple Spring Boot microservices** using a **Correlation ID** propagated via HTTP headers and surfaced in every log line through SLF4J's **Mapped Diagnostic Context (MDC)**.

---

## Architecture Overview

```
Browser / API Client
        │
        │  HTTP GET /posts
        ▼
┌─────────────────────┐        X-Correlation-ID        ┌──────────────────┐
│  posts-frontend     │  ──────────────────────────►   │  posts           │
│  (port 8080)        │       WebClient call            │  (port 8081)     │
│                     │  ◄──────────────────────────    │                  │
└─────────────────────┘                                 └──────────────────┘
```

| Service | Role |
|---|---|
| `posts-frontend` | Gateway / BFF — receives browser requests, forwards them to the backend via Spring WebClient |
| `posts` | Backend REST API — serves post data from an in-memory H2 database |

---

## What Is a Correlation ID?

A **Correlation ID** is a unique token (UUID v4) that is attached to a request at its entry point and carried through every downstream call so that all log entries belonging to the same logical operation can be identified and grouped together.

In this project the token travels as the HTTP header **`X-Correlation-ID`**.

---

## What Is MDC?

**Mapped Diagnostic Context (MDC)** is a thread-local key/value store provided by SLF4J (and Logback). Values placed in the MDC are automatically available to the logging framework's pattern encoder, so you can embed them in every log line without passing them explicitly through every method call.

In this project the Correlation ID is stored under the key **`correlationId`** and appears in every log line as `[correlationId=<uuid>]`.

---

## How It Works — Step by Step

### 1. Incoming request hits `posts-frontend`

`CorrelationIdFilter` (an `OncePerRequestFilter` with `@Order(1)`) intercepts every HTTP request **before** application code runs.

```
posts-frontend/src/main/java/…/filter/CorrelationIdFilter.java
```

```
If X-Correlation-ID header present  →  reuse it
Else                                →  generate UUID.randomUUID()

MDC.put("correlationId", correlationId)   // make it available to Logback
response.setHeader("X-Correlation-ID", correlationId)

[ invoke rest of filter chain ]

finally: MDC.remove("correlationId")      // clean up thread-local
```

Key points:
* The filter runs first (`@Order(1)`) so the MDC key is populated before any controller code logs.
* The ID is echoed back in the **response header** so callers can use it for debugging.
* The `finally` block guarantees the MDC entry is removed even if an exception occurs, preventing leakage across thread-pool reuse.

---

### 2. Outbound call to `posts` backend

When `posts-frontend` calls the `posts` service it uses Spring **WebClient**. The MDC value must be copied into the outgoing HTTP request because WebClient uses Project Reactor (non-blocking) and does not automatically inherit thread-local state.

`CorrelationIdWebClientFilter` is an `ExchangeFilterFunction` registered on the `WebClient` bean:

```
posts-frontend/src/main/java/…/filter/CorrelationIdWebClientFilter.java
```

```java
String correlationId = MDC.get("correlationId");   // read from MDC

ClientRequest outbound = ClientRequest.from(request)
        .header("X-Correlation-ID", correlationId) // inject into header
        .build();

return next.exchange(outbound);
```

> **Note on Reactor + MDC**  
> MDC is thread-local. Reactor may hand off work to a different thread.  
> The `PostsFrontEndApplication` class calls `Hooks.enableAutomaticContextPropagation()`  
> at startup so that the SLF4J/Logback MDC is automatically propagated through  
> Reactor's `Context`, making `MDC.get(...)` reliable inside reactive pipelines.

---

### 3. Backend `posts` service receives the request

`CorrelationIdFilter` in the `posts` service works identically to the one in `posts-frontend`:

```
posts/src/main/java/…/filter/CorrelationIdFilter.java
```

* Reads `X-Correlation-ID` from the incoming request (which was set by `posts-frontend`).
* Places it in `MDC` under the same key `correlationId`.
* All `PostController` log statements (e.g., `log.info("GET /api/posts/{}", id)`) automatically include the Correlation ID because Logback reads it from MDC.

---

### 4. Log output

Both services use the same Logback pattern (configured in `logback-spring.xml`):

```
%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} [correlationId=%X{correlationId}] - %msg%n
```

`%X{correlationId}` is Logback's MDC placeholder syntax. Example output across both services for a single request:

```
# posts-frontend log
2026-05-11 10:00:01 [http-nio-8080-exec-1] INFO  …LoggingController [correlationId=a1b2c3d4-…] - …

# posts log (same correlation ID)
2026-05-11 10:00:01 [http-nio-8081-exec-3] INFO  …PostController    [correlationId=a1b2c3d4-…] - GET /api/posts
```

---

## Project Structure

```
microservices-tracing/
├── posts/                          # Backend microservice (port 8081)
│   └── src/main/java/…/
│       ├── filter/
│       │   └── CorrelationIdFilter.java        # Reads/generates Correlation ID, populates MDC
│       ├── controller/
│       │   └── PostController.java             # REST endpoints — logs use MDC automatically
│       ├── service/PostService.java
│       ├── model/Post.java
│       └── repository/PostRepository.java
│   └── src/main/resources/
│       ├── application.yml                     # port 8081, H2, logging level DEBUG
│       └── logback-spring.xml                  # Logback pattern with %X{correlationId}
│
└── posts-frontend/                 # Frontend / BFF microservice (port 8080)
    └── src/main/java/…/
        ├── filter/
        │   ├── CorrelationIdFilter.java         # Same as posts — handles inbound requests
        │   └── CorrelationIdWebClientFilter.java # Propagates MDC value into WebClient header
        ├── config/
        │   └── WebClientConfig.java             # Registers CorrelationIdWebClientFilter on WebClient
        ├── client/PostClient.java               # Reactive client that calls posts service
        └── web/LoggingController.java           # Exposes /posts and /posts/{id} to callers
    └── src/main/resources/
        ├── application.yml                      # port 8080, webclient.base-url=http://localhost:8081/api
        └── logback-spring.xml                   # Same Logback pattern
```

---

## Running the Project

### Prerequisites
* Java 17+
* Gradle (wrapper included)

### Start the `posts` backend

```bash
cd posts
./gradlew bootRun
# Listening on http://localhost:8081
```

### Start the `posts-frontend` gateway

```bash
cd posts-frontend
./gradlew bootRun
# Listening on http://localhost:8080
```

### Try it out

```bash
# Request without a Correlation ID — one is generated automatically
curl -v http://localhost:8080/posts

# Request with an existing Correlation ID — propagated to the backend
curl -H "X-Correlation-ID: my-trace-id-123" http://localhost:8080/posts/1
```

Check the console output of **both** services and you will see the same `correlationId` value in every log line for the same request.

---

## Key Classes Reference

| Class | Service | Responsibility |
|---|---|---|
| `CorrelationIdFilter` | both | Servlet filter — reads/generates ID, populates MDC, sets response header |
| `CorrelationIdWebClientFilter` | posts-frontend | WebClient filter — reads MDC, injects `X-Correlation-ID` header on outbound calls |
| `WebClientConfig` | posts-frontend | Registers `CorrelationIdWebClientFilter` on the `WebClient` bean |
| `logback-spring.xml` | both | Logback config that embeds `%X{correlationId}` in every log line |

---

## Further Reading

* [SLF4J MDC documentation](https://www.slf4j.org/manual.html#mdc)
* [Logback MDC pattern](https://logback.qos.ch/manual/layouts.html#mdc)
* [Spring `OncePerRequestFilter`](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/filter/OncePerRequestFilter.html)
* [Project Reactor Context Propagation](https://projectreactor.io/docs/core/release/reference/#context.propagation)

