# els-core

Core Java SDK for ELS (Error Logs Service). Async batching, retry with
exponential backoff, disk-based buffering, zero runtime dependencies.

![ELS dashboard — logs list](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/01-error-logs-list.png)
![ELS dashboard — event detail with AI diagnosis](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/03-error-detail-ai.png)

## Install

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.github.official-inso:els-core:0.1.0")
}
```

```xml
<!-- pom.xml -->
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-core</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Quick start

```java
try (ElsClient client = ElsClient.builder()
        .endpoint("https://api.insoweb.ru/els")
        .apiKey("your-api-key")
        .appSlug("my-service")
        .build()) {

    client.captureError(throwable, "/api/users");
    client.flushAsync().join();
}
```

## Companion packages

- [`els-spring-boot-starter`](https://central.sonatype.com/artifact/io.github.official-inso/els-spring-boot-starter)
  — auto-configuration + MVC exception resolver + Actuator health indicator.
- [`els-slf4j`](https://central.sonatype.com/artifact/io.github.official-inso/els-slf4j)
  — Logback appender that routes SLF4J calls to ELS.

## Links

- Source: <https://github.com/official-inso/els-java>
- Maven Central: <https://central.sonatype.com/artifact/io.github.official-inso/els-core>
- License: MIT

---

# els-core (RU)

Основной Java SDK для ELS — сервиса логирования ошибок. Асинхронный
батчинг, retry с экспоненциальным backoff, буферизация на диск, без
runtime-зависимостей.

## Установка

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.github.official-inso:els-core:0.1.0")
}
```

```xml
<!-- pom.xml -->
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-core</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Быстрый старт

```java
try (ElsClient client = ElsClient.builder()
        .endpoint("https://api.insoweb.ru/els")
        .apiKey("ваш-api-ключ")
        .appSlug("my-service")
        .build()) {

    client.captureError(throwable, "/api/users");
    client.flushAsync().join();
}
```

## Сопутствующие пакеты

- [`els-spring-boot-starter`](https://central.sonatype.com/artifact/io.github.official-inso/els-spring-boot-starter)
  — auto-configuration + MVC exception resolver + Actuator health indicator.
- [`els-slf4j`](https://central.sonatype.com/artifact/io.github.official-inso/els-slf4j)
  — Logback appender, маршрутизирующий SLF4J-вызовы в ELS.

## Ссылки

- Исходники: <https://github.com/official-inso/els-java>
- Maven Central: <https://central.sonatype.com/artifact/io.github.official-inso/els-core>
- Лицензия: MIT
