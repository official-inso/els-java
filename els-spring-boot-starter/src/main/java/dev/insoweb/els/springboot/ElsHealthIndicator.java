package dev.insoweb.els.springboot;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsHealthResult;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Spring Boot Actuator health indicator backed by
 * {@link ElsClient#tryHealthAsync()}. Reports the latency, status code, and
 * (on failure) the error message.
 */
public class ElsHealthIndicator implements HealthIndicator {

    private final ElsClient client;
    private final Duration timeout;

    public ElsHealthIndicator(ElsClient client, Duration timeout) {
        this.client = client;
        this.timeout = timeout != null && !timeout.isZero() && !timeout.isNegative()
                ? timeout
                : Duration.ofSeconds(2);
    }

    @Override
    public Health health() {
        try {
            ElsHealthResult result = client.tryHealthAsync().get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (result.healthy()) {
                return Health.up()
                        .withDetail("statusCode", result.statusCode() == null ? 200 : result.statusCode())
                        .withDetail("latencyMs", result.latency() == null ? 0 : result.latency().toMillis())
                        .build();
            }
            return Health.down()
                    .withDetail("statusCode", result.statusCode() == null ? 0 : result.statusCode())
                    .withDetail("latencyMs", result.latency() == null ? 0 : result.latency().toMillis())
                    .withDetail("error", result.error() == null ? "unknown" : result.error())
                    .build();
        } catch (TimeoutException e) {
            return Health.down()
                    .withDetail("timedOut", true)
                    .withDetail("timeoutMs", timeout.toMillis())
                    .build();
        } catch (Exception e) {
            return Health.down().withDetail("error", e.getMessage()).build();
        }
    }
}
