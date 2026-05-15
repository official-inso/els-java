package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;

/** Minimal quick-start: 5-line console integration with ELS. */
public final class MinimalQuickstart {
    public static void main(String[] args) throws Exception {
        try (ElsClient client = ElsClient.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "your-api-key"))
                .appSlug("quickstart")
                .build()) {
            client.captureMessage("hello from Java", ElsLevel.INFO, "/");
            client.flushAsync().join();
        }
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
