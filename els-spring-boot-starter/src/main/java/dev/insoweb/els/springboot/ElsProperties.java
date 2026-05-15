package dev.insoweb.els.springboot;

import dev.insoweb.els.ElsAuthScheme;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.internal.SizeParser;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Spring Boot configuration properties bound under the {@code els.*} prefix.
 *
 * <p>Example {@code application.yml}:</p>
 * <pre>{@code
 * els:
 *   endpoint: https://api.insoweb.ru/els
 *   api-key: ${ELS_API_KEY:}
 *   app-slug: my-service
 *   min-level: warning
 *   max-buffer-file-size: 50MB
 * }</pre>
 */
@ConfigurationProperties(prefix = "els")
public class ElsProperties {

    private String endpoint;
    private String apiKey;
    private String appSlug;
    private String deploymentEnv;
    private String serviceName;
    private String appVersion;
    private Integer batchSize;
    private Duration batchInterval;
    private Integer bufferSize;
    private Integer maxRetries;
    private Duration retryBaseDelay;
    private Duration timeout;
    private Duration flushTimeout;
    private String bufferDir;
    /** Accepts byte-size strings like "100MB". */
    private String maxBufferFileSize;
    private String bufferFileName;
    private ElsLevel minLevel;
    private Double sampleRate;
    private Boolean alwaysCaptureCritical;
    private ElsAuthScheme authScheme;
    private Boolean debug;
    private Boolean autoFlushOnExit;

    /** Settings specific to the exception-handling middleware. */
    private final Middleware middleware = new Middleware();

    /** Settings specific to the ELS Actuator health indicator. */
    private final Health health = new Health();

    public Middleware getMiddleware() {
        return middleware;
    }

    public Health getHealth() {
        return health;
    }

    public static class Middleware {
        private boolean enabled = true;
        private ElsExceptionMode mode = ElsExceptionMode.CAPTURE_AND_RETHROW;
        private ElsLevel level = ElsLevel.CRITICAL;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public ElsExceptionMode getMode() { return mode; }
        public void setMode(ElsExceptionMode mode) { this.mode = mode; }
        public ElsLevel getLevel() { return level; }
        public void setLevel(ElsLevel level) { this.level = level; }
    }

    public static class Health {
        private boolean enabled = true;
        private Duration timeout = Duration.ofSeconds(2);

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public Duration getTimeout() { return timeout; }
        public void setTimeout(Duration timeout) { this.timeout = timeout; }
    }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getAppSlug() { return appSlug; }
    public void setAppSlug(String appSlug) { this.appSlug = appSlug; }
    public String getDeploymentEnv() { return deploymentEnv; }
    public void setDeploymentEnv(String deploymentEnv) { this.deploymentEnv = deploymentEnv; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }
    public Integer getBatchSize() { return batchSize; }
    public void setBatchSize(Integer batchSize) { this.batchSize = batchSize; }
    public Duration getBatchInterval() { return batchInterval; }
    public void setBatchInterval(Duration batchInterval) { this.batchInterval = batchInterval; }
    public Integer getBufferSize() { return bufferSize; }
    public void setBufferSize(Integer bufferSize) { this.bufferSize = bufferSize; }
    public Integer getMaxRetries() { return maxRetries; }
    public void setMaxRetries(Integer maxRetries) { this.maxRetries = maxRetries; }
    public Duration getRetryBaseDelay() { return retryBaseDelay; }
    public void setRetryBaseDelay(Duration retryBaseDelay) { this.retryBaseDelay = retryBaseDelay; }
    public Duration getTimeout() { return timeout; }
    public void setTimeout(Duration timeout) { this.timeout = timeout; }
    public Duration getFlushTimeout() { return flushTimeout; }
    public void setFlushTimeout(Duration flushTimeout) { this.flushTimeout = flushTimeout; }
    public String getBufferDir() { return bufferDir; }
    public void setBufferDir(String bufferDir) { this.bufferDir = bufferDir; }
    public String getMaxBufferFileSize() { return maxBufferFileSize; }
    public void setMaxBufferFileSize(String maxBufferFileSize) { this.maxBufferFileSize = maxBufferFileSize; }
    public String getBufferFileName() { return bufferFileName; }
    public void setBufferFileName(String bufferFileName) { this.bufferFileName = bufferFileName; }
    public ElsLevel getMinLevel() { return minLevel; }
    public void setMinLevel(ElsLevel minLevel) { this.minLevel = minLevel; }
    public Double getSampleRate() { return sampleRate; }
    public void setSampleRate(Double sampleRate) { this.sampleRate = sampleRate; }
    public Boolean getAlwaysCaptureCritical() { return alwaysCaptureCritical; }
    public void setAlwaysCaptureCritical(Boolean alwaysCaptureCritical) { this.alwaysCaptureCritical = alwaysCaptureCritical; }
    public ElsAuthScheme getAuthScheme() { return authScheme; }
    public void setAuthScheme(ElsAuthScheme authScheme) { this.authScheme = authScheme; }
    public Boolean getDebug() { return debug; }
    public void setDebug(Boolean debug) { this.debug = debug; }
    public Boolean getAutoFlushOnExit() { return autoFlushOnExit; }
    public void setAutoFlushOnExit(Boolean autoFlushOnExit) { this.autoFlushOnExit = autoFlushOnExit; }

    /** Builds an {@link ElsOptions} from the bound properties. */
    public ElsOptions toElsOptions() {
        ElsOptions.Builder b = ElsOptions.builder();
        if (endpoint != null) b.endpoint(endpoint);
        if (apiKey != null) b.apiKey(apiKey);
        if (appSlug != null) b.appSlug(appSlug);
        if (deploymentEnv != null) b.deploymentEnv(deploymentEnv);
        if (serviceName != null) b.serviceName(serviceName);
        if (appVersion != null) b.appVersion(appVersion);
        if (batchSize != null) b.batchSize(batchSize);
        if (batchInterval != null) b.batchInterval(batchInterval);
        if (bufferSize != null) b.bufferSize(bufferSize);
        if (maxRetries != null) b.maxRetries(maxRetries);
        if (retryBaseDelay != null) b.retryBaseDelay(retryBaseDelay);
        if (timeout != null) b.timeout(timeout);
        if (flushTimeout != null) b.flushTimeout(flushTimeout);
        if (bufferDir != null) b.bufferDir(bufferDir);
        if (maxBufferFileSize != null) {
            Long parsed = SizeParser.parse(maxBufferFileSize);
            if (parsed == null) {
                throw new IllegalArgumentException(
                        "els.max-buffer-file-size must be a byte size like \"100MB\" or a positive integer (got '"
                                + maxBufferFileSize + "')");
            }
            b.maxBufferFileSize(parsed);
        }
        if (bufferFileName != null) b.bufferFileName(bufferFileName);
        if (minLevel != null) b.minLevel(minLevel);
        if (sampleRate != null) b.sampleRate(sampleRate);
        if (alwaysCaptureCritical != null) b.alwaysCaptureCritical(alwaysCaptureCritical);
        if (authScheme != null) b.authScheme(authScheme);
        if (debug != null) b.debug(debug);
        if (autoFlushOnExit != null) b.autoFlushOnExit(autoFlushOnExit);
        return b.build();
    }
}
