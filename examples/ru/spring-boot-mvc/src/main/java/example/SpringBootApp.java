package example;

import dev.insoweb.els.ElsClient;
import dev.insoweb.els.ElsLevel;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Spring Boot 3 MVC приложение с auto-configuration Inso ELS. Starter подключает:
 *   - бин ElsClient (из els.* в application.yml)
 *   - ElsExceptionResolver (захват необработанных исключений)
 *   - ElsHealthIndicator (на /actuator/health)
 *
 * Триггер исключения:
 *   curl http://localhost:8080/api/orders/0
 *
 * Ручной захват:
 *   curl http://localhost:8080/api/orders/42
 */
@SpringBootApplication
@RestController
public class SpringBootApp {

    private final ElsClient els;

    public SpringBootApp(ElsClient els) {
        this.els = els;
    }

    public static void main(String[] args) {
        SpringApplication.run(SpringBootApp.class, args);
    }

    @GetMapping("/")
    public String index() {
        return "OK";
    }

    @GetMapping("/api/orders/{id}")
    public String getOrder(@PathVariable int id) {
        if (id == 0) {
            // Пройдёт через ElsExceptionResolver → ELS dashboard.
            throw new IllegalArgumentException("order id 0 зарезервирован");
        }
        els.captureMessage("просмотр заказа", ElsLevel.INFO, "/api/orders");
        return "Order #" + id;
    }
}
