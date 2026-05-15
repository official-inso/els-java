# els-spring-boot-starter

Spring Boot 3 auto-configuration for [`els-core`](https://central.sonatype.com/artifact/io.github.official-inso/els-core):

- Auto-configured `ElsClient` bean from `els.*` properties.
- MVC `HandlerExceptionResolver` that captures unhandled exceptions.
- Spring Boot Actuator `HealthIndicator` published as `elsHealthIndicator`.
- `ElsExceptionMode` enum (CAPTURE_AND_RETHROW / CAPTURE_AND_HANDLE).

![ELS dashboard — analytics & version regressions](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/04-analytics-dashboard.png)

## Install

```kotlin
dependencies {
    implementation("io.github.official-inso:els-spring-boot-starter:0.1.0")
}
```

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Quick start

`application.yml`:

```yaml
els:
  endpoint: https://api.insoweb.ru/els
  api-key: ${ELS_API_KEY:}
  app-slug: my-service
  min-level: warning
  max-buffer-file-size: 100MB
```

```java
@RestController
class MyController {
    private final ElsClient els;
    MyController(ElsClient els) { this.els = els; }

    @GetMapping("/")
    String index() { return "OK"; }
}
```

Server health appears at `/actuator/health` under the
`elsHealthIndicator` component.

## Links

- Source: <https://github.com/official-inso/els-java>
- Maven Central: <https://central.sonatype.com/artifact/io.github.official-inso/els-spring-boot-starter>
- License: MIT

---

# els-spring-boot-starter (RU)

Spring Boot 3 auto-configuration для [`els-core`](https://central.sonatype.com/artifact/io.github.official-inso/els-core):

- Auto-configured бин `ElsClient` из `els.*` properties.
- MVC `HandlerExceptionResolver`, захватывающий необработанные исключения.
- Spring Boot Actuator `HealthIndicator` под именем `elsHealthIndicator`.
- Enum `ElsExceptionMode` (CAPTURE_AND_RETHROW / CAPTURE_AND_HANDLE).

## Установка

```kotlin
dependencies {
    implementation("io.github.official-inso:els-spring-boot-starter:0.1.0")
}
```

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Быстрый старт

`application.yml`:

```yaml
els:
  endpoint: https://api.insoweb.ru/els
  api-key: ${ELS_API_KEY:}
  app-slug: my-service
  min-level: warning
  max-buffer-file-size: 100MB
```

```java
@RestController
class MyController {
    private final ElsClient els;
    MyController(ElsClient els) { this.els = els; }

    @GetMapping("/")
    String index() { return "OK"; }
}
```

Health сервера виден на `/actuator/health` под компонентом
`elsHealthIndicator`.

## Ссылки

- Исходники: <https://github.com/official-inso/els-java>
- Maven Central: <https://central.sonatype.com/artifact/io.github.official-inso/els-spring-boot-starter>
- Лицензия: MIT
