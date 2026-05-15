# Spring Boot MVC пример (RU)

Spring Boot 3 web-приложение с `els-spring-boot-starter`:
auto-configured `ElsClient`, MVC exception resolver, Actuator health
indicator.

```bash
export ELS_API_KEY=ваш-api-ключ
./gradlew :example-ru-spring-boot-mvc:run
```

Затем:

```bash
curl http://localhost:8080/                # OK
curl http://localhost:8080/api/orders/42   # захват INFO
curl http://localhost:8080/api/orders/0    # throws → захват CRITICAL
curl http://localhost:8080/actuator/health # включая ELS reachability
```
