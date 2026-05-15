package dev.insoweb.els.internal;

import com.github.tomakehurst.wiremock.WireMockServer;
import dev.insoweb.els.ElsAuthScheme;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ElsSendException;
import dev.insoweb.els.ErrorEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpTransportTest {

    private WireMockServer server;
    private DebugLog debug;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(wireMockConfig().dynamicPort());
        server.start();
        debug = new DebugLog(ElsOptions.builder().endpoint("https://x").apiKey("k").build());
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    private HttpTransport buildTransport(int maxRetries, ElsAuthScheme scheme) {
        ElsOptions opts = ElsOptions.builder()
                .endpoint(server.baseUrl())
                .apiKey("k_secret")
                .maxRetries(maxRetries)
                .retryBaseDelay(Duration.ofMillis(20))
                .timeout(Duration.ofSeconds(5))
                .authScheme(scheme)
                .build()
                .normalize();
        return new HttpTransport(opts, debug);
    }

    @Test
    void sendBatch_success_postsBatchEndpoint() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch"))
                .willReturn(aResponse().withStatus(200).withBody("{\"created\":1}")));
        HttpTransport t = buildTransport(0, ElsAuthScheme.BEARER);

        t.sendBatchAsync(List.of(ErrorEntry.builder().message("m").url("u").build())).get();

        server.verify(postRequestedFor(urlEqualTo("/errors/batch"))
                .withHeader("Authorization", equalTo("Bearer k_secret"))
                .withRequestBody(equalToJson("{\"errors\":[{\"message\":\"m\",\"url\":\"u\"}]}", true, true)));
    }

    @Test
    void apiKeyHeaderAuth() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(200)));
        HttpTransport t = buildTransport(0, ElsAuthScheme.API_KEY_HEADER);

        t.sendBatchAsync(List.of(ErrorEntry.builder().message("m").url("u").build())).get();

        server.verify(postRequestedFor(urlEqualTo("/errors/batch")).withHeader("X-API-Key", equalTo("k_secret")));
    }

    @Test
    void retries_on429_thenSucceeds() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch"))
                .inScenario("429-retry").whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(429).withHeader("Retry-After", "0"))
                .willSetStateTo("retried"));
        server.stubFor(post(urlEqualTo("/errors/batch"))
                .inScenario("429-retry").whenScenarioStateIs("retried")
                .willReturn(aResponse().withStatus(200)));
        HttpTransport t = buildTransport(2, ElsAuthScheme.BEARER);

        t.sendBatchAsync(List.of(ErrorEntry.builder().message("m").url("u").build())).get();

        server.verify(2, postRequestedFor(urlEqualTo("/errors/batch")));
    }

    @Test
    void retries_on5xx_thenSucceeds() throws Exception {
        server.stubFor(post(urlEqualTo("/errors/batch"))
                .inScenario("5xx").whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("retried"));
        server.stubFor(post(urlEqualTo("/errors/batch"))
                .inScenario("5xx").whenScenarioStateIs("retried")
                .willReturn(aResponse().withStatus(200)));
        HttpTransport t = buildTransport(2, ElsAuthScheme.BEARER);

        t.sendBatchAsync(List.of(ErrorEntry.builder().message("m").url("u").build())).get();

        server.verify(2, postRequestedFor(urlEqualTo("/errors/batch")));
    }

    @Test
    void permanent_on4xx_throwsAndNoRetry() {
        server.stubFor(post(urlEqualTo("/errors/batch"))
                .willReturn(aResponse().withStatus(400).withBody("{\"error\":\"VALIDATION_ERROR\"}")));
        HttpTransport t = buildTransport(3, ElsAuthScheme.BEARER);

        assertThatThrownBy(() -> t.sendBatchAsync(List.of(ErrorEntry.builder().message("m").url("u").build())).get())
                .satisfies(ex -> {
                    Throwable cause = unwrap(ex);
                    assertThat(cause).isInstanceOf(ElsSendException.class);
                    assertThat(((ElsSendException) cause).statusCode()).isEqualTo(400);
                    assertThat(((ElsSendException) cause).isRetryable()).isFalse();
                });
        server.verify(1, postRequestedFor(urlEqualTo("/errors/batch")));
    }

    @Test
    void retryableAfterMaxRetries_throwsRetryable() {
        server.stubFor(post(urlEqualTo("/errors/batch")).willReturn(aResponse().withStatus(500)));
        HttpTransport t = buildTransport(2, ElsAuthScheme.BEARER);

        assertThatThrownBy(() -> t.sendBatchAsync(List.of(ErrorEntry.builder().message("m").url("u").build())).get())
                .satisfies(ex -> {
                    Throwable cause = unwrap(ex);
                    assertThat(cause).isInstanceOf(ElsSendException.class);
                    assertThat(((ElsSendException) cause).isRetryable()).isTrue();
                    assertThat(((ElsSendException) cause).statusCode()).isEqualTo(500);
                });
        server.verify(3, postRequestedFor(urlEqualTo("/errors/batch")));
    }

    @Test
    void healthAsync_success() throws Exception {
        server.stubFor(get(urlEqualTo("/health")).willReturn(aResponse().withStatus(200).withBody("{\"status\":\"ok\"}")));
        HttpTransport t = buildTransport(0, ElsAuthScheme.BEARER);
        t.healthAsync().get();
    }

    @Test
    void healthAsync_503_throws() {
        server.stubFor(get(urlEqualTo("/health")).willReturn(aResponse().withStatus(503)));
        HttpTransport t = buildTransport(0, ElsAuthScheme.BEARER);
        assertThatThrownBy(() -> t.healthAsync().get())
                .satisfies(ex -> {
                    Throwable cause = unwrap(ex);
                    assertThat(cause).isInstanceOf(ElsSendException.class);
                    assertThat(((ElsSendException) cause).statusCode()).isEqualTo(503);
                });
    }

    private static Throwable unwrap(Throwable t) {
        while ((t instanceof ExecutionException || t instanceof CompletionException) && t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }
}
