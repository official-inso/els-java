# Spring Boot MVC example (EN)

Spring Boot 3 web app showing the `els-spring-boot-starter`:
auto-configured `ElsClient`, MVC exception resolver, Actuator health
indicator.

```bash
export ELS_API_KEY=your-api-key
./gradlew :example-en-spring-boot-mvc:run
```

Then:

```bash
curl http://localhost:8080/                # OK
curl http://localhost:8080/api/orders/42   # captures INFO
curl http://localhost:8080/api/orders/0    # throws → captured as CRITICAL
curl http://localhost:8080/actuator/health # includes ELS reachability
```
