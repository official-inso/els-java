package dev.insoweb.els.internal;

import dev.insoweb.els.ElsAuthScheme;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ElsSendException;
import dev.insoweb.els.ErrorEntry;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * HTTP transport for the ELS API. Mirrors the retry / backoff semantics of the
 * Go and C# SDKs: 5xx and 429 are retryable, 4xx (except 429) is permanent,
 * network errors are retryable. Honors {@code Retry-After}.
 */
public final class HttpTransport {
    private static final String SINGLE_ENDPOINT = "/errors";
    private static final String BATCH_ENDPOINT = "/errors/batch";
    private static final String HEALTH_ENDPOINT = "/health";
    private static final String USER_AGENT;

    static {
        String version = "0.1.0";
        Package pkg = HttpTransport.class.getPackage();
        if (pkg != null && pkg.getImplementationVersion() != null) {
            version = pkg.getImplementationVersion();
        }
        USER_AGENT = "inso-els-java/" + version + " (" + System.getProperty("java.version") + ")";
    }

    private final ElsOptions options;
    private final String endpoint;
    private final HttpClient http;
    private final DebugLog debug;
    private final Random random = new Random();

    public HttpTransport(ElsOptions options, String endpoint, DebugLog debug) {
        this.options = options;
        this.endpoint = endpoint;
        this.debug = debug;
        this.http = options.httpClient() != null
                ? options.httpClient()
                : HttpClient.newBuilder()
                        .connectTimeout(options.timeout())
                        .build();
    }

