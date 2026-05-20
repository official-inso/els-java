package dev.insoweb.els;

import java.io.Writer;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Configuration for an {@link ElsClient}. Immutable; construct via
 * {@link #builder()}. All defaults are set; only {@link #apiKey()} is
 * required. The ELS endpoint is hardcoded ({@value #DEFAULT_ENDPOINT}) and
 * does not need to be configured.
 */
public final class ElsOptions {

    /** Hardcoded ELS endpoint. Callers do not need to set it. */
    public static final String DEFAULT_ENDPOINT = "https://api.insoweb.ru/els";

    /**
     * Resolves the endpoint: always {@link #DEFAULT_ENDPOINT}. Internal
     * (undocumented) override via system property {@code els.endpoint} or env
     * {@code ELS_ENDPOINT} — for tests and self-hosted installs only, not part
     * of the public API.
     */
    static String resolveEndpoint() {
        String prop = System.getProperty("els.endpoint");
        if (prop != null && !prop.trim().isEmpty()) return prop;
        String env = System.getenv("ELS_ENDPOINT");
        if (env != null && !env.trim().isEmpty()) return env;
        return DEFAULT_ENDPOINT;
    }

    // --- Required ---
    private final String apiKey;
    // Endpoint is hardcoded (see DEFAULT_ENDPOINT); kept internal for transport.
    private final String endpoint;

    // --- Identity ---
    private final String appSlug;
    private final String deploymentEnv;
    private final String serviceName;
    private final String appVersion;

    // --- Batching ---
    private final int batchSize;
    private final Duration batchInterval;
    private final int bufferSize;

    // --- Retry / timeout ---
    private final int maxRetries;
    private final Duration retryBaseDelay;
    private final Duration timeout;
    private final Duration flushTimeout;

    // --- Disk buffer ---
    private final String bufferDir;
    private final long maxBufferFileSize;
    private final String bufferFileName;

    // --- Filter / sampling ---
    private final ElsLevel minLevel;
    private final double sampleRate;
    private final boolean alwaysCaptureCritical;

    // --- Hooks ---
    private final Function<ErrorEntry, ErrorEntry> beforeSend;
    private final Function<ErrorEntry, CompletableFuture<ErrorEntry>> beforeSendAsync;
    private final Consumer<Throwable> onError;

    // --- Defaults ---
    private final ElsLevel defaultLevel;
    private final ElsSource defaultSource;

    // --- Advanced ---
    private final HttpClient httpClient;
    private final ElsAuthScheme authScheme;
    private final boolean debug;
    private final Writer debugWriter;
    private final boolean autoFlushOnExit;

    private ElsOptions(Builder b) {
        this.endpoint = b.endpoint;
        this.apiKey = b.apiKey;
        this.appSlug = b.appSlug;
        this.deploymentEnv = b.deploymentEnv;
        this.serviceName = b.serviceName;
        this.appVersion = b.appVersion;
        this.batchSize = b.batchSize;
        this.batchInterval = b.batchInterval;
        this.bufferSize = b.bufferSize;
        this.maxRetries = b.maxRetries;
        this.retryBaseDelay = b.retryBaseDelay;
        this.timeout = b.timeout;
        this.flushTimeout = b.flushTimeout;
        this.bufferDir = b.bufferDir;
        this.maxBufferFileSize = b.maxBufferFileSize;
        this.bufferFileName = b.bufferFileName;
        this.minLevel = b.minLevel;
        this.sampleRate = b.sampleRate;
        this.alwaysCaptureCritical = b.alwaysCaptureCritical;
        this.beforeSend = b.beforeSend;
        this.beforeSendAsync = b.beforeSendAsync;
        this.onError = b.onError;
        this.defaultLevel = b.defaultLevel;
        this.defaultSource = b.defaultSource;
        this.httpClient = b.httpClient;
        this.authScheme = b.authScheme;
        this.debug = b.debug;
        this.debugWriter = b.debugWriter;
        this.autoFlushOnExit = b.autoFlushOnExit;
    }

    public String endpoint() { return endpoint; }
    public String apiKey() { return apiKey; }
    public String appSlug() { return appSlug; }
    public String deploymentEnv() { return deploymentEnv; }
    public String serviceName() { return serviceName; }
    public String appVersion() { return appVersion; }
    public int batchSize() { return batchSize; }
    public Duration batchInterval() { return batchInterval; }
    public int bufferSize() { return bufferSize; }
    public int maxRetries() { return maxRetries; }
    public Duration retryBaseDelay() { return retryBaseDelay; }
    public Duration timeout() { return timeout; }
    public Duration flushTimeout() { return flushTimeout; }
    public String bufferDir() { return bufferDir; }
    public long maxBufferFileSize() { return maxBufferFileSize; }
    public String bufferFileName() { return bufferFileName; }
    public ElsLevel minLevel() { return minLevel; }
    public double sampleRate() { return sampleRate; }
    public boolean alwaysCaptureCritical() { return alwaysCaptureCritical; }
    public Function<ErrorEntry, ErrorEntry> beforeSend() { return beforeSend; }
    public Function<ErrorEntry, CompletableFuture<ErrorEntry>> beforeSendAsync() { return beforeSendAsync; }
    public Consumer<Throwable> onError() { return onError; }
    public ElsLevel defaultLevel() { return defaultLevel; }
    public ElsSource defaultSource() { return defaultSource; }
    public HttpClient httpClient() { return httpClient; }
    public ElsAuthScheme authScheme() { return authScheme; }
    public boolean debug() { return debug; }
    public Writer debugWriter() { return debugWriter; }
    public boolean autoFlushOnExit() { return autoFlushOnExit; }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.endpoint = this.endpoint;
        b.apiKey = this.apiKey;
        b.appSlug = this.appSlug;
        b.deploymentEnv = this.deploymentEnv;
        b.serviceName = this.serviceName;
        b.appVersion = this.appVersion;
        b.batchSize = this.batchSize;
        b.batchInterval = this.batchInterval;
        b.bufferSize = this.bufferSize;
        b.maxRetries = this.maxRetries;
        b.retryBaseDelay = this.retryBaseDelay;
        b.timeout = this.timeout;
        b.flushTimeout = this.flushTimeout;
        b.bufferDir = this.bufferDir;
        b.maxBufferFileSize = this.maxBufferFileSize;
        b.bufferFileName = this.bufferFileName;
        b.minLevel = this.minLevel;
        b.sampleRate = this.sampleRate;
        b.alwaysCaptureCritical = this.alwaysCaptureCritical;
        b.beforeSend = this.beforeSend;
        b.beforeSendAsync = this.beforeSendAsync;
        b.onError = this.onError;
        b.defaultLevel = this.defaultLevel;
        b.defaultSource = this.defaultSource;
        b.httpClient = this.httpClient;
        b.authScheme = this.authScheme;
        b.debug = this.debug;
        b.debugWriter = this.debugWriter;
        b.autoFlushOnExit = this.autoFlushOnExit;
        return b;
    }

    /**
     * Returns a list of configuration problems. Empty list = options are
     * acceptable. Unlike the {@link ElsClient} constructor, this method does
     * not throw — callers can use it for startup linting or health endpoints.
     */
    public List<String> validate() {
        List<String> issues = new ArrayList<>();
        if (isBlank(apiKey)) issues.add("apiKey is required.");
        if (!isBlank(endpoint)) {
            try {
                URI uri = new URI(endpoint);
                if (uri.getScheme() == null || uri.getHost() == null) {
                    issues.add("endpoint '" + endpoint + "' is not a valid absolute URI.");
                }
            } catch (URISyntaxException e) {
                issues.add("endpoint '" + endpoint + "' is not a valid URI: " + e.getMessage());
            }
        }
        if (batchSize <= 0) issues.add("batchSize must be positive.");
        if (bufferSize <= 0) issues.add("bufferSize must be positive.");
        if (maxRetries < 0) issues.add("maxRetries must not be negative.");
        if (batchInterval == null || batchInterval.isZero() || batchInterval.isNegative())
            issues.add("batchInterval must be positive.");
        if (retryBaseDelay == null || retryBaseDelay.isZero() || retryBaseDelay.isNegative())
            issues.add("retryBaseDelay must be positive.");
        if (timeout == null || timeout.isZero() || timeout.isNegative())
            issues.add("timeout must be positive.");
        if (flushTimeout == null || flushTimeout.isZero() || flushTimeout.isNegative())
            issues.add("flushTimeout must be positive.");
        if (maxBufferFileSize <= 0) issues.add("maxBufferFileSize must be positive.");
        if (Double.isNaN(sampleRate) || sampleRate < 0.0 || sampleRate > 1.0)
            issues.add("sampleRate must be in [0.0, 1.0] (got " + sampleRate + ").");
        if (appVersion != null && appVersion.length() > 128)
            issues.add("appVersion must be at most 128 characters (got " + appVersion.length() + ").");
        return Collections.unmodifiableList(issues);
    }

    /**
     * Normalizes the options (applies defaults to non-positive numeric
     * fields, trims trailing slash from endpoint, clamps {@code sampleRate}).
     * Throws {@link ElsConfigurationException} listing <em>every</em> missing
     * required field or malformed value at once — callers don't have to
     * re-run the build/fix loop multiple times.
     */
    public ElsOptions normalize() {
        List<String> issues = new ArrayList<>();
        if (isBlank(apiKey)) issues.add("apiKey is required");
        if (!isBlank(endpoint)) {
            try {
                URI uri = new URI(endpoint);
                if (uri.getScheme() == null || uri.getHost() == null) {
                    issues.add("endpoint '" + endpoint + "' is not a valid absolute URI");
                }
            } catch (URISyntaxException e) {
                issues.add("endpoint '" + endpoint + "' is not a valid URI: " + e.getMessage());
            }
        }
        if (!Double.isNaN(sampleRate) && (sampleRate < 0.0 || sampleRate > 1.0)) {
            issues.add("sampleRate must be in [0.0, 1.0] (got " + sampleRate + ")");
        }
        if (appVersion != null && appVersion.length() > 128) {
            issues.add("appVersion must be at most 128 characters (got " + appVersion.length() + ")");
        }
        if (!issues.isEmpty()) {
            throw new ElsConfigurationException("Invalid ElsOptions: " + String.join("; ", issues) + ".");
        }

        double sample = Double.isNaN(sampleRate) ? 1.0 : sampleRate;

        return toBuilder()
                .endpoint(stripTrailingSlash(endpoint))
                .batchSize(batchSize <= 0 ? 50 : batchSize)
                .batchInterval(positiveOr(batchInterval, Duration.ofSeconds(5)))
                .bufferSize(bufferSize <= 0 ? 1000 : bufferSize)
                .maxRetries(maxRetries < 0 ? 3 : maxRetries)
                .retryBaseDelay(positiveOr(retryBaseDelay, Duration.ofSeconds(1)))
                .timeout(positiveOr(timeout, Duration.ofSeconds(10)))
                .flushTimeout(positiveOr(flushTimeout, Duration.ofSeconds(10)))
                .maxBufferFileSize(maxBufferFileSize <= 0 ? 100L * 1024 * 1024 : maxBufferFileSize)
                .bufferFileName(isBlank(bufferFileName) ? ".els-buffer.jsonl" : bufferFileName)
                .sampleRate(sample)
                .build();
    }

    private static Duration positiveOr(Duration d, Duration fallback) {
        return d != null && !d.isZero() && !d.isNegative() ? d : fallback;
    }

    private static String stripTrailingSlash(String s) {
        if (s == null) return null;
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static final class Builder {
        private String endpoint = resolveEndpoint();
        private String apiKey = "";
        private String appSlug;
        private String deploymentEnv;
        private String serviceName;
        private String appVersion;
        private int batchSize = 50;
        private Duration batchInterval = Duration.ofSeconds(5);
        private int bufferSize = 1000;
        private int maxRetries = 3;
        private Duration retryBaseDelay = Duration.ofSeconds(1);
        private Duration timeout = Duration.ofSeconds(10);
        private Duration flushTimeout = Duration.ofSeconds(10);
        private String bufferDir;
        private long maxBufferFileSize = 100L * 1024 * 1024;
        private String bufferFileName = ".els-buffer.jsonl";
        private ElsLevel minLevel;
        private double sampleRate = 1.0;
        private boolean alwaysCaptureCritical = true;
        private Function<ErrorEntry, ErrorEntry> beforeSend;
        private Function<ErrorEntry, CompletableFuture<ErrorEntry>> beforeSendAsync;
        private Consumer<Throwable> onError;
        private ElsLevel defaultLevel = ElsLevel.ERROR;
        private ElsSource defaultSource = ElsSource.SERVER;
        private HttpClient httpClient;
        private ElsAuthScheme authScheme = ElsAuthScheme.BEARER;
        private boolean debug;
        private Writer debugWriter;
        private boolean autoFlushOnExit = true;

        public Builder endpoint(String v) { this.endpoint = v; return this; }
        public Builder apiKey(String v) { this.apiKey = v; return this; }
        public Builder appSlug(String v) { this.appSlug = v; return this; }
        public Builder deploymentEnv(String v) { this.deploymentEnv = v; return this; }
        public Builder serviceName(String v) { this.serviceName = v; return this; }
        public Builder appVersion(String v) { this.appVersion = v; return this; }
        public Builder batchSize(int v) { this.batchSize = v; return this; }
        public Builder batchInterval(Duration v) { this.batchInterval = v; return this; }
        public Builder bufferSize(int v) { this.bufferSize = v; return this; }
        public Builder maxRetries(int v) { this.maxRetries = v; return this; }
        public Builder retryBaseDelay(Duration v) { this.retryBaseDelay = v; return this; }
        public Builder timeout(Duration v) { this.timeout = v; return this; }
        public Builder flushTimeout(Duration v) { this.flushTimeout = v; return this; }
        public Builder bufferDir(String v) { this.bufferDir = v; return this; }
        public Builder maxBufferFileSize(long v) { this.maxBufferFileSize = v; return this; }
        public Builder bufferFileName(String v) { this.bufferFileName = v; return this; }
        public Builder minLevel(ElsLevel v) { this.minLevel = v; return this; }
        public Builder sampleRate(double v) { this.sampleRate = v; return this; }
        public Builder alwaysCaptureCritical(boolean v) { this.alwaysCaptureCritical = v; return this; }
        public Builder beforeSend(Function<ErrorEntry, ErrorEntry> v) { this.beforeSend = v; return this; }
        public Builder beforeSendAsync(Function<ErrorEntry, CompletableFuture<ErrorEntry>> v) { this.beforeSendAsync = v; return this; }
        public Builder onError(Consumer<Throwable> v) { this.onError = v; return this; }
        public Builder defaultLevel(ElsLevel v) { this.defaultLevel = v; return this; }
        public Builder defaultSource(ElsSource v) { this.defaultSource = v; return this; }
        public Builder httpClient(HttpClient v) { this.httpClient = v; return this; }
        public Builder authScheme(ElsAuthScheme v) { this.authScheme = v; return this; }
        public Builder debug(boolean v) { this.debug = v; return this; }
        public Builder debugWriter(Writer v) { this.debugWriter = v; return this; }
        public Builder autoFlushOnExit(boolean v) { this.autoFlushOnExit = v; return this; }

        public ElsOptions build() { return new ElsOptions(this); }
    }
}
