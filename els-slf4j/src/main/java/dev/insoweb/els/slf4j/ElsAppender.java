package dev.insoweb.els.slf4j;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.AppenderBase;
import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Logback (SLF4J) appender that forwards log events to ELS. Routes
 * {@code logger.error(ex, "...")} to {@link ElsClient#captureError}, plain
 * messages to {@link ElsClient#captureMessage}. MDC entries are added to the
 * meta map.
 *
 * <p><b>Programmatic setup</b> (plain Java, Spring Boot, anywhere you have
 * an {@link ElsClient} bean):</p>
 * <pre>{@code
 * LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
 * ElsAppender appender = new ElsAppender();
 * appender.setContext(ctx);
 * appender.setClient(elsClient);
 * appender.setMinLevel(ElsLevel.WARNING);
 * appender.start();
 * ctx.getLogger(Logger.ROOT_LOGGER_NAME).addAppender(appender);
 * }</pre>
 *
 * <p><b>Configuration via {@code logback.xml}</b> — when no {@code ElsClient}
 * is set programmatically, the appender bootstraps its own client from the
 * {@code endpoint}/{@code apiKey} setters and closes it on
 * {@link #stop()}:</p>
 * <pre>{@code
 * <appender name="ELS" class="dev.insoweb.els.slf4j.ElsAppender">
 *     <endpoint>https://api.insoweb.ru/els</endpoint>
 *     <apiKey>${ELS_API_KEY}</apiKey>
 *     <appSlug>my-service</appSlug>
 *     <minLevel>WARNING</minLevel>
 * </appender>
 * <root level="INFO">
 *     <appender-ref ref="ELS"/>
 * </root>
 * }</pre>
 */
public class ElsAppender extends AppenderBase<ILoggingEvent> {

    private ElsClient client;
    private boolean ownsClient;

    private String endpoint;
    private String apiKey;
    private String appSlug;
    private String deploymentEnv;
    private String serviceName;
    private String appVersion;

    private ElsLevel minLevel = ElsLevel.WARNING;
    private String defaultUrl = "logger";
    private boolean includeMdc = true;

    public void setClient(ElsClient client) {
        this.client = client;
    }

    public void setMinLevel(ElsLevel minLevel) {
        if (minLevel != null) this.minLevel = minLevel;
    }

    public void setMinLevel(String name) {
        ElsLevel parsed = ElsLevel.parse(name);
        if (parsed != null) this.minLevel = parsed;
    }

    public void setDefaultUrl(String defaultUrl) {
        this.defaultUrl = defaultUrl;
    }

    public void setIncludeMdc(boolean includeMdc) {
        this.includeMdc = includeMdc;
    }

    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public void setAppSlug(String appSlug) { this.appSlug = appSlug; }
    public void setDeploymentEnv(String deploymentEnv) { this.deploymentEnv = deploymentEnv; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }

    @Override
    public void start() {
        if (client == null) {
            if (endpoint == null || endpoint.isBlank() || apiKey == null || apiKey.isBlank()) {
                addError("ElsAppender: no ElsClient was set and endpoint/apiKey are not configured. "
                        + "Either call setClient(...) programmatically or set <endpoint>/<apiKey> in logback.xml.");
                return;
            }
            try {
                client = ElsClient.builder()
                        .endpoint(endpoint)
                        .apiKey(apiKey)
                        .appSlug(appSlug)
                        .deploymentEnv(deploymentEnv)
                        .serviceName(serviceName)
                        .appVersion(appVersion)
                        .build();
                ownsClient = true;
            } catch (RuntimeException ex) {
                addError("ElsAppender: failed to construct ElsClient: " + ex.getMessage(), ex);
                return;
            }
        }
        super.start();
    }

    @Override
    public void stop() {
        super.stop();
        if (ownsClient && client != null) {
            try {
                client.close();
            } catch (Throwable t) {
                addWarn("ElsAppender: ElsClient.close() threw: " + t.getMessage(), t);
            }
            client = null;
            ownsClient = false;
        }
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (client == null) return;
        ElsLevel level = LogLevelMapper.toEls(event.getLevel());
        if (level.ordinal() < minLevel.ordinal()) return;

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("log.category", event.getLoggerName());
        meta.put("log.thread", event.getThreadName());
        if (includeMdc) {
            Map<String, String> mdc = event.getMDCPropertyMap();
            if (mdc != null) {
                for (Map.Entry<String, String> e : mdc.entrySet()) {
                    meta.put("mdc." + e.getKey(), e.getValue());
                }
            }
        }

        CaptureOptions options = CaptureOptions.builder()
                .url(defaultUrl)
                .level(level)
                .meta(meta)
                .build();

        IThrowableProxy proxy = event.getThrowableProxy();
        if (proxy instanceof ch.qos.logback.classic.spi.ThrowableProxy real && real.getThrowable() != null) {
            client.captureError(real.getThrowable(), options);
        } else {
            client.captureMessage(event.getFormattedMessage(), level, options);
        }
    }
}
