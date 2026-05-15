# Inso ELS — Java SDK

Official Java SDK for the **Error Logs Service (ELS)**. Async batching,
retry with exponential backoff, disk-based buffering, Spring Boot 3 starter,
SLF4J/Logback appender — wire-compatible with the
[Go](https://github.com/official-inso/els-go) and
[C#](https://github.com/official-inso/els-csharp) SDKs.

[Русская версия](README_RU.md)

## What you get

ELS ships with a built-in admin dashboard. Every event captured from your
Java application shows up there with full-text search, faceted filtering,
AI-assisted diagnosis, and version-aware regression detection.

| | |
|---|---|
| ![Logs list](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/01-error-logs-list.png) | ![Event detail](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/02-event-detail-info.png) |
| Virtual table with facet sidebar (app, env, **version**, source, level, browser, IP, category). | Full event metadata: timestamps, geo, env, **app version**, fingerprint, session. |
| ![AI diagnosis](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/03-error-detail-ai.png) | ![Analytics](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/04-analytics-dashboard.png) |
| Stack trace + AI diagnosis: what broke, where, how to fix. | Timeline, donuts, **version regressions** widget. |

## Packages

All artifacts are published to Maven Central under the verified group
`io.github.official-inso`.

| Artifact | What it is |
|---|---|
| `io.github.official-inso:els-core` | Core SDK: client, options, batching worker, transport, disk buffer. Zero runtime dependencies. |
| `io.github.official-inso:els-spring-boot-starter` | Spring Boot 3 auto-configuration + MVC exception resolver + Actuator health indicator. |
| `io.github.official-inso:els-slf4j` | Logback appender that routes SLF4J calls to ELS. |

## Install

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("io.github.official-inso:els-core:0.1.0")
    implementation("io.github.official-inso:els-spring-boot-starter:0.1.0") // optional
    implementation("io.github.official-inso:els-slf4j:0.1.0")                // optional
}
```

### Gradle (Groovy DSL)

```groovy
dependencies {
    implementation 'io.github.official-inso:els-core:0.1.0'
    implementation 'io.github.official-inso:els-spring-boot-starter:0.1.0'
    implementation 'io.github.official-inso:els-slf4j:0.1.0'
}
```

### Maven

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-core</artifactId>
    <version>0.1.0</version>
</dependency>
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-slf4j</artifactId>
    <version>0.1.0</version>
</dependency>
```

**Minimum requirements:** JDK 17 (core), Spring Boot 3.x (starter).

## Quick start

### Plain Java

```java
try (ElsClient client = ElsClient.builder()
        .endpoint("https://api.insoweb.ru/els")
        .apiKey(System.getenv("ELS_API_KEY"))
        .appSlug("my-service")
        .deploymentEnv("PRODUCTION")
        .build()) {

    try {
        doWork();
    } catch (Exception ex) {
        client.captureError(ex, "/api/users");
    }

    client.flushAsync().join();
}
```

### Spring Boot 3

`application.yml`:

```yaml
els:
  endpoint: https://api.insoweb.ru/els
  api-key: ${ELS_API_KEY:}
  app-slug: my-service
  min-level: warning
  max-buffer-file-size: 100MB
```

Inject the auto-configured client wherever you need it:

```java
@RestController
class OrdersController {
    private final ElsClient els;
    OrdersController(ElsClient els) { this.els = els; }

    @GetMapping("/orders/{id}")
    String byId(@PathVariable long id) {
        els.captureMessage("order viewed", ElsLevel.INFO, "/orders");
        return "Order #" + id;
    }
}
```

Uncaught exceptions are captured automatically by the starter's
`HandlerExceptionResolver`. Server health appears at
`/actuator/health` (`elsHealthIndicator`).

### SLF4J / Logback

```java
ElsAppender appender = new ElsAppender();
appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
appender.setClient(elsClient);
appender.setMinLevel(ElsLevel.WARNING);
appender.start();
((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(appender);

// Existing SLF4J calls auto-capture:
logger.error("user {} failed", userId, throwable);
```

## When to use `Els` static facade vs DI

| Scenario | Use |
|---|---|
| Spring Boot / Quarkus / anything with `ApplicationContext` | DI — inject `ElsClient` |
| Console scripts, glue code, batch jobs without DI | `Els.init(opts)` + `Els.captureError(...)` |
| Libraries that should not impose lifetime / DI choices on consumers | Take `ElsClient` as a constructor parameter |

## Features

- **Async batching** with configurable size and interval.
- **Retry with exponential backoff** + jitter, full `Retry-After` honouring.
- **Disk buffering** — `.els-buffer.jsonl` byte-compatible with Go and C# SDKs.
- **Sampling and MinLevel filter**; critical-level entries always pass when
  `alwaysCaptureCritical = true` (default).
- **User context** with `Map<String, Object>` extras.
- **Hooks**: sync `BeforeSend`, async `BeforeSendAsync` (composable with
  `CompletableFuture`), `OnError`.
- **`tryHealthAsync()`** — non-throwing probe returning `ElsHealthResult`.
- **`StatsListener`** push event for observability dashboards.
- **`Els.isRetryable(throwable)`** — unwraps `CompletionException` /
  `ExecutionException`, walks `getCause()` chain.
- **Graceful shutdown**: `client.close()` drains the queue and persists
  anything that did not make it.

## Quick reference

| Need | Use |
|---|---|
| Quick console capture | `ElsClient.builder().build()` or `Els.init(opts)` |
| Spring Boot 3 | `els-spring-boot-starter` + `application.yml` |
| SLF4J / Logback | `ElsAppender` from `els-slf4j` |
| Liveness probe | `els-spring-boot-starter` exposes `elsHealthIndicator` on Actuator |
| Suppress 500 from middleware | `els.middleware.mode=CAPTURE_AND_HANDLE` |
| PII masking | `ElsOptions.beforeSend(...)` (sync) or `.beforeSendAsync(...)` |
| Sampling without losing criticals | `sampleRate=0.1`, `alwaysCaptureCritical=true` (default) |
| Watch stats | `client.addStatsListener(stats -> ...)` |

## Examples

- [Minimal quick-start (EN)](examples/en/minimal-quickstart) / [(RU)](examples/ru/minimal-quickstart)
- [Basic (EN)](examples/en/basic) / [(RU)](examples/ru/basic)
- [Spring Boot MVC (EN)](examples/en/spring-boot-mvc) / [(RU)](examples/ru/spring-boot-mvc)
- [SLF4J / Logback (EN)](examples/en/slf4j-logback) / [(RU)](examples/ru/slf4j-logback)
- [Worker (EN)](examples/en/worker) / [(RU)](examples/ru/worker)
- [Filtering (EN)](examples/en/filtering) / [(RU)](examples/ru/filtering)

## Field reference

See [docs/FIELDS.md](docs/FIELDS.md) (EN) and [docs/FIELDS_RU.md](docs/FIELDS_RU.md).

## Publishing to Maven Central

See [docs/PUBLISHING.md](docs/PUBLISHING.md) for the GPG + Sonatype user
token setup and the GitHub Actions secrets required by `release.yml`.

## License

MIT
