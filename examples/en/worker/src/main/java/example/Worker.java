package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;

import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Long-running worker that ticks every 5 seconds. Captures every failure to
 * ELS with the tick number attached to {@code meta}. Press Ctrl+C — the JVM
 * shutdown hook calls {@link ElsClient#close()}, draining pending entries.
 */
public final class Worker {

    public static void main(String[] args) throws InterruptedException {
        ElsClient client = ElsClient.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "your-api-key"))
                .appSlug("worker-demo")
                .build();

        Runtime.getRuntime().addShutdownHook(new Thread(client::close));

        AtomicInteger tick = new AtomicInteger();
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "worker-tick");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            int n = tick.incrementAndGet();
            try {
                if (n % 3 == 0) throw new RuntimeException("synthetic failure on tick " + n);
                System.out.println("tick #" + n + " — ok");
            } catch (Exception ex) {
                client.captureError(ex, "/worker/tick", ElsLevel.ERROR, Map.of("tick", n));
                System.err.println("tick #" + n + " — error: " + ex.getMessage());
            }
        }, 0, 5, TimeUnit.SECONDS);

        Thread.currentThread().join();
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
