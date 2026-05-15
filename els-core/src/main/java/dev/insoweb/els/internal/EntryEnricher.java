package dev.insoweb.els.internal;

import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ErrorEntry;
import dev.insoweb.els.UserContext;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

/**
 * Applies SDK defaults and per-call overrides to entries before they are
 * enqueued (or sent synchronously). Handles user context, exception causes,
 * default URL fallback, and timestamps.
 */
public final class EntryEnricher {
    private static final int MAX_CAUSE_DEPTH = 8;
    private static final DateTimeFormatter ISO_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSSXXX");

    private final ElsOptions options;
    private final Supplier<String> sessionIdProvider;
    private final Supplier<UserContext> userProvider;

    public EntryEnricher(ElsOptions options, Supplier<String> sessionIdProvider, Supplier<UserContext> userProvider) {
        this.options = options;
        this.sessionIdProvider = sessionIdProvider;
        this.userProvider = userProvider;
    }

    public static String nowIso() {
        return Instant.now().atOffset(ZoneOffset.UTC).format(ISO_FORMAT);
    }

    /** Builds an entry from a throwable. */
    public ErrorEntry fromThrowable(Throwable t) {
        return ErrorEntry.builder()
                .message(t.getMessage() != null ? t.getMessage() : t.getClass().getName())
                .stack(StackTraceCapture.fromThrowable(t))
                .build();
    }

    /** Builds an entry from a message + level. */
    public ErrorEntry fromMessage(String message, ElsLevel level) {
        return ErrorEntry.builder()
                .message(message != null ? message : "")
                .level(level)
                .build();
    }

    /**
     * Applies {@code captureOptions} (per-call overrides), client defaults,
     * and user context to {@code entry}. Returns the resulting entry.
     */
    public ErrorEntry apply(ErrorEntry entry, CaptureOptions captureOptions) {
        if (entry == null) throw new IllegalArgumentException("entry must not be null");

        // Step 1: apply per-call overrides + merge meta.
        ErrorEntry.Builder b = entry.toBuilder();
        Map<String, Object> meta = entry.meta() != null ? new LinkedHashMap<>(entry.meta()) : null;

        if (captureOptions != null) {
            if (captureOptions.url() != null) b.url(captureOptions.url());
            if (captureOptions.level() != null) b.level(captureOptions.level());
            if (captureOptions.source() != null) b.source(captureOptions.source());
            if (captureOptions.stack() != null) b.stack(captureOptions.stack());
            if (captureOptions.componentStack() != null) b.componentStack(captureOptions.componentStack());
            if (captureOptions.userAgent() != null) b.userAgent(captureOptions.userAgent());
            if (captureOptions.language() != null) b.language(captureOptions.language());
            if (captureOptions.referrer() != null) b.referrer(captureOptions.referrer());
            if (captureOptions.sessionId() != null) b.sessionId(captureOptions.sessionId());
            if (captureOptions.serviceName() != null) b.serviceName(captureOptions.serviceName());
            if (captureOptions.appVersion() != null) b.appVersion(captureOptions.appVersion());
            if (captureOptions.httpStatus() != null) b.httpStatus(captureOptions.httpStatus());
            if (captureOptions.durationMs() != null) b.durationMs(captureOptions.durationMs());

            if (captureOptions.meta() != null) {
                if (meta == null) meta = new LinkedHashMap<>();
                meta.putAll(captureOptions.meta());
            }
            if (captureOptions.cause() != null) {
                List<String> causes = walkCauses(captureOptions.cause());
                if (!causes.isEmpty()) {
                    if (meta == null) meta = new LinkedHashMap<>();
                    meta.put("error.causes", causes);
                }
            }
        }

        // Re-materialize so we can read getters for the second pass.
        ErrorEntry intermediate = b.meta(meta).build();

        ErrorEntry.Builder out = intermediate.toBuilder();
        Map<String, Object> finalMeta = intermediate.meta() != null ? new LinkedHashMap<>(intermediate.meta()) : null;

        if (intermediate.level() == null) out.level(options.defaultLevel());
        if (intermediate.source() == null) out.source(options.defaultSource());
        if (isBlank(intermediate.timestamp())) out.timestamp(nowIso());
        if (isBlank(intermediate.sessionId())) out.sessionId(sessionIdProvider.get());
        if (isBlank(intermediate.appSlug())) out.appSlug(options.appSlug());
        if (isBlank(intermediate.deploymentEnv())) out.deploymentEnv(options.deploymentEnv());
        if (isBlank(intermediate.serviceName())) out.serviceName(options.serviceName());
        if (isBlank(intermediate.appVersion())) out.appVersion(options.appVersion());

        // User context enrichment
        UserContext user = userProvider.get();
        if (user != null) {
            if (finalMeta == null) finalMeta = new LinkedHashMap<>();
            if (!isBlank(user.id())) finalMeta.put("user.id", user.id());
            if (!isBlank(user.email())) finalMeta.put("user.email", user.email());
            if (!isBlank(user.name())) finalMeta.put("user.name", user.name());
            if (user.extra() != null) {
                for (Map.Entry<String, Object> kv : user.extra().entrySet()) {
                    finalMeta.put("user." + kv.getKey(), kv.getValue());
                }
            }
        }

        if (finalMeta != null && !finalMeta.isEmpty()) {
            out.meta(finalMeta);
        }

        // Default URL fallback: better to log "<appSlug>" / "unknown" than to
        // fail server-side validation when the caller forgot to set a URL.
        if (isBlank(intermediate.url())) {
            String fallback = !isBlank(options.appSlug()) ? options.appSlug() : "unknown";
            out.url(fallback);
        }

        return out.build();
    }

    private static List<String> walkCauses(Throwable root) {
        List<String> causes = new ArrayList<>();
        Throwable t = unwrap(root);
        Throwable current = t.getCause();
        int depth = 0;
        while (current != null && depth < MAX_CAUSE_DEPTH) {
            causes.add(current.getMessage() != null ? current.getMessage() : current.getClass().getName());
            current = current.getCause();
            depth++;
        }
        return causes;
    }

    private static Throwable unwrap(Throwable t) {
        while ((t instanceof CompletionException || t instanceof ExecutionException) && t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isEmpty();
    }
}
