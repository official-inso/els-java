package dev.insoweb.els;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Static facade around a single, ambient {@link ElsClient}. Useful for
 * console apps and quick scripts. Frameworks with dependency injection
 * (Spring, Quarkus, etc.) should prefer the DI integration in the dedicated
 * starters.
 *
 * <p>Lifecycle:</p>
 * <pre>{@code
 * Els.init(ElsOptions.builder()
 *     .endpoint("https://api.insoweb.ru/els")
 *     .apiKey(System.getenv("ELS_API_KEY"))
 *     .appSlug("my-tool")
 *     .build());
 * try {
 *     Els.captureMessage("started", ElsLevel.INFO, "/");
 *     // ...
 * } finally {
 *     Els.close();
 * }
 * }</pre>
 */
public final class Els {

    private static final AtomicReference<ElsClient> CURRENT = new AtomicReference<>();
    private static final AtomicBoolean SHUTDOWN_HOOK_REGISTERED = new AtomicBoolean(false);
    private static final AtomicBoolean WARNED_BEFORE_INIT = new AtomicBoolean(false);
    private static final Set<ClientReplacedListener> REPLACED_LISTENERS =
            java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());

    private Els() {
    }

    private static ElsClient activeOrWarn() {
        ElsClient c = CURRENT.get();
        if (c == null && WARNED_BEFORE_INIT.compareAndSet(false, true)) {
            // Capture-before-init is the #1 silent foot-gun. Print exactly
            // once to stderr so the developer sees their mistake instead of
            // wondering why nothing appears on the dashboard.
            System.err.println(
                    "[els] WARN: capture method called before Els.init(...). "
                            + "Events are dropped until init is called. "
                            + "See https://github.com/official-inso/els-java#quick-start");
        }
        return c;
    }

    /** Listener for hot-replace events ({@link #init(ElsOptions)} after a previous client exists). */
    @FunctionalInterface
    public interface ClientReplacedListener {
        /** Called with the *previous* client (already closed). */
        void onClientReplaced(ElsClient previous);
    }

    /** The current ambient client, or {@code null} if {@link #init(ElsOptions)} was not called. */
    public static ElsClient current() {
        return CURRENT.get();
    }

    /**
     * Initializes the ambient client. If a previous client exists, it is
     * closed first (best-effort) and {@link ClientReplacedListener} fires.
     * When {@link ElsOptions#autoFlushOnExit()} is {@code true} (default), a
     * JVM shutdown hook is registered on the first call to drain pending
     * entries on shutdown.
     */
    public static void init(ElsOptions options) {
        if (options == null) throw new IllegalArgumentException("options must not be null");
        ElsClient next = ElsClient.create(options);
        ElsClient previous = CURRENT.getAndSet(next);
        if (options.autoFlushOnExit() && SHUTDOWN_HOOK_REGISTERED.compareAndSet(false, true)) {
            Runtime.getRuntime().addShutdownHook(new Thread(Els::close, "els-shutdown-hook"));
        }
        if (previous != null) {
            try { previous.closeAsync().join(); } catch (Throwable ignored) { /* swallow */ }
            for (ClientReplacedListener l : REPLACED_LISTENERS) {
                try { l.onClientReplaced(previous); } catch (Throwable ignored) { /* swallow */ }
            }
        }
    }

    /** Asynchronously closes the ambient client. */
    public static CompletableFuture<Void> closeAsync() {
        ElsClient current = CURRENT.getAndSet(null);
        return current != null ? current.closeAsync() : CompletableFuture.completedFuture(null);
    }

    /** Synchronously closes the ambient client. */
    public static void close() {
        ElsClient current = CURRENT.getAndSet(null);
        if (current != null) {
            try { current.close(); } catch (Throwable ignored) { /* swallow */ }
        }
    }

    /** Adds a {@link ClientReplacedListener}. */
    public static void addClientReplacedListener(ClientReplacedListener listener) {
        if (listener != null) REPLACED_LISTENERS.add(listener);
    }

    /** Removes a previously added {@link ClientReplacedListener}. */
    public static void removeClientReplacedListener(ClientReplacedListener listener) {
        if (listener != null) REPLACED_LISTENERS.remove(listener);
    }

    // ---- Capture proxies ----

    public static void captureError(Throwable exception) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureError(exception);
    }

    public static void captureError(Throwable exception, String url) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureError(exception, url);
    }

    public static void captureError(Throwable exception, String url, ElsLevel level) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureError(exception, url, level);
    }

    public static void captureError(Throwable exception, String url, ElsLevel level, Map<String, Object> meta) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureError(exception, url, level, meta);
    }

    public static void captureError(Throwable exception, CaptureOptions options) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureError(exception, options);
    }

    public static void captureMessage(String message, ElsLevel level) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureMessage(message, level);
    }

    public static void captureMessage(String message, ElsLevel level, String url) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureMessage(message, level, url);
    }

    public static void captureMessage(String message, ElsLevel level, String url, Map<String, Object> meta) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureMessage(message, level, url, meta);
    }

    public static void captureMessage(String message, ElsLevel level, CaptureOptions options) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureMessage(message, level, options);
    }

    public static void captureEntry(ErrorEntry entry) {
        ElsClient c = activeOrWarn(); if (c != null) c.captureEntry(entry);
    }

    public static CompletableFuture<Void> sendAsync(Throwable exception) {
        ElsClient c = activeOrWarn();
        return c != null ? c.sendAsync(exception) : CompletableFuture.completedFuture(null);
    }

    public static CompletableFuture<Void> sendAsync(Throwable exception, CaptureOptions options) {
        ElsClient c = activeOrWarn();
        return c != null ? c.sendAsync(exception, options) : CompletableFuture.completedFuture(null);
    }

    public static CompletableFuture<Void> flushAsync() {
        ElsClient c = activeOrWarn();
        return c != null ? c.flushAsync() : CompletableFuture.completedFuture(null);
    }

    public static CompletableFuture<Void> flushAsync(Duration timeout) {
        ElsClient c = activeOrWarn();
        return c != null ? c.flushAsync(timeout) : CompletableFuture.completedFuture(null);
    }

    /** Non-throwing health probe. Returns a failure {@link ElsHealthResult} when no client is active. */
    public static CompletableFuture<ElsHealthResult> tryHealthAsync() {
        ElsClient c = activeOrWarn();
        return c != null
                ? c.tryHealthAsync()
                : CompletableFuture.completedFuture(ElsHealthResult.failure(null, Duration.ZERO, "Els.init() was not called"));
    }

    /** Synchronous {@link #tryHealthAsync()}. */
    public static ElsHealthResult tryHealth() {
        return tryHealthAsync().join();
    }

    /** Synchronous {@link #sendAsync(Throwable)} for batch/CLI tools that don't want futures. */
    public static void send(Throwable exception) {
        sendAsync(exception).join();
    }

    /** Synchronous {@link #sendAsync(Throwable, CaptureOptions)} for batch/CLI tools. */
    public static void send(Throwable exception, CaptureOptions options) {
        sendAsync(exception, options).join();
    }

    /** Synchronous {@link #flushAsync()} for batch/CLI tools. */
    public static void flush() {
        flushAsync().join();
    }

    /** Synchronous {@link #flushAsync(Duration)} for batch/CLI tools. */
    public static void flush(Duration timeout) {
        flushAsync(timeout).join();
    }

    /**
     * Returns {@code true} when {@code throwable} represents a retryable send
     * failure. Unwraps {@link CompletionException} / {@link ExecutionException}
     * and walks the {@code getCause()} chain.
     */
    public static boolean isRetryable(Throwable throwable) {
        Throwable t = throwable;
        while (t != null) {
            if (t instanceof ElsSendException) {
                return ((ElsSendException) t).isRetryable();
            }
            t = t.getCause();
        }
        return false;
    }
}
