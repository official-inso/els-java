# Inso ELS — Java SDK

Official Java SDK for the **Error Logs Service (ELS)**. Async batching,
retry with exponential backoff, disk-based buffering, Spring Boot 3 starter,
SLF4J/Logback appender — wire-compatible with the
[Go](https://github.com/official-inso/els-go) and
[C#](https://github.com/official-inso/els-csharp) SDKs.

> 🇷🇺 [Русская версия → README_RU.md](README_RU.md) &nbsp;•&nbsp; 📚 [SDKs overview → ../README.md](../README.md)

## What you get

Every event lands in the built-in dashboard with full-text search, faceted filtering, AI-assisted diagnosis, and a regressions-by-version widget.

![ELS dashboard preview](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/01-error-logs-list.png)

→ **[Full UI tour with all 4 screenshots](../README.md#what-you-get)**

Don't have an API key yet? **[Sign up at lk.insoweb.ru](https://lk.insoweb.ru)** — takes under a minute.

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

## Migration

### From Logback (standalone)

**Before:**

```xml
<!-- logback.xml -->
<configuration>
  <appender name="HTTP" class="ch.qos.logback.classic.net.SocketAppender">
    <remoteHost>logs.example.com</remoteHost>
    <port>514</port>
  </appender>
  <root level="INFO">
    <appender-ref ref="HTTP" />
  </root>
</configuration>
```

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
private static final Logger log = LoggerFactory.getLogger(MyClass.class);
log.info("User {} logged in", userId);
log.error("Payment failed", ex);
```

**After:**

```java
// no logback.xml changes needed — keep your Console appender as is.
// Add ELS appender programmatically OR via logback.xml:

import com.inso.els.slf4j.ElsAppender;
import com.inso.els.ElsClient;
import com.inso.els.ElsLevel;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;

ElsClient client = ElsClient.builder()
    .endpoint("https://api.insoweb.ru/els")
    .apiKey(System.getenv("ELS_API_KEY"))
    .appSlug("my-service")
    .build();

ElsAppender appender = new ElsAppender();
appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
appender.setClient(client);
appender.setMinLevel(ElsLevel.INFO);
appender.start();

((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(appender);
```

| Logback | ELS | Notes |
|---|---|---|
| `<appender class="...">` | `ElsAppender` | One ELS-targeted appender |
| `<root level="INFO">` | `appender.setMinLevel(ElsLevel.INFO)` | Same idea |
| `RollingFileAppender` | Server-side retention | File rotation not in scope |
| MDC (`MDC.put`) | `client.user(...)` or `child.with(meta)` | |
| Layouts / encoders | Always JSON on the wire | Format not configurable |

**Gotchas:**

- Keep your `ConsoleAppender` for local dev — ELS is the remote sink, not a replacement for stdout.
- Logback's `AsyncAppender` is unnecessary: the SDK is async by default.

---

### From Log4j2

**Before:**

```xml
<!-- log4j2.xml -->
<Configuration>
  <Appenders>
    <Http name="Http" url="https://logs.example.com/ingest" />
  </Appenders>
  <Loggers>
    <Root level="info"><AppenderRef ref="Http" /></Root>
  </Loggers>
</Configuration>
```

```java
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
private static final Logger log = LogManager.getLogger();
log.info("User {} logged in", userId);
log.error("Payment failed", ex);
```

**After:** route Log4j2 through SLF4J (`log4j-slf4j2-impl`), then attach `ElsAppender` as above. Existing call sites need no changes.

```xml
<!-- pom.xml -->
<dependency>
  <groupId>org.apache.logging.log4j</groupId>
  <artifactId>log4j-to-slf4j</artifactId>
</dependency>
<dependency>
  <groupId>io.github.official-inso</groupId>
  <artifactId>els-slf4j</artifactId>
  <version>0.1.0</version>
</dependency>
```

| Log4j2 | ELS | Notes |
|---|---|---|
| `LogManager.getLogger()` | `LoggerFactory.getLogger()` | Or keep Log4j API via `log4j-to-slf4j` |
| Log4j2 appenders | `ElsAppender` via SLF4J | Bridge through SLF4J for minimal churn |
| ThreadContext (`ThreadContext.put`) | `client.user(...)` or `child.with(meta)` | |
| `RollingFileAppender` | Server-side retention | Not in scope |

**Gotchas:**

- Don't mix the Log4j-binding-to-SLF4J jars with the SLF4J-binding-to-Log4j ones — pick one direction.
- Log4j2 async loggers are unnecessary; ELS is async by default.

---

### From SLF4J alone

You already use SLF4J — just add the ELS bridge.

**Before:**

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
private static final Logger log = LoggerFactory.getLogger(MyClass.class);
log.info("User {} logged in", userId);
```

**After:** add `els-slf4j` and attach `ElsAppender` (see Logback section). Zero call-site changes.

```xml
<dependency>
  <groupId>io.github.official-inso</groupId>
  <artifactId>els-slf4j</artifactId>
  <version>0.1.0</version>
</dependency>
```

| SLF4J | ELS | Notes |
|---|---|---|
| `LoggerFactory.getLogger(X.class)` | unchanged | Drop-in |
| `log.info(template, args)` | unchanged | Auto-routed to ELS via `ElsAppender` |
| MDC | unchanged on call site | Map MDC keys into meta via a small wrapper if you need them on the wire |

**Gotchas:**

- Multiple SLF4J bindings on the classpath cause warnings on startup — keep one binding (Logback) and add `els-slf4j` next to it.

---

### From sentry-java

**Before:**

```java
import io.sentry.Sentry;
import io.sentry.SentryOptions;

Sentry.init(options -> {
    options.setDsn("https://public@sentry.example.com/1");
    options.setEnvironment("production");
    options.setRelease("1.2.3");
});

Sentry.captureException(ex);
Sentry.captureMessage("payment timeout");
Sentry.setUser(new User() {{ setId("42"); }});
```

**After:**

```java
import com.inso.els.ElsClient;
import com.inso.els.ElsLevel;
import com.inso.els.UserContext;

ElsClient client = ElsClient.builder()
    .endpoint("https://api.insoweb.ru/els")
    .apiKey(System.getenv("ELS_API_KEY"))
    .appSlug("my-service")
    .deploymentEnv("PRODUCTION")
    .appVersion("1.2.3")
    .build();

client.setUser(new UserContext("42", null, null, null));
client.captureError(ex, "/api/pay");
client.captureMessage("payment timeout", ElsLevel.WARNING, "/api/pay");
```

| Sentry | ELS | Notes |
|---|---|---|
| `Dsn` | `endpoint` + `apiKey` + `appSlug` | Three explicit fields |
| `setEnvironment` | `deploymentEnv` | Fixed enum |
| `setRelease` | `appVersion` | Any string ≤128 chars |
| `captureException(ex)` | `client.captureError(ex)` | |
| `captureMessage(msg)` | `client.captureMessage(msg, level, url)` | |
| `setUser(...)` | `client.setUser(new UserContext(...))` | |
| `BeforeSendCallback` | `ElsOptions.beforeSend(...)` / `beforeSendAsync(...)` | |
| Performance / tracing | Not provided | ELS focuses on logging |
| Source maps / SCM | Not provided | Pair with another tool if critical |

**Gotchas:**

- Sentry's Spring integration (`sentry-spring-boot-starter`) wraps Spring's exception resolver. Replace by adding `els-spring-boot-starter` — the starter installs an equivalent `HandlerExceptionResolver`.
- Breadcrumbs do not map directly — use `child(...)` loggers per request for context.

---

## Examples

- [Minimal quick-start (EN)](examples/en/minimal-quickstart) / [(RU)](examples/ru/minimal-quickstart)
- [Basic (EN)](examples/en/basic) / [(RU)](examples/ru/basic)
- [Spring Boot MVC (EN)](examples/en/spring-boot-mvc) / [(RU)](examples/ru/spring-boot-mvc)
- [SLF4J / Logback (EN)](examples/en/slf4j-logback) / [(RU)](examples/ru/slf4j-logback)
- [Worker (EN)](examples/en/worker) / [(RU)](examples/ru/worker)
- [Filtering (EN)](examples/en/filtering) / [(RU)](examples/ru/filtering)

## Field reference

See [docs/FIELDS.md](docs/FIELDS.md) (EN) and [docs/FIELDS_RU.md](docs/FIELDS_RU.md).

## Why ELS

ELS for the JVM is a focused logging SaaS, not a full observability suite. It optimises for capture speed, AI-driven triage, and a low integration cost.

- **Lower weight.** `els-core` has zero runtime dependencies — single jar, no relocations.
- **Zero external API calls.** Only `POST /errors[/batch]` and `GET /health`.
- **AI-assisted diagnosis** on every stack trace, out of the box — no add-ons.
- **5-minute integration.** One Maven coordinate, one bean, you're done.
- **Predictable price.** Tariffs live in your personal cabinet.

| Feature | ELS | Sentry | Datadog | Loki | LogRocket |
|---|---|---|---|---|---|
| AI on stack traces | Built-in | Paid add-on | Paid add-on | None | None |
| Zero-dep SDK | Yes | No | No | No | No |
| Free tier retention | 24h | 30d (limited) | Trial only | Self-cost | 3–30d |
| Setup time | ~5 min | 10–20 min | 30–60 min | Hours | 10–20 min |

ELS does **not** ship full APM / tracing, source-map upload, session replay, frontend RUM, or infra metrics. Pair ELS with Grafana / Datadog or stay on Sentry if you need them.

→ **Sign up at [lk.insoweb.ru](https://lk.insoweb.ru)** to grab an API key.

## Other ELS SDKs

Same wire format, same dashboard — pick by stack.

**JVM** (this repo)
- `io.github.official-inso:els-core` — core SDK
- `io.github.official-inso:els-spring-boot-starter` — Spring Boot 3 auto-config
- `io.github.official-inso:els-slf4j` — Logback appender

**Node.js family**
- [`@inso_web/els-client`](../js/README.md) — base TS / Node / browser client
- [`@inso_web/els-express`](../express/README.md) — Express middleware
- [`@inso_web/els-next`](../next/README.md) — Next.js helpers
- [`@inso_web/els-nest`](../nest/README.md) — NestJS module
- [`@inso_web/els-react`](../react/README.md) — React Provider, hooks, ErrorBoundary
- [`@inso_web/els-vue`](../vue/README.md) — Vue 3 plugin

**Other stacks**
- [`Inso.Els`](../csharp/README.md) — .NET (Core + ASP.NET Core + ILogger)
- [`github.com/official-inso/els-go`](../els-go/README.md) — Go

→ **Full overview & comparison:** [../README.md](../README.md) · [github.com/official-inso/els-go/blob/main/sdks/README.md](https://github.com/official-inso/els-go/blob/main/sdks/README.md)

## Pricing

Free tier — **24-hour log retention**. See **[lk.insoweb.ru](https://lk.insoweb.ru)** for the full tariff matrix.

## Publishing to Maven Central

See [docs/PUBLISHING.md](docs/PUBLISHING.md) for the GPG + Sonatype user
token setup and the GitHub Actions secrets required by `release.yml`.

## License

MIT
