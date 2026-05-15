package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;

import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Долгоживущий worker, тикающий каждые 5 секунд. Каждый сбой — в ELS с
 * номером тика в {@code meta}. Ctrl+C → JVM shutdown hook вызывает
 * {@link ElsClient#close()} и дренирует очередь.
 */
public final class Worker {

    public static void main(String[] args) throws InterruptedException {
        ElsClient client = ElsClient.builder()
                .endpoint(envOr("ELS_ENDPOINT", "https://api.insoweb.ru/els"))
                .apiKey(envOr("ELS_API_KEY", "ваш-api-ключ"))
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
                if (n % 3 == 0) throw new RuntimeException("синтетический сбой на тике " + n);
                System.out.println("tick #" + n + " — ok");
            } catch (Exception ex) {
                client.captureError(ex, "/worker/tick", ElsLevel.ERROR, Map.of("tick", n));
                System.err.println("tick #" + n + " — ошибка: " + ex.getMessage());
            }
        }, 0, 5, TimeUnit.SECONDS);

        Thread.currentThread().join();
    }

    private static String envOr(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isEmpty() ? fallback : v;
    }
}
