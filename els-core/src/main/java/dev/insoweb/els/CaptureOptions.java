package dev.insoweb.els;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Per-call overrides applied to an {@link ErrorEntry} by the SDK when it is
 * captured. All fields are optional — leave at {@code null} to inherit the
 * value from the entry or the client defaults.
 *
 * <p>Construct via {@link #builder()}.</p>
 */
public final class CaptureOptions {
    public static final CaptureOptions EMPTY = builder().build();

    private final String url;
    private final ElsLevel level;
    private final ElsSource source;
    private final String stack;
    private final String componentStack;
    private final String userAgent;
    private final String language;
    private final String referrer;
    private final String sessionId;
    private final String serviceName;
    private final String appVersion;
    private final Integer httpStatus;
    private final Long durationMs;
    private final Map<String, Object> meta;
    private final Throwable cause;

    private CaptureOptions(Builder b) {
        this.url = b.url;
        this.level = b.level;
        this.source = b.source;
        this.stack = b.stack;
        this.componentStack = b.componentStack;
        this.userAgent = b.userAgent;
        this.language = b.language;
        this.referrer = b.referrer;
        this.sessionId = b.sessionId;
        this.serviceName = b.serviceName;
        this.appVersion = b.appVersion;
        this.httpStatus = b.httpStatus;
        this.durationMs = b.durationMs;
        this.meta = b.meta == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(b.meta));
        this.cause = b.cause;
    }

    public String url() { return url; }
    public ElsLevel level() { return level; }
    public ElsSource source() { return source; }
    public String stack() { return stack; }
    public String componentStack() { return componentStack; }
    public String userAgent() { return userAgent; }
    public String language() { return language; }
    public String referrer() { return referrer; }
    public String sessionId() { return sessionId; }
    public String serviceName() { return serviceName; }
    public String appVersion() { return appVersion; }
    public Integer httpStatus() { return httpStatus; }
    public Long durationMs() { return durationMs; }
    public Map<String, Object> meta() { return meta; }
    public Throwable cause() { return cause; }

    public static Builder builder() { return new Builder(); }

    /** Shorthand for {@code builder().url(url).build()}. */
    public static CaptureOptions of(String url) {
        return builder().url(url).build();
    }

    /** Shorthand for {@code builder().url(url).level(level).build()}. */
    public static CaptureOptions of(String url, ElsLevel level) {
        return builder().url(url).level(level).build();
    }

    /** Shorthand for {@code builder().url(url).level(level).meta(meta).build()}. */
    public static CaptureOptions of(String url, ElsLevel level, Map<String, Object> meta) {
        return builder().url(url).level(level).meta(meta).build();
    }

    /** Shorthand for {@code builder().level(level).build()} — when only the level matters. */
    public static CaptureOptions withLevel(ElsLevel level) {
        return builder().level(level).build();
    }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.url = this.url;
        b.level = this.level;
        b.source = this.source;
        b.stack = this.stack;
        b.componentStack = this.componentStack;
        b.userAgent = this.userAgent;
        b.language = this.language;
        b.referrer = this.referrer;
        b.sessionId = this.sessionId;
        b.serviceName = this.serviceName;
        b.appVersion = this.appVersion;
        b.httpStatus = this.httpStatus;
        b.durationMs = this.durationMs;
        b.meta = this.meta == null ? null : new LinkedHashMap<>(this.meta);
        b.cause = this.cause;
        return b;
    }

    public static final class Builder {
        private String url;
        private ElsLevel level;
        private ElsSource source;
        private String stack;
        private String componentStack;
        private String userAgent;
        private String language;
        private String referrer;
        private String sessionId;
        private String serviceName;
        private String appVersion;
        private Integer httpStatus;
        private Long durationMs;
        private Map<String, Object> meta;
        private Throwable cause;

        public Builder url(String v) { this.url = v; return this; }
        public Builder level(ElsLevel v) { this.level = v; return this; }
        public Builder source(ElsSource v) { this.source = v; return this; }
        public Builder stack(String v) { this.stack = v; return this; }
        public Builder componentStack(String v) { this.componentStack = v; return this; }
        public Builder userAgent(String v) { this.userAgent = v; return this; }
        public Builder language(String v) { this.language = v; return this; }
        public Builder referrer(String v) { this.referrer = v; return this; }
        public Builder sessionId(String v) { this.sessionId = v; return this; }
        public Builder serviceName(String v) { this.serviceName = v; return this; }
        public Builder appVersion(String v) { this.appVersion = v; return this; }
        public Builder httpStatus(Integer v) { this.httpStatus = v; return this; }
        public Builder durationMs(Long v) { this.durationMs = v; return this; }

        public Builder meta(Map<String, Object> v) { this.meta = v; return this; }
        public Builder putMeta(String key, Object value) {
            Objects.requireNonNull(key, "key");
            if (this.meta == null) this.meta = new LinkedHashMap<>();
            this.meta.put(key, value);
            return this;
        }

        /**
         * Exception whose {@code getCause()} chain will be flattened into
         * {@code meta["error.causes"]}. {@link java.util.concurrent.CompletionException}
         * and {@link java.util.concurrent.ExecutionException} wrappers are unwrapped.
         */
        public Builder cause(Throwable v) { this.cause = v; return this; }

        public CaptureOptions build() { return new CaptureOptions(this); }
    }
}
