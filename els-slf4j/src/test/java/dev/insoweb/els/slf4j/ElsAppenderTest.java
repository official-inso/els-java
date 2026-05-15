package dev.insoweb.els.slf4j;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsHealthResult;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsStats;
import dev.insoweb.els.ErrorEntry;
import dev.insoweb.els.StatsListener;
import dev.insoweb.els.UserContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class ElsAppenderTest {

    private RecordingClient client;
    private Logger logger;
    private ElsAppender appender;

    @BeforeEach
    void setUp() {
        client = new RecordingClient();
        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        Logger root = ctx.getLogger(Logger.ROOT_LOGGER_NAME);
        root.detachAndStopAllAppenders();
        appender = new ElsAppender();
        appender.setContext(ctx);
        appender.setClient(client);
        appender.setMinLevel(ElsLevel.DEBUG);
        appender.start();
        root.addAppender(appender);
        root.setLevel(Level.DEBUG);
        logger = ctx.getLogger("test");
    }

    @Test
    void mapsLogLevels() {
        assertThat(LogLevelMapper.toEls(Level.ERROR)).isEqualTo(ElsLevel.ERROR);
        assertThat(LogLevelMapper.toEls(Level.WARN)).isEqualTo(ElsLevel.WARNING);
        assertThat(LogLevelMapper.toEls(Level.INFO)).isEqualTo(ElsLevel.INFO);
        assertThat(LogLevelMapper.toEls(Level.DEBUG)).isEqualTo(ElsLevel.DEBUG);
        assertThat(LogLevelMapper.toEls(Level.TRACE)).isEqualTo(ElsLevel.DEBUG);
    }

    @Test
    void routesLogErrorWithThrowable_toCaptureError() {
        Exception ex = new RuntimeException("boom");
        logger.error("user {} failed", "u-1", ex);
        assertThat(client.errors).hasSize(1);
        assertThat(client.errors.get(0).exception).isSameAs(ex);
        assertThat(client.errors.get(0).options.level()).isEqualTo(ElsLevel.ERROR);
    }

    @Test
    void routesPlainLogToCaptureMessage() {
        logger.warn("memory usage above 80%");
        assertThat(client.messages).hasSize(1);
        assertThat(client.messages.get(0).message).isEqualTo("memory usage above 80%");
        assertThat(client.messages.get(0).level).isEqualTo(ElsLevel.WARNING);
    }

    @Test
    void includesLoggerCategoryInMeta() {
        logger.info("hello");
        assertThat(client.messages).hasSize(1);
        Map<String, Object> meta = client.messages.get(0).options.meta();
        assertThat(meta).containsKey("log.category");
        assertThat(meta).containsKey("log.thread");
    }

    @Test
    void includesMdcEntriesInMeta() {
        MDC.put("requestId", "rid-42");
        try {
            logger.warn("with mdc");
        } finally {
            MDC.clear();
        }
        Map<String, Object> meta = client.messages.get(client.messages.size() - 1).options.meta();
        assertThat(meta).containsEntry("mdc.requestId", "rid-42");
    }

    @Test
    void minLevelFiltersBelowThreshold() {
        appender.setMinLevel(ElsLevel.WARNING);
        logger.debug("d");
        logger.info("i");
        logger.warn("w");
        assertThat(client.messages).hasSize(1);
        assertThat(client.messages.get(0).level).isEqualTo(ElsLevel.WARNING);
    }

    @Test
    void start_failsWithStatus_whenNeitherClientNorEndpointSet() {
        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        ElsAppender empty = new ElsAppender();
        empty.setContext(ctx);
        empty.start();

        assertThat(empty.isStarted()).isFalse();
        assertThat(ctx.getStatusManager().getCopyOfStatusList())
                .anyMatch(s -> s.getLevel() == ch.qos.logback.core.status.Status.ERROR
                        && s.getMessage().contains("ElsAppender"));
    }

    private static final class RecordingClient implements ElsClient {
        record ErrorRecord(Throwable exception, CaptureOptions options) {}
        record MessageRecord(String message, ElsLevel level, CaptureOptions options) {}

        final List<ErrorRecord> errors = new ArrayList<>();
        final List<MessageRecord> messages = new ArrayList<>();

        @Override public String sessionId() { return "test"; }
        @Override public UserContext user() { return null; }
        @Override public void setUser(UserContext user) {}
        @Override public ElsStats stats() { return ElsStats.EMPTY; }
        @Override public int queueSize() { return 0; }
        @Override public void setSessionId(String sessionId) {}

        @Override public void captureError(Throwable e) { errors.add(new ErrorRecord(e, CaptureOptions.EMPTY)); }
        @Override public void captureError(Throwable e, String url) {}
        @Override public void captureError(Throwable e, String url, ElsLevel level) {}
        @Override public void captureError(Throwable e, String url, ElsLevel level, Map<String, Object> meta) {}
        @Override public void captureError(Throwable e, CaptureOptions options) { errors.add(new ErrorRecord(e, options)); }
        @Override public void captureMessage(String m, ElsLevel level) {}
        @Override public void captureMessage(String m, ElsLevel level, String url) {}
        @Override public void captureMessage(String m, ElsLevel level, String url, Map<String, Object> meta) {}
        @Override public void captureMessage(String m, ElsLevel level, CaptureOptions options) {
            messages.add(new MessageRecord(m, level, options));
        }
        @Override public void captureEntry(ErrorEntry e) {}
        @Override public void captureEntry(ErrorEntry e, CaptureOptions options) {}
        @Override public CompletableFuture<Void> sendAsync(Throwable e) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> sendAsync(Throwable e, CaptureOptions options) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> sendEntryAsync(ErrorEntry e) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> sendEntryAsync(ErrorEntry e, CaptureOptions options) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> healthAsync() { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<ElsHealthResult> tryHealthAsync() { return CompletableFuture.completedFuture(ElsHealthResult.ok(200, Duration.ZERO)); }
        @Override public CompletableFuture<Void> flushAsync() { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> flushAsync(Duration timeout) { return CompletableFuture.completedFuture(null); }
        @Override public CompletableFuture<Void> closeAsync() { return CompletableFuture.completedFuture(null); }
        @Override public void close() {}
        @Override public void addStatsListener(StatsListener listener) {}
        @Override public void removeStatsListener(StatsListener listener) {}
    }
}
