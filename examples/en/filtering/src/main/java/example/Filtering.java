package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ErrorEntry;
import dev.insoweb.els.ElsOptions;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * Combines MinLevel, SampleRate, sync BeforeSend (email masking), and async
 * BeforeSendAsync (drop blocked tenants). Demonstrates that critical-level
 * entries always pass thanks to {@code alwaysCaptureCritical = true}.
 */
public final class Filtering {

    private static final Pattern EMAIL = Pattern.compile("[\\w.\\-]+@[\\w.\\-]+");

    public static void main(String[] args) {
        ElsOptions options = ElsOptions.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "your-api-key"))
                .appSlug("filtering-demo")
                .minLevel(ElsLevel.WARNING)            // drop debug/info at source
                .sampleRate(0.25)                       // keep 25% of non-critical
                .beforeSend(Filtering::maskEmails)
                .beforeSendAsync(entry -> CompletableFuture.completedFuture(
                        Filtering.dropBlockedTenant(entry)))
                .onError(t -> System.err.println("[ELS] " + t.getMessage()))
                .build();

        try (ElsClient client = ElsClient.create(options)) {
            // Dropped by MinLevel.
            client.captureMessage("noisy debug", ElsLevel.DEBUG, "/u");

            // Email gets masked.
            client.captureMessage("contact john@example.com for details", ElsLevel.WARNING, "/notify");

            // Dropped by async hook.
            client.captureMessage("blocked-tenant traffic", ElsLevel.ERROR, "/api",
                    Map.of("tenant", "blocked-tenant"));

            // Critical always passes regardless of SampleRate.
            client.captureError(new RuntimeException("payment gateway timeout for user@example.com"),
                    "/payments", ElsLevel.CRITICAL);

            client.flushAsync().join();
            System.out.println("Stats: " + client.stats());
        }
    }

    private static ErrorEntry maskEmails(ErrorEntry entry) {
        return entry.toBuilder()
                .message(entry.message() == null ? null : EMAIL.matcher(entry.message()).replaceAll("<redacted-email>"))
                .stack(entry.stack() == null ? null : EMAIL.matcher(entry.stack()).replaceAll("<redacted-email>"))
                .build();
    }

    private static ErrorEntry dropBlockedTenant(ErrorEntry entry) {
        if (entry.meta() != null
                && "blocked-tenant".equals(String.valueOf(entry.meta().get("tenant")))) {
            return null; // dropped
        }
        return entry;
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
