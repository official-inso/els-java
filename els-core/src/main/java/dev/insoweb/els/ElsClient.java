package dev.insoweb.els;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Public surface of the ELS client. Safe for concurrent use.
 *
 * <p>Typical lifecycle:</p>
 * <pre>{@code
 * try (ElsClient client = ElsClient.builder()
 *         .endpoint("https://api.insoweb.ru/els")
 *         .apiKey("...")
 *         .appSlug("my-service")
 *         .build()) {
 *
 *     client.captureError(throwable, "/api/users");
 *     client.flushAsync(Duration.ofSeconds(5)).join();
 * }
 * }</pre>
 */
public interface ElsClient extends AutoCloseable {

    /** Process-level session identifier attached to every captured entry. */
    String sessionId();

    /** Current user context, or {@code null}. */
    UserContext user();

    /** Sets the user context. Pass {@code null} to clear. Thread-safe. */
    void setUser(UserContext user);

    /** Clears the user context. Equivalent to {@code setUser(null)}. */
    default void clearUser() { setUser(null); }

    /** Snapshot of runtime metrics. */
    ElsStats stats();

    /** Number of entries currently waiting in the in-memory queue. */
    int queueSize();

    /** Overrides the auto-generated {@link #sessionId()}. */
    void setSessionId(String sessionId);

    // ---------------------------------------------------------------------
    // Fire-and-forget capture
    // ---------------------------------------------------------------------

    /** Captures an exception with an auto-captured stack trace. Returns immediately. */
    void captureError(Throwable exception);

    /** Convenience overload: capture exception with a URL only. */
    void captureError(Throwable exception, String url);

    /** Convenience overload: capture exception with a URL and level. */
    void captureError(Throwable exception, String url, ElsLevel level);

    /** Convenience overload: capture exception with a URL, level, and meta map. */
    void captureError(Throwable exception, String url, ElsLevel level, Map<String, Object> meta);

    /** Full form: capture exception with arbitrary options. */
    void captureError(Throwable exception, CaptureOptions options);

    /** Captures a text message. */
    void captureMessage(String message, ElsLevel level);

    /** Convenience: capture message with a URL. */
    void captureMessage(String message, ElsLevel level, String url);

    /** Convenience: capture message with a URL and meta map. */
    void captureMessage(String message, ElsLevel level, String url, Map<String, Object> meta);

    /** Full form: capture message with arbitrary options. */
    void captureMessage(String message, ElsLevel level, CaptureOptions options);

    /** Captures a pre-built {@link ErrorEntry}. Missing fields are filled with client defaults. */
    void captureEntry(ErrorEntry entry);

    /** Captures a pre-built entry with per-call overrides. */
    void captureEntry(ErrorEntry entry, CaptureOptions options);

    // ---------------------------------------------------------------------
    // Blocking send (returns CompletableFuture for composition)
    // ---------------------------------------------------------------------

    /** Sends an exception synchronously (awaits server confirmation). Future completes exceptionally with {@link ElsSendException}. */
    CompletableFuture<Void> sendAsync(Throwable exception);

    /** Sends an exception with options. */
    CompletableFuture<Void> sendAsync(Throwable exception, CaptureOptions options);

    /** Sends a pre-built entry synchronously. */
    CompletableFuture<Void> sendEntryAsync(ErrorEntry entry);

    /** Sends a pre-built entry with options. */
    CompletableFuture<Void> sendEntryAsync(ErrorEntry entry, CaptureOptions options);

    /** Blocking wrapper around {@link #sendAsync(Throwable)} for CLI / batch jobs that don't want futures. */
    default void send(Throwable exception) { sendAsync(exception).join(); }

    /** Blocking wrapper around {@link #sendAsync(Throwable, CaptureOptions)}. */
    default void send(Throwable exception, CaptureOptions options) { sendAsync(exception, options).join(); }

    /** Blocking wrapper around {@link #sendEntryAsync(ErrorEntry)}. */
    default void sendEntry(ErrorEntry entry) { sendEntryAsync(entry).join(); }

    /** Blocking wrapper around {@link #sendEntryAsync(ErrorEntry, CaptureOptions)}. */
    default void sendEntry(ErrorEntry entry, CaptureOptions options) { sendEntryAsync(entry, options).join(); }

    // ---------------------------------------------------------------------
    // Health probes
    // ---------------------------------------------------------------------

    /** Throws {@link ElsSendException} when the server is unreachable or returns non-2xx. */
    CompletableFuture<Void> healthAsync();

    /** Non-throwing variant. Returns a structured result. */
    CompletableFuture<ElsHealthResult> tryHealthAsync();

