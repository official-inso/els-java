package example;

import dev.insoweb.els.CaptureOptions;
import dev.insoweb.els.Els;
import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsHealthResult;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ElsOptions;
import dev.insoweb.els.ElsSendException;
import dev.insoweb.els.UserContext;

import java.time.Duration;
import java.util.Map;

/**
 * Basic example that exercises the most common SDK surface: capture, async
 * send, health probe, sampling, user context, and graceful close.
 */
public final class Basic {
    public static void main(String[] args) {
        ElsOptions options = ElsOptions.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "your-api-key"))
                .appSlug("basic-demo")
                .deploymentEnv("PRODUCTION")
                .serviceName("api-gateway")
                .minLevel(ElsLevel.WARNING)
                .onError(ex -> System.err.println("[ELS] internal: " + ex.getMessage()))
                .build();

        try (ElsClient client = ElsClient.create(options)) {
            // 1. Connectivity check.
            ElsHealthResult health = client.tryHealthAsync().join();
            System.out.println("Server reachable: " + health.healthy() + " (" + health.statusCode() + ")");

            // 2. Async fire-and-forget capture with named-arg overloads.
            try {
                throw new IllegalStateException("database connection timeout");
            } catch (Exception ex) {
                client.captureError(ex, "/api/users", ElsLevel.CRITICAL,
                        Map.of("database", "postgres-primary", "timeout", "30s"));
            }

            // 3. Capture a structured message.
            client.captureMessage("memory usage above 80%", ElsLevel.WARNING, "/health",
                    Map.of("memoryPct", 82.5));

            // 4. Synchronous send for critical errors (awaits server confirmation).
            try {
                client.sendAsync(new RuntimeException("payment processing failed"),
                        CaptureOptions.builder()
                                .url("/api/payments/charge")
                                .level(ElsLevel.CRITICAL)
                                .putMeta("orderId", "ord_12345")
                                .putMeta("amount", 9900)
                                .build())
                        .join();
            } catch (Throwable t) {
                if (Els.isRetryable(t)) System.out.println("Retryable: " + t.getMessage());
                else if (t.getCause() instanceof ElsSendException se) {
                    System.out.println("Permanent: HTTP " + se.statusCode());
                }
            }

            // 5. Per-request user context.
            client.setUser(UserContext.builder()
                    .id("u-42")
                    .email("user@example.com")
                    .putExtra("tenant", "acme")
                    .build());

            client.captureMessage("post-login event", ElsLevel.INFO, "/login");

            // 6. Drain pending entries before exit.
            client.flushAsync(Duration.ofSeconds(5)).join();
            System.out.println("Done. Stats: " + client.stats());
        }
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