    public CompletableFuture<Void> sendBatchAsync(List<ErrorEntry> entries) {
        byte[] payload = JsonWriter.write(toBatchPayload(entries)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return doWithRetryAsync(BATCH_ENDPOINT, payload);
    }

    public CompletableFuture<Void> sendSingleAsync(ErrorEntry entry) {
        byte[] payload = JsonWriter.write(serializeEntry(entry)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return doWithRetryAsync(SINGLE_ENDPOINT, payload);
    }

    public CompletableFuture<Void> healthAsync() {
        HttpRequest req = HttpRequest.newBuilder(URI.create(endpoint + HEALTH_ENDPOINT))
                .timeout(options.timeout())
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenCompose(resp -> {
                    int sc = resp.statusCode();
                    if (sc >= 200 && sc < 300) {
                        return CompletableFuture.completedFuture(null);
                    }
                    boolean retryable = sc >= 500 || sc == 429;
                    CompletableFuture<Void> failed = new CompletableFuture<>();
                    failed.completeExceptionally(new ElsSendException(
                            sc, retryable, "Health check returned HTTP " + sc, resp.body()));
                    return failed;
                })
                .exceptionallyCompose(ex -> {
                    Throwable cause = unwrap(ex);
                    if (cause instanceof ElsSendException) {
                        return CompletableFuture.failedFuture(cause);
                    }
                    CompletableFuture<Void> failed = new CompletableFuture<>();
                    failed.completeExceptionally(new ElsSendException(
                            0, true, "Health check failed: " + cause.getMessage(), null, cause));
                    return failed;
                });
    }

    private CompletableFuture<Void> doWithRetryAsync(String path, byte[] payload) {
        URI url = URI.create(endpoint + path);
        return attempt(url, payload, 0, new AtomicReference<>());
    }

    private CompletableFuture<Void> attempt(URI url, byte[] payload, int attempt, AtomicReference<Throwable> lastError) {
        CompletableFuture<Void> delayFuture = attempt == 0
                ? CompletableFuture.completedFuture(null)
                : sleep(computeBackoff(attempt - 1));

        return delayFuture.thenCompose(ignored -> {
            HttpRequest.Builder reqB = HttpRequest.newBuilder(url)
                    .timeout(options.timeout())
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("User-Agent", USER_AGENT)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(payload));
            applyAuth(reqB);

            return http.sendAsync(reqB.build(), HttpResponse.BodyHandlers.ofString())
                    .thenCompose(resp -> {
                        int sc = resp.statusCode();
                        if (sc >= 200 && sc < 300) return CompletableFuture.<Void>completedFuture(null);

                        String body = resp.body();
                        if (sc == 429 && attempt < options.maxRetries()) {
                            Duration retryAfter = parseRetryAfter(resp, attempt);
                            debug.write("429 retry-after=%dms", retryAfter.toMillis());
                            lastError.set(new ElsSendException(429, true, "HTTP 429 Too Many Requests", body));
                            return sleep(retryAfter).thenCompose(x -> attempt(url, payload, attempt + 1, lastError));
                        }
                        if (sc >= 500) {
                            lastError.set(new ElsSendException(sc, true, "HTTP " + sc, body));
                            if (attempt < options.maxRetries()) {
                                return attempt(url, payload, attempt + 1, lastError);
                            }
                            CompletableFuture<Void> failed = new CompletableFuture<>();
                            failed.completeExceptionally(lastError.get());
                            return failed;
                        }
                        // 4xx (except 429) → permanent
                        CompletableFuture<Void> failed = new CompletableFuture<>();
                        failed.completeExceptionally(new ElsSendException(sc, false, "HTTP " + sc, body));
                        return failed;
                    })
                    .exceptionallyCompose(ex -> {
                        Throwable cause = unwrap(ex);
                        if (cause instanceof ElsSendException) {
                            // Already wrapped — bubble up so the caller sees the typed exception.
                            return CompletableFuture.failedFuture(cause);
                        }
                        // Network error → retryable
                        debug.write("transport error: %s", cause.getMessage());
                        lastError.set(new ElsSendException(0, true, "Network error: " + cause.getMessage(), null, cause));
                        if (attempt < options.maxRetries()) {
                            return attempt(url, payload, attempt + 1, lastError);
                        }
                        return CompletableFuture.failedFuture(lastError.get());
                    });
        });
    }

    private Duration computeBackoff(int retryNumber) {
        double baseMs = options.retryBaseDelay().toMillis() * Math.pow(2, retryNumber);
        double jitter = (random.nextDouble() * 0.2 - 0.1) * baseMs; // +-10%
        long total = Math.max(0, (long) (baseMs + jitter));
        return Duration.ofMillis(total);
    }

    private static Duration parseRetryAfter(HttpResponse<?> resp, int attempt) {
        return resp.headers().firstValue("Retry-After")
                .map(value -> {
                    try {
                        long seconds = Long.parseLong(value.trim());
                        return Duration.ofSeconds(seconds);
                    } catch (NumberFormatException ignored) {
                        return null;
                    }
                })
                .filter(d -> d != null && !d.isNegative())
                .orElse(Duration.ofSeconds(1L << Math.min(attempt, 4)));
    }

    private void applyAuth(HttpRequest.Builder req) {
        if (options.authScheme() == ElsAuthScheme.API_KEY_HEADER) {
            req.header("X-API-Key", options.apiKey());
        } else {
            req.header("Authorization", "Bearer " + options.apiKey());
        }
    }

    private static CompletableFuture<Void> sleep(Duration d) {
        if (d == null || d.isZero() || d.isNegative()) return CompletableFuture.completedFuture(null);
        CompletableFuture<Void> future = new CompletableFuture<>();
        SCHEDULER.schedule(() -> future.complete(null), d.toMillis(), TimeUnit.MILLISECONDS);
        return future;
    }

    private static final java.util.concurrent.ScheduledExecutorService SCHEDULER =
            java.util.concurrent.Executors.newScheduledThreadPool(1, r -> {
                Thread t = new Thread(r, "els-transport-scheduler");
                t.setDaemon(true);
                return t;
            });

    private static Throwable unwrap(Throwable t) {
        while ((t instanceof CompletionException || t instanceof java.util.concurrent.ExecutionException) && t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

    private static Map<String, Object> toBatchPayload(List<ErrorEntry> entries) {
        Map<String, Object> body = new LinkedHashMap<>();
        java.util.List<Map<String, Object>> array = new java.util.ArrayList<>(entries.size());
        for (ErrorEntry e : entries) {
            array.add(serializeEntry(e));
        }
        body.put("errors", array);
        return body;
    }

    /** Serializes an {@link ErrorEntry} into a wire-compat camelCase map. */
    public static Map<String, Object> serializeEntry(ErrorEntry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        putIfPresent(m, "message", e.message());
        putIfPresent(m, "url", e.url());
        putIfPresent(m, "timestamp", e.timestamp());
        putIfPresent(m, "stack", e.stack());
        putIfPresent(m, "componentStack", e.componentStack());
        if (e.level() != null) m.put("level", e.level().wireValue());
        if (e.source() != null) m.put("source", e.source().wireValue());
        putIfPresent(m, "userAgent", e.userAgent());
        putIfPresent(m, "language", e.language());
        putIfPresent(m, "screenSize", e.screenSize());
        putIfPresent(m, "viewportSize", e.viewportSize());
        putIfPresent(m, "referrer", e.referrer());
        putIfPresent(m, "serviceName", e.serviceName());
        putIfPresent(m, "deploymentEnv", e.deploymentEnv());
        putIfPresent(m, "appSlug", e.appSlug());
        putIfPresent(m, "appVersion", e.appVersion());
        putIfPresent(m, "sessionId", e.sessionId());
        if (e.httpStatus() != null) m.put("httpStatus", e.httpStatus());
        if (e.durationMs() != null) m.put("durationMs", e.durationMs());
        if (e.meta() != null && !e.meta().isEmpty()) m.put("meta", e.meta());
        return m;
    }

    private static void putIfPresent(Map<String, Object> m, String key, String value) {
        if (value != null && !value.isEmpty()) m.put(key, value);
    }
}
