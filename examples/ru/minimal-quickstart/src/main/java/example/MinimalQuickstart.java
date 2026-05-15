package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;

/** Минимальный quick-start: кратчайшая интеграция ELS в консольное приложение. */
public final class MinimalQuickstart {
    public static void main(String[] args) throws Exception {
        try (ElsClient client = ElsClient.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "ваш-api-ключ"))
                .appSlug("quickstart")
                .build()) {
            client.captureMessage("привет из Java", ElsLevel.INFO, "/");
            client.flushAsync().join();
        }
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
