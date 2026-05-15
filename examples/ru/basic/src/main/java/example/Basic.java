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
 * Базовый пример: захват, синхронная отправка, health probe, фильтрация,
 * user context и корректное завершение.
 */
public final class Basic {
    public static void main(String[] args) {
        ElsOptions options = ElsOptions.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "ваш-api-ключ"))
                .appSlug("basic-demo")
                .deploymentEnv("PRODUCTION")
                .serviceName("api-gateway")
                .minLevel(ElsLevel.WARNING)
                .onError(ex -> System.err.println("[ELS] внутренняя ошибка: " + ex.getMessage()))
                .build();

        try (ElsClient client = ElsClient.create(options)) {
            // 1. Проверка доступности сервера.
            ElsHealthResult health = client.tryHealthAsync().join();
            System.out.println("Сервер доступен: " + health.healthy() + " (" + health.statusCode() + ")");

            // 2. Асинхронный захват ошибки с named-arg перегрузкой.
            try {
                throw new IllegalStateException("таймаут подключения к БД");
            } catch (Exception ex) {
                client.captureError(ex, "/api/users", ElsLevel.CRITICAL,
                        Map.of("database", "postgres-primary", "timeout", "30s"));
            }

            // 3. Захват структурированного сообщения.
            client.captureMessage("использование памяти выше 80%", ElsLevel.WARNING, "/health",
                    Map.of("memoryPct", 82.5));

            // 4. Синхронная отправка критической ошибки (ожидает подтверждение).
            try {
                client.sendAsync(new RuntimeException("сбой обработки платежа"),
                        CaptureOptions.builder()
                                .url("/api/payments/charge")
                                .level(ElsLevel.CRITICAL)
                                .putMeta("orderId", "ord_12345")
                                .putMeta("amount", 9900)
                                .build())
                        .join();
            } catch (Throwable t) {
                if (Els.isRetryable(t)) System.out.println("Временная ошибка: " + t.getMessage());
                else if (t.getCause() instanceof ElsSendException se) {
                    System.out.println("Постоянная ошибка: HTTP " + se.statusCode());
                }
            }

            // 5. Per-request user context.
            client.setUser(UserContext.builder()
                    .id("u-42")
                    .email("user@example.com")
                    .putExtra("tenant", "acme")
                    .build());

            client.captureMessage("событие после логина", ElsLevel.INFO, "/login");

            // 6. Дослать pending записи перед выходом.
            client.flushAsync(Duration.ofSeconds(5)).join();
            System.out.println("Готово. Stats: " + client.stats());
        }
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