    /** Blocking wrapper around {@link #healthAsync()}. Throws on failure. */
    default void health() { healthAsync().join(); }

    /** Blocking wrapper around {@link #tryHealthAsync()}. Never throws. */
    default ElsHealthResult tryHealth() { return tryHealthAsync().join(); }

    // ---------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------

    /** Drains the in-memory queue. Completes when empty or {@link ElsOptions#flushTimeout()} elapses. */
    CompletableFuture<Void> flushAsync();

    /** Drains the in-memory queue with a custom timeout. */
    CompletableFuture<Void> flushAsync(Duration timeout);

    /** Blocking wrapper around {@link #flushAsync()}. */
    default void flush() { flushAsync().join(); }

    /** Blocking wrapper around {@link #flushAsync(Duration)}. */
    default void flush(Duration timeout) { flushAsync(timeout).join(); }

    /**
     * Stops the worker, drains pending entries, attempts a final send, and persists
     * anything that didn't make it to the disk buffer. Idempotent.
     */
    CompletableFuture<Void> closeAsync();

    /**
     * Synchronous wrapper of {@link #closeAsync()}. Blocks up to {@link ElsOptions#flushTimeout()}.
     * Detaches from any captured {@code SynchronizationContext}-like thread.
     */
    @Override
    void close();

    // ---------------------------------------------------------------------
    // Stats listener (push-style observability)
    // ---------------------------------------------------------------------

    /** Registers a listener invoked after every batch send, sample drop, or disk write. */
    void addStatsListener(StatsListener listener);

    /** Unregisters a previously added listener. */
    void removeStatsListener(StatsListener listener);

    // ---------------------------------------------------------------------
    // Construction
    // ---------------------------------------------------------------------

    /** Builds a client with the given options. */
    static ElsClient create(ElsOptions options) {
        return new ElsClientImpl(options);
    }

    /** Fluent builder. Required: {@link Builder#endpoint(String)}, {@link Builder#apiKey(String)}. */
    static Builder builder() {
        return new Builder();
    }

    /** Builder for {@link ElsClient}. Mirrors {@link ElsOptions.Builder}. */
    final class Builder {
        private final ElsOptions.Builder optionsBuilder = ElsOptions.builder();
        private ElsOptions options;

        public Builder endpoint(String v) { optionsBuilder.endpoint(v); return this; }
        public Builder apiKey(String v) { optionsBuilder.apiKey(v); return this; }
        public Builder appSlug(String v) { optionsBuilder.appSlug(v); return this; }
        public Builder deploymentEnv(String v) { optionsBuilder.deploymentEnv(v); return this; }
        public Builder serviceName(String v) { optionsBuilder.serviceName(v); return this; }
        public Builder appVersion(String v) { optionsBuilder.appVersion(v); return this; }
        public Builder batchSize(int v) { optionsBuilder.batchSize(v); return this; }
        public Builder batchInterval(Duration v) { optionsBuilder.batchInterval(v); return this; }
        public Builder bufferSize(int v) { optionsBuilder.bufferSize(v); return this; }
        public Builder maxRetries(int v) { optionsBuilder.maxRetries(v); return this; }
        public Builder retryBaseDelay(Duration v) { optionsBuilder.retryBaseDelay(v); return this; }
        public Builder timeout(Duration v) { optionsBuilder.timeout(v); return this; }
        public Builder flushTimeout(Duration v) { optionsBuilder.flushTimeout(v); return this; }
        public Builder bufferDir(String v) { optionsBuilder.bufferDir(v); return this; }
        public Builder maxBufferFileSize(long v) { optionsBuilder.maxBufferFileSize(v); return this; }
        public Builder bufferFileName(String v) { optionsBuilder.bufferFileName(v); return this; }
        public Builder minLevel(ElsLevel v) { optionsBuilder.minLevel(v); return this; }
        public Builder sampleRate(double v) { optionsBuilder.sampleRate(v); return this; }
        public Builder alwaysCaptureCritical(boolean v) { optionsBuilder.alwaysCaptureCritical(v); return this; }
        public Builder authScheme(ElsAuthScheme v) { optionsBuilder.authScheme(v); return this; }
        public Builder debug(boolean v) { optionsBuilder.debug(v); return this; }
        public Builder autoFlushOnExit(boolean v) { optionsBuilder.autoFlushOnExit(v); return this; }

        /** Provide pre-built {@link ElsOptions} (overrides everything set so far). */
        public Builder options(ElsOptions v) { this.options = v; return this; }

        public ElsClient build() {
            return new ElsClientImpl(options != null ? options : optionsBuilder.build());
        }
    }
}
