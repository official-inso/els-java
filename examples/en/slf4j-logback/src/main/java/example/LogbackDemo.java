package example;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.slf4j.ElsAppender;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/**
 * Wires the {@link ElsAppender} into the root Logback logger so existing
 * SLF4J calls automatically capture into ELS.
 *
 * <pre>{@code
 * export ELS_API_KEY=your-api-key
 * ./gradlew :example-en-slf4j-logback:run
 * }</pre>
 */
public final class LogbackDemo {

    public static void main(String[] args) throws Exception {
        try (ElsClient els = ElsClient.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "your-api-key"))
                .appSlug("logback-demo")
                .build()) {

            // Programmatic appender wire-up — keeps the example self-contained.
            LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
            Logger root = ctx.getLogger(Logger.ROOT_LOGGER_NAME);
            ElsAppender appender = new ElsAppender();
            appender.setContext(ctx);
            appender.setClient(els);
            appender.setMinLevel(ElsLevel.WARNING);
            appender.start();
            root.addAppender(appender);
            root.setLevel(Level.INFO);

            org.slf4j.Logger logger = LoggerFactory.getLogger("demo");
            logger.info("ignored — below MIN_LEVEL");
            logger.warn("user count above threshold: {}", 1024);
            MDC.put("requestId", "rid-1");
            try {
                logger.error("payment failed for {}", "ord_42", new RuntimeException("timeout"));
            } finally {
                MDC.remove("requestId");
            }

            els.flushAsync().join();
        }
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
