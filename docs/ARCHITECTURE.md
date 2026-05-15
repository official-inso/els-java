# Internal architecture

Reading guide for contributors. End users only need `README.md`.

## Project layout

```
els-core/                                   — core SDK (zero runtime deps)
    src/main/java/dev/insoweb/els/
        Els.java                            — static facade (init/close/capture/isRetryable + listeners)
        ElsClient.java                      — public interface
        ElsClientImpl.java                  — default implementation
        ElsOptions.java                     — immutable + Builder + validate() + normalize()
        ErrorEntry.java                     — wire payload (Map → JSON)
        CaptureOptions.java                 — per-call overrides
        UserContext.java                    — id/email/name/extra
        ElsLevel.java / ElsSource.java      — wire enums
        ElsStats.java / ElsHealthResult.java — records
        Exceptions: ElsException / ElsSendException / ElsConfigurationException
        StatsListener.java                  — push observability hook
    src/main/java/dev/insoweb/els/internal/
        HttpTransport.java                  — POST /errors, /errors/batch, /health (java.net.http)
        BackgroundWorker.java               — LinkedBlockingDeque + daemon Thread + flush loop
        DiskBuffer.java                     — JSONL append-only (byte-compat with Go / C#)
        EntryEnricher.java                  — defaults + user context + cause chain
        StackTraceCapture.java              — formats Throwable for the wire
        SessionIdFactory.java               — "els-<32-hex>"
        JsonWriter.java / JsonReader.java   — stdlib-only JSON for SDK payloads
        SizeParser.java                     — "100MB" → 104857600
        DebugLog.java                       — verbose logging when options.debug() is true

els-spring-boot-starter/                    — Spring Boot 3 auto-configuration
    ElsAutoConfiguration.java               — main config, triggers on els.endpoint/api-key
    ElsProperties.java                      — @ConfigurationProperties(prefix = "els")
    ElsExceptionResolver.java               — HandlerExceptionResolver
    ElsHealthIndicator.java                 — Spring Boot Actuator HealthIndicator
    ElsExceptionMode.java                   — CAPTURE_AND_RETHROW / CAPTURE_AND_HANDLE

els-slf4j/                                  — Logback appender
    ElsAppender.java                        — AppenderBase<ILoggingEvent>
    LogLevelMapper.java                     — SLF4J Level → ElsLevel
```

## Lifecycle

1. `ElsClient.create(options)` (or `Els.init(options)`) normalizes options
   and constructs `HttpTransport`, `DiskBuffer`, `BackgroundWorker`.
2. Capture methods enrich the entry via `EntryEnricher`, run sampling /
   `BeforeSend(Async)` hooks, then `tryEnqueue` into the bounded
   `LinkedBlockingDeque`. Queue full → drop-oldest semantics
   (`stats.dropped++`).
3. The daemon worker thread alternates between `pollFirst(batchInterval)` and
   draining up to `batchSize` entries, then `transport.sendBatchAsync`. On
   failure (retries exhausted or transport exception) the batch is appended
   to `DiskBuffer`.
4. On startup the worker first calls `diskBuffer.flushOnStartupAsync` —
   anything left over from a previous run is replayed before new entries.
5. `client.close()` flips the shutdown flag, drains the queue, sends a final
   batch, and joins the worker thread. The synchronous `close()` hops off
   the calling thread to avoid deadlocks under captured executors.

## Wire compatibility

- JSON keys are pinned through `HttpTransport.serializeEntry` — they match
  the Go and C# SDKs byte-for-byte for the same input.
- Enums serialize to lowercase strings (`"critical"`, `"server"`).
- Timestamps use `yyyy-MM-dd'T'HH:mm:ss.SSSSSSSXXX` (RFC 3339 nano-ish; same
  precision as Go's `time.RFC3339Nano`).
- Disk buffer is one JSON object per line in UTF-8, matching the format
  produced by the Go and C# SDKs.

## Threading

- `ElsClient` is safe for concurrent use. Counters use `AtomicLong`.
- The background worker is a single thread; producers are concurrent.
- `closeAsync()` is idempotent via `AtomicBoolean.compareAndSet`.
- `Els.init` swaps the global client under `AtomicReference`, then closes
  the previous client on a separate thread to avoid a deadlock.

## Deliberate omissions

- **No reflection-based JSON.** `JsonWriter`/`JsonReader` are explicit
  per-type code so the SDK stays AOT-friendly (Native Image roadmap; see
  `FUTURE_IMPROVEMENTS.md`).
- **No external HTTP client.** `java.net.http.HttpClient` (JDK 11+) is the
  only runtime networking dependency.
- **No reactive runtime.** Public API is `CompletableFuture`-based; users
  can adapt to Reactor / Mutiny via `Mono.fromFuture(...)`.
