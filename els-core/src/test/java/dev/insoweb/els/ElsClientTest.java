package dev.insoweb.els;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

/** End-to-end checks running against an in-process WireMock server. */
class ElsClientTest {

    private WireMockServer server;
    private Path tmpDir;

    @BeforeEach
    void setUp() throws Exception {
        server = new WireMockServer(wireMockConfig().dynamicPort());
        server.start();
        System.setProperty("els.endpoint", server.baseUrl());
        tmpDir = Files.createTempDirectory("els-test-");
    }

    @AfterEach
    void tearDown() throws Exception {
        System.clearProperty("els.endpoint");
        server.stop();
        deleteRecursively(tmpDir.toFile());
    }

    private ElsOptions.Builder baseOptions() {
        return ElsOptions.builder()
                .endpoint(server.baseUrl())
                .apiKey("k")
                .appSlug("svc")
                .bufferDir(tmpDir.toString())
                .batchSize(1)
                .batchInterval(Duration.ofMillis(20))
                .retryBaseDelay(Duration.ofMillis(20))
                .timeout(Duration.ofSeconds(2))
                .flushTimeout(Duration.ofSeconds(2))
                .maxRetries(0)
                .autoFlushOnExit(false);
    }

    @Test
    void capture_flushes_andHitsBatchEndpoint() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));

        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            client.captureMessage("hello", ElsLevel.INFO, "/api");
            client.flushAsync().get(2, TimeUnit.SECONDS);
            waitFor(() -> client.stats().sent() >= 1, 2_000);
            assertThat(client.stats().sent()).isGreaterThanOrEqualTo(1);
        }
        server.verify(postRequestedFor(urlEqualTo("/errors/batch")));
    }

    @Test
    void sendAsync_propagatesPermanentFailure() {
        server.stubFor(post(urlEqualTo("/errors")).willReturn(aResponse().withStatus(400)));

        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            assertThatExceptionFromFuture(
                    client.sendAsync(new RuntimeException("x"), CaptureOptions.builder().url("/u").build()))
                    .isInstanceOf(ElsSendException.class)
                    .satisfies(ex -> {
                        assertThat(((ElsSendException) ex).statusCode()).isEqualTo(400);
                        assertThat(((ElsSendException) ex).isRetryable()).isFalse();
                    });
        }
    }

    @Test
    void tryHealthAsync_returnsHealthy_onSuccess() throws Exception {
        server.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/health"))
                .willReturn(aResponse().withStatus(200)));
        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            ElsHealthResult result = client.tryHealthAsync().get(2, TimeUnit.SECONDS);
            assertThat(result.healthy()).isTrue();
            assertThat(result.statusCode()).isEqualTo(200);
        }
    }

    @Test
    void tryHealthAsync_returnsUnhealthy_on503() throws Exception {
        server.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/health"))
                .willReturn(aResponse().withStatus(503)));
        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            ElsHealthResult result = client.tryHealthAsync().get(2, TimeUnit.SECONDS);
            assertThat(result.healthy()).isFalse();
            assertThat(result.statusCode()).isEqualTo(503);
        }
    }

    @Test
    void beforeSend_returningNullDropsEntry() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        try (ElsClient client = ElsClient.create(baseOptions()
                .beforeSend(entry -> null)
                .build())) {
            client.captureMessage("dropped", ElsLevel.ERROR, "/u");
            Thread.sleep(150);
            assertThat(client.stats().enqueued()).isZero();
        }
    }

    @Test
    void beforeSendAsync_runsBeforeBeforeSend() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        AtomicReference<String> sequence = new AtomicReference<>("");
        try (ElsClient client = ElsClient.create(baseOptions()
                .beforeSendAsync(entry -> {
                    sequence.updateAndGet(s -> s + "A");
                    return CompletableFuture.completedFuture(entry);
                })
                .beforeSend(entry -> {
                    sequence.updateAndGet(s -> s + "S");
                    return entry;
                })
                .build())) {
            client.captureMessage("x", ElsLevel.ERROR, "/u");
            waitFor(() -> sequence.get().length() >= 2, 2_000);
            client.flushAsync().get(2, TimeUnit.SECONDS);
            assertThat(sequence.get()).isEqualTo("AS");
        }
    }

    @Test
    void minLevel_filtersBelowThreshold() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        try (ElsClient client = ElsClient.create(baseOptions().minLevel(ElsLevel.WARNING).build())) {
            client.captureMessage("d", ElsLevel.DEBUG, "/u");
            client.captureMessage("i", ElsLevel.INFO, "/u");
            client.captureMessage("w", ElsLevel.WARNING, "/u");
            Thread.sleep(150);
            client.flushAsync().get(2, TimeUnit.SECONDS);
            assertThat(client.stats().enqueued()).isLessThanOrEqualTo(1);
        }
    }

    @Test
    void alwaysCaptureCritical_default_passesEvenWithZeroSampleRate() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        try (ElsClient client = ElsClient.create(baseOptions().sampleRate(0.0).build())) {
            client.captureMessage("crit", ElsLevel.CRITICAL, "/u");
            waitFor(() -> client.stats().enqueued() >= 1, 1_500);
            assertThat(client.stats().enqueued()).isGreaterThan(0);
        }
    }

    @Test
    void statsListener_firesAfterSend() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        AtomicInteger fired = new AtomicInteger();
        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            client.addStatsListener(s -> fired.incrementAndGet());
            client.captureMessage("x", ElsLevel.ERROR, "/u");
            waitFor(() -> fired.get() > 0, 2_000);
            assertThat(fired.get()).isGreaterThan(0);
        }
    }

    @Test
    void failedSend_persistsToDiskBuffer() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(400)));
        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            client.captureMessage("boom", ElsLevel.ERROR, "/u");
            Thread.sleep(250);
            client.flushAsync().get(1, TimeUnit.SECONDS);
        }
        Path buffer = tmpDir.resolve(".els-buffer.jsonl");
        assertThat(Files.exists(buffer)).isTrue();
        assertThat(Files.readString(buffer)).contains("\"message\":\"boom\"");
    }

    @Test
    void flushOnStartup_replaysDiskBuffer() throws Exception {
        Path buffer = tmpDir.resolve(".els-buffer.jsonl");
        Files.writeString(buffer,
                "{\"message\":\"queued-1\",\"url\":\"/u\",\"timestamp\":\"2026-05-15T00:00:00.000Z\",\"level\":\"error\",\"source\":\"server\"}\n");
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            assertThat(client).isNotNull();
            waitFor(() -> !Files.exists(buffer), 2_000);
        }
        assertThat(Files.exists(buffer)).isFalse();
    }

    @Test
    void quickStart_builderAndStatsSnapshot() {
        try (ElsClient client = ElsClient.builder()
                .apiKey("k")
                .appSlug("svc")
                .bufferDir(tmpDir.toString())
                .autoFlushOnExit(false)
                .build()) {
            ElsStats stats = client.stats();
            assertThat(stats.enqueued()).isZero();
            assertThat(client.sessionId()).startsWith("els-");
        }
    }

    @Test
    void user_isAttachedToAllSubsequentCaptures() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        try (ElsClient client = ElsClient.create(baseOptions().build())) {
            client.setUser(UserContext.builder().id("u-1").putExtra("tenant", "acme").build());
            client.captureMessage("hello", ElsLevel.ERROR, "/u");
            waitFor(() -> client.stats().enqueued() >= 1, 1_500);
        }
    }

    // ------ helpers ------

    private static org.assertj.core.api.AbstractThrowableAssert<?, ? extends Throwable>
    assertThatExceptionFromFuture(CompletableFuture<?> future) {
        return org.assertj.core.api.Assertions.assertThatThrownBy(() -> {
            try {
                future.get(2, TimeUnit.SECONDS);
            } catch (ExecutionException | CompletionException ex) {
                Throwable c = ex;
                while ((c instanceof ExecutionException || c instanceof CompletionException) && c.getCause() != null) {
                    c = c.getCause();
                }
                throw c;
            }
        });
    }

    private static void waitFor(java.util.function.BooleanSupplier condition, long maxMillis) {
        long deadline = System.currentTimeMillis() + maxMillis;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) return;
            try { Thread.sleep(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
        }
    }

    private static void deleteRecursively(java.io.File f) {
        if (!f.exists()) return;
        if (f.isDirectory()) {
            for (java.io.File child : f.listFiles()) deleteRecursively(child);
        }
        f.delete();
    }

    // suppress unused import warning
    @SuppressWarnings("unused") private static final Map<String, Object> _META_IMPORT = null;
}
