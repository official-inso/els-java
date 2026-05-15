package dev.insoweb.els;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A single error entry sent to the ELS API. Immutable; construct via
 * {@link #builder()}. Field names map 1:1 to the JSON wire format (the
 * Builder method names match the JSON keys).
 */
public final class ErrorEntry {
    private final String message;
    private final String url;
    private final String timestamp;
    private final String stack;
    private final String componentStack;
    private final ElsLevel level;
    private final ElsSource source;
    private final String userAgent;
    private final String language;
    private final String screenSize;
    private final String viewportSize;
    private final String referrer;
    private final String serviceName;
    private final String deploymentEnv;
    private final String appSlug;
    private final String appVersion;
    private final String sessionId;
    private final Integer httpStatus;
    private final Long durationMs;
    private final Map<String, Object> meta;

    private ErrorEntry(Builder b) {
        this.message = b.message == null ? "" : b.message;
        this.url = b.url == null ? "" : b.url;
        this.timestamp = b.timestamp;
        this.stack = b.stack;
        this.componentStack = b.componentStack;
        this.level = b.level;
        this.source = b.source;
        this.userAgent = b.userAgent;
        this.language = b.language;
        this.screenSize = b.screenSize;
        this.viewportSize = b.viewportSize;
        this.referrer = b.referrer;
        this.serviceName = b.serviceName;
        this.deploymentEnv = b.deploymentEnv;
        this.appSlug = b.appSlug;
        this.appVersion = b.appVersion;
        this.sessionId = b.sessionId;
        this.httpStatus = b.httpStatus;
        this.durationMs = b.durationMs;
        this.meta = b.meta == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(b.meta));
    }

    public String message() { return message; }
    public String url() { return url; }
    public String timestamp() { return timestamp; }
    public String stack() { return stack; }
    public String componentStack() { return componentStack; }
    public ElsLevel level() { return level; }
    public ElsSource source() { return source; }
    public String userAgent() { return userAgent; }
    public String language() { return language; }
    public String screenSize() { return screenSize; }
    public String viewportSize() { return viewportSize; }
    public String referrer() { return referrer; }
    public String serviceName() { return serviceName; }
    public String deploymentEnv() { return deploymentEnv; }
    public String appSlug() { return appSlug; }
    public String appVersion() { return appVersion; }
    public String sessionId() { return sessionId; }
    public Integer httpStatus() { return httpStatus; }
    public Long durationMs() { return durationMs; }
    public Map<String, Object> meta() { return meta; }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.message = this.message;
        b.url = this.url;
        b.timestamp = this.timestamp;
        b.stack = this.stack;
        b.componentStack = this.componentStack;
        b.level = this.level;
        b.source = this.source;
        b.userAgent = this.userAgent;
        b.language = this.language;
        b.screenSize = this.screenSize;
        b.viewportSize = this.viewportSize;
        b.referrer = this.referrer;
        b.serviceName = this.serviceName;
        b.deploymentEnv = this.deploymentEnv;
        b.appSlug = this.appSlug;
        b.appVersion = this.appVersion;
        b.sessionId = this.sessionId;
        b.httpStatus = this.httpStatus;
        b.durationMs = this.durationMs;
        b.meta = this.meta == null ? null : new LinkedHashMap<>(this.meta);
        return b;
    }

    public static final class Builder {
        String message;
        String url;
        String timestamp;
        String stack;
        String componentStack;
        ElsLevel level;
        ElsSource source;
        String userAgent;
        String language;
        String screenSize;
        String viewportSize;
        String referrer;
        String serviceName;
        String deploymentEnv;
        String appSlug;
        String appVersion;
        String sessionId;
        Integer httpStatus;
        Long durationMs;
        Map<String, Object> meta;

        public Builder message(String v) { this.message = v; return this; }
        public Builder url(String v) { this.url = v; return this; }
        public Builder timestamp(String v) { this.timestamp = v; return this; }
        public Builder stack(String v) { this.stack = v; return this; }
        public Builder componentStack(String v) { this.componentStack = v; return this; }
        public Builder level(ElsLevel v) { this.level = v; return this; }
        public Builder source(ElsSource v) { this.source = v; return this; }
        public Builder userAgent(String v) { this.userAgent = v; return this; }
        public Builder language(String v) { this.language = v; return this; }
        public Builder screenSize(String v) { this.screenSize = v; return this; }
        public Builder viewportSize(String v) { this.viewportSize = v; return this; }
        public Builder referrer(String v) { this.referrer = v; return this; }
        public Builder serviceName(String v) { this.serviceName = v; return this; }
        public Builder deploymentEnv(String v) { this.deploymentEnv = v; return this; }
        public Builder appSlug(String v) { this.appSlug = v; return this; }
        public Builder appVersion(String v) { this.appVersion = v; return this; }
        public Builder sessionId(String v) { this.sessionId = v; return this; }
        public Builder httpStatus(Integer v) { this.httpStatus = v; return this; }
        public Builder durationMs(Long v) { this.durationMs = v; return this; }

        public Builder meta(Map<String, Object> v) { this.meta = v; return this; }
        public Builder putMeta(String key, Object value) {
            Objects.requireNonNull(key, "key");
            if (this.meta == null) this.meta = new LinkedHashMap<>();
            this.meta.put(key, value);
            return this;
        }

        public ErrorEntry build() { return new ErrorEntry(this); }
    }
}
