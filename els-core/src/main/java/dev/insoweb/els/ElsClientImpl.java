package dev.insoweb.els;

import dev.insoweb.els.internal.BackgroundWorker;
import dev.insoweb.els.internal.DebugLog;
import dev.insoweb.els.internal.DiskBuffer;
import dev.insoweb.els.internal.EntryEnricher;
import dev.insoweb.els.internal.HttpTransport;
import dev.insoweb.els.internal.SessionIdFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Default {@link ElsClient} implementation. Batches captures via
 * {@link BackgroundWorker}, retries through {@link HttpTransport},
 * and falls through to {@link DiskBuffer} on persistent failure.
 *
 * <p>Safe for concurrent use.</p>
 */
final class ElsClientImpl implements ElsClient {
    private final ElsOptions options;
    private final DebugLog debug;
    private final HttpTransport transport;
    private final DiskBuffer diskBuffer;
    private final BackgroundWorker worker;
    private final EntryEnricher enricher;
    private final Random random = new Random();

    private final AtomicLong enqueued = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private final AtomicLong sampled = new AtomicLong();

    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicReference<String> sessionId = new AtomicReference<>(SessionIdFactory.newSessionId());
    private final AtomicReference<UserContext> user = new AtomicReference<>();
    private final Set<StatsListener> listeners = java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());

    ElsClientImpl(ElsOptions rawOptions) {
        if (rawOptions == null) throw new IllegalArgumentException("options must not be null");
        this.options = rawOptions.normalize();
        this.debug = new DebugLog(this.options);
        this.transport = new HttpTransport(this.options, this.options.endpoint(), this.debug);
        this.diskBuffer = new DiskBuffer(this.options, this.debug);
        this.enricher = new EntryEnricher(this.options, sessionId::get, user::get);
        this.worker = new BackgroundWorker(
                this.options,
                this.transport,
                this.diskBuffer,
                this.debug,
                count -> { sent.addAndGet(count); raiseStats(); },
                count -> { failed.addAndGet(count); raiseStats(); },
                () -> { dropped.incrementAndGet(); raiseStats(); });
    }

    @Override public String sessionId() { return sessionId.get(); }
    @Override public UserContext user() { return user.get(); }
    @Override public void setUser(UserContext user) { this.user.set(user); }

    @Override
    public ElsStats stats() {
        return new ElsStats(
                enqueued.get(), dropped.get(), sent.get(), failed.get(), sampled.get(),
                diskBuffer.currentSize());
    }

    @Override public int queueSize() { return worker.queueSize(); }

    @Override
    public void setSessionId(String sessionId) {
        if (sessionId == null || sessionId.isEmpty()) {
            throw new IllegalArgumentException("sessionId must not be empty");
        }
        this.sessionId.set(sessionId);
    }

    // ---- Fire-and-forget capture ----

    @Override
    public void captureError(Throwable exception) {
        captureError(exception, (CaptureOptions) null);
    }

    @Override
    public void captureError(Throwable exception, String url) {
        captureError(exception, url, null, null);
    }

    @Override
    public void captureError(Throwable exception, String url, ElsLevel level) {
        captureError(exception, url, level, null);
    }

    @Override
    public void captureError(Throwable exception, String url, ElsLevel level, Map<String, Object> meta) {
        if (url == null && level == null && (meta == null || meta.isEmpty())) {
            captureError(exception, (CaptureOptions) null);
        } else {
            captureError(exception, CaptureOptions.builder().url(url).level(level).meta(meta).build());
        }
    }

    @Override
    public void captureError(Throwable exception, CaptureOptions captureOptions) {
        if (exception == null || closed.get()) return;
        ErrorEntry entry = enricher.fromThrowable(exception);
        enqueue(entry, captureOptions);
    }

    @Override
    public void captureMessage(String message, ElsLevel level) {
        captureMessage(message, level, (CaptureOptions) null);
    }

    @Override
    public void captureMessage(String message, ElsLevel level, String url) {
        captureMessage(message, level, url, null);
    }

    @Override
    public void captureMessage(String message, ElsLevel level, String url, Map<String, Object> meta) {
        if (url == null && (meta == null || meta.isEmpty())) {
            captureMessage(message, level, (CaptureOptions) null);
        } else {
            captureMessage(message, level, CaptureOptions.builder().url(url).meta(meta).build());
        }
    }

    @Override
    public void captureMessage(String message, ElsLevel level, CaptureOptions captureOptions) {
        if (closed.get()) return;
        ErrorEntry entry = enricher.fromMessage(message != null ? message : "", level);
        enqueue(entry, captureOptions);
    }

    @Override
    public void captureEntry(ErrorEntry entry) {
        captureEntry(entry, null);
    }

    @Override
    public void captureEntry(ErrorEntry entry, CaptureOptions captureOptions) {
        if (entry == null || closed.get()) return;
        enqueue(entry, captureOptions);
    }

    // ---- Blocking send ----

    @Override
    public CompletableFuture<Void> sendAsync(Throwable exception) {
        return sendAsync(exception, null);
    }

    @Override
    public CompletableFuture<Void> sendAsync(Throwable exception, CaptureOptions captureOptions) {
        if (exception == null) return CompletableFuture.completedFuture(null);
        return sendEntryAsync(enricher.fromThrowable(exception), captureOptions);
    }

    @Override
    public CompletableFuture<Void> sendEntryAsync(ErrorEntry entry) {
        return sendEntryAsync(entry, null);
    }

    @Override
    public CompletableFuture<Void> sendEntryAsync(ErrorEntry entry, CaptureOptions captureOptions) {
        if (entry == null) return CompletableFuture.completedFuture(null);
        if (closed.get()) {
            CompletableFuture<Void> failedFuture = new CompletableFuture<>();
            failedFuture.completeExceptionally(new IllegalStateException("client is closed"));
            return failedFuture;
        }
        return prepareAsync(entry, captureOptions, /*isSync=*/ true)
                .thenCompose(prepared -> {
                    if (prepared == null) return CompletableFuture.completedFuture(null);
                    return transport.sendSingleAsync(prepared)
                            .thenRun(() -> {
                                sent.incrementAndGet();
                                raiseStats();
                            });
                });
    }

    // ---- Health ----

    @Override
    public CompletableFuture<Void> healthAsync() {
        if (closed.get()) {
            CompletableFuture<Void> failedFuture = new CompletableFuture<>();
            failedFuture.completeExceptionally(new IllegalStateException("client is closed"));
            return failedFuture;
        }
        return transport.healthAsync();
    }

    @Override
    public CompletableFuture<ElsHealthResult> tryHealthAsync() {
        if (closed.get()) {
            return CompletableFuture.completedFuture(
                    ElsHealthResult.failure(null, Duration.ZERO, "Client closed"));
        }
        Instant start = Instant.now();
        return transport.healthAsync()
                .thenApply(ignored -> ElsHealthResult.ok(200, Duration.between(start, Instant.now())))
                .exceptionally(ex -> {
                    Throwable cause = ex;
                    while (cause instanceof CompletionException && cause.getCause() != null) {
                        cause = cause.getCause();
                    }
                    Duration elapsed = Duration.between(start, Instant.now());
                    if (cause instanceof ElsSendException) {
                        ElsSendException se = (ElsSendException) cause;
                        Integer code = se.statusCode() == 0 ? null : se.statusCode();
                        return ElsHealthResult.failure(code, elapsed, se.getMessage());
                    }
                    return ElsHealthResult.failure(null, elapsed, cause != null ? cause.getMessage() : "unknown");
                });
    }

    // ---- Lifecycle ----

    @Override
    public CompletableFuture<Void> flushAsync() {
        return flushAsync(options.flushTimeout());
    }

    @Override
    public CompletableFuture<Void> flushAsync(Duration timeout) {
        if (closed.get()) return CompletableFuture.completedFuture(null);
        return worker.flushAsync(timeout);
    }

    @Override
    public CompletableFuture<Void> closeAsync() {
        if (!closed.compareAndSet(false, true)) return CompletableFuture.completedFuture(null);
        return worker.stopAsync();
    }

    @Override
    public void close() {
        try {
            CompletableFuture.runAsync(() -> {
                try {
                    closeAsync().get();
                } catch (Throwable ignored) {
                    // swallow — close must not throw
                }
            }).get();
        } catch (Throwable ignored) {
            // swallow — close must not throw
        }
    }

    // ---- Stats listener ----

    @Override
    public void addStatsListener(StatsListener listener) {
        if (listener != null) listeners.add(listener);
    }

    @Override
    public void removeStatsListener(StatsListener listener) {
        if (listener != null) listeners.remove(listener);
    }

    private void raiseStats() {
        if (listeners.isEmpty()) return;
        ElsStats snapshot = stats();
        for (StatsListener l : listeners) {
            try {
                l.onStatsChanged(snapshot);
            } catch (Throwable t) {
                debug.write("StatsListener threw: %s", t.getMessage());
            }
        }
    }

    // ---- Internal helpers ----

    private void enqueue(ErrorEntry entry, CaptureOptions captureOpts) {
        prepareAsync(entry, captureOpts, /*isSync=*/ false)
                .thenAccept(prepared -> {
                    if (prepared == null) return;
                    if (worker.tryEnqueue(prepared)) {
                        enqueued.incrementAndGet();
                    }
                })
                .exceptionally(ex -> {
                    safeOnError(ex);
                    return null;
                });
    }

    private CompletableFuture<ErrorEntry> prepareAsync(ErrorEntry entry, CaptureOptions captureOpts, boolean isSync) {
        ErrorEntry enriched;
        try {
            enriched = enricher.apply(entry, captureOpts);
        } catch (RuntimeException ex) {
            safeOnError(ex);
            return CompletableFuture.completedFuture(null);
        }

        ElsLevel level = enriched.level() != null ? enriched.level() : options.defaultLevel();
        if (options.minLevel() != null && level.ordinal() < options.minLevel().ordinal()) {
            return CompletableFuture.completedFuture(null);
        }

        boolean exempt = level == ElsLevel.CRITICAL && options.alwaysCaptureCritical();
        if (!isSync && !exempt && options.sampleRate() < 1.0) {
            if (random.nextDouble() >= options.sampleRate()) {
                sampled.incrementAndGet();
                raiseStats();
                return CompletableFuture.completedFuture(null);
            }
        }

        CompletableFuture<ErrorEntry> after;
        if (options.beforeSendAsync() != null) {
            try {
                CompletableFuture<ErrorEntry> result = options.beforeSendAsync().apply(enriched);
                after = result != null ? result : CompletableFuture.completedFuture(null);
            } catch (RuntimeException ex) {
                safeOnError(ex);
                return CompletableFuture.completedFuture(null);
            }
        } else {
            after = CompletableFuture.completedFuture(enriched);
        }

        return after.thenApply(asyncResult -> {
            if (asyncResult == null) return null;
            if (options.beforeSend() != null) {
                try {
                    return options.beforeSend().apply(asyncResult);
                } catch (RuntimeException ex) {
                    safeOnError(ex);
                    return null;
                }
            }
            return asyncResult;
        }).exceptionally(ex -> {
            safeOnError(ex);
            return null;
        });
    }

    private void safeOnError(Throwable t) {
        try {
            if (options.onError() != null) options.onError().accept(t);
        } catch (Throwable cb) {
            debug.write("onError threw: %s", cb.getMessage());
        }
    }
}
