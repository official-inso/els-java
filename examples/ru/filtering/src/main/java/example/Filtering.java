package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;
import dev.insoweb.els.ErrorEntry;
import dev.insoweb.els.ElsOptions;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * Комбинирует MinLevel, SampleRate, синхронный BeforeSend (маскирование email)
 * и асинхронный BeforeSendAsync (отбрасывает заблокированных tenant'ов).
 * Critical всегда проходит благодаря {@code alwaysCaptureCritical = true}.
 */
public final class Filtering {

    private static final Pattern EMAIL = Pattern.compile("[\\w.\\-]+@[\\w.\\-]+");

    public static void main(String[] args) {
        ElsOptions options = ElsOptions.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "ваш-api-ключ"))
                .appSlug("filtering-demo")
                .minLevel(ElsLevel.WARNING)
                .sampleRate(0.25)
                .beforeSend(Filtering::maskEmails)
                .beforeSendAsync(entry -> CompletableFuture.completedFuture(
                        Filtering.dropBlockedTenant(entry)))
                .onError(t -> System.err.println("[ELS] " + t.getMessage()))
                .build();

        try (ElsClient client = ElsClient.create(options)) {
            client.captureMessage("шумный debug", ElsLevel.DEBUG, "/u");
            client.captureMessage("свяжитесь с john@example.com за деталями", ElsLevel.WARNING, "/notify");
            client.captureMessage("трафик от blocked-tenant", ElsLevel.ERROR, "/api",
                    Map.of("tenant", "blocked-tenant"));
            client.captureError(new RuntimeException("таймаут платёжного шлюза для user@example.com"),
                    "/payments", ElsLevel.CRITICAL);

            client.flushAsync().join();
            System.out.println("Stats: " + client.stats());
        }
    }

    private static ErrorEntry maskEmails(ErrorEntry entry) {
        return entry.toBuilder()
                .message(entry.message() == null ? null : EMAIL.matcher(entry.message()).replaceAll("<скрыто-email>"))
                .stack(entry.stack() == null ? null : EMAIL.matcher(entry.stack()).replaceAll("<скрыто-email>"))
                .build();
    }

    private static ErrorEntry dropBlockedTenant(ErrorEntry entry) {
        if (entry.meta() != null
                && "blocked-tenant".equals(String.valueOf(entry.meta().get("tenant")))) {
            return null;
        }
        return entry;
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
