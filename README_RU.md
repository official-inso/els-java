# Inso ELS — Java SDK

Официальный Java SDK для **сервиса логирования ошибок ELS**. Асинхронный
батчинг, retry с экспоненциальным backoff, буферизация на диск, Spring Boot
3 starter, SLF4J/Logback appender. Wire-формат совместим с
[Go](https://github.com/official-inso/els-go) и
[C#](https://github.com/official-inso/els-csharp) SDK.

[English version](README.md)

## Что вы получаете

ELS из коробки даёт админ-панель. Все события из вашего Java приложения
попадают сюда — с полнотекстовым поиском, фасетной фильтрацией, AI-диагностикой
и обнаружением регрессий по версиям.

| | |
|---|---|
| ![Список логов](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/01-error-logs-list.png) | ![Карточка события](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/02-event-detail-info.png) |
| Виртуальная таблица с сайдбаром фильтров (приложение, окружение, **версия**, источник, уровень, браузер, IP, категория). | Полные метаданные события: время, гео, окружение, **версия приложения**, fingerprint, session. |
| ![AI-диагностика](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/03-error-detail-ai.png) | ![Аналитика](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/04-analytics-dashboard.png) |
| Stack trace + AI-анализ: что сломалось, где, как чинить. | Хронология, donut'ы, виджет **«Регрессии по версиям»**. |

## Пакеты

Все артефакты публикуются на Maven Central под верифицированным
namespace'ом `io.github.official-inso`.

| Артефакт | Что внутри |
|---|---|
| `io.github.official-inso:els-core` | Основной SDK: клиент, опции, batching-worker, transport, disk buffer. Без runtime-зависимостей. |
| `io.github.official-inso:els-spring-boot-starter` | Spring Boot 3 auto-configuration + MVC exception resolver + Actuator health indicator. |
| `io.github.official-inso:els-slf4j` | Logback appender для маршрутизации SLF4J-вызовов в ELS. |

## Установка

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("io.github.official-inso:els-core:0.1.0")
    implementation("io.github.official-inso:els-spring-boot-starter:0.1.0") // опционально
    implementation("io.github.official-inso:els-slf4j:0.1.0")                // опционально
}
```

### Gradle (Groovy DSL)

```groovy
dependencies {
    implementation 'io.github.official-inso:els-core:0.1.0'
    implementation 'io.github.official-inso:els-spring-boot-starter:0.1.0'
    implementation 'io.github.official-inso:els-slf4j:0.1.0'
}
```

### Maven

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-core</artifactId>
    <version>0.1.0</version>
</dependency>
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-slf4j</artifactId>
    <version>0.1.0</version>
</dependency>
```

**Минимальные требования:** JDK 17 (core), Spring Boot 3.x (starter).

## Быстрый старт

### Plain Java

```java
try (ElsClient client = ElsClient.builder()
        .endpoint("https://api.insoweb.ru/els")
        .apiKey(System.getenv("ELS_API_KEY"))
        .appSlug("my-service")
        .deploymentEnv("PRODUCTION")
        .build()) {

    try {
        doWork();
    } catch (Exception ex) {
        client.captureError(ex, "/api/users");
    }

    client.flushAsync().join();
}
```

### Spring Boot 3

`application.yml`:

```yaml
els:
  endpoint: https://api.insoweb.ru/els
  api-key: ${ELS_API_KEY:}
  app-slug: my-service
  min-level: warning
  max-buffer-file-size: 100MB
```

И инжектим клиент:

```java
@RestController
class OrdersController {
    private final ElsClient els;
    OrdersController(ElsClient els) { this.els = els; }

    @GetMapping("/orders/{id}")
    String byId(@PathVariable long id) {
        els.captureMessage("просмотр заказа", ElsLevel.INFO, "/orders");
        return "Order #" + id;
    }
}
```

Необработанные исключения автоматически захватываются `HandlerExceptionResolver`'ом
из starter'а. Health сервера виден на `/actuator/health`
(`elsHealthIndicator`).

### SLF4J / Logback

```java
ElsAppender appender = new ElsAppender();
appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
appender.setClient(elsClient);
appender.setMinLevel(ElsLevel.WARNING);
appender.start();
((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(appender);

// Существующие SLF4J-вызовы автоматически захватываются:
logger.error("user {} failed", userId, throwable);
```

## Когда `Els` static facade, а когда DI

| Сценарий | Что использовать |
|---|---|
| Spring Boot / Quarkus / любой framework с DI-контейнером | DI — инжектим `ElsClient` |
| Консольные скрипты, batch-задачи без DI | `Els.init(opts)` + `Els.captureError(...)` |
| Библиотеки, не желающие навязывать lifetime / DI потребителю | Принимать `ElsClient` через конструктор |

## Возможности

- **Асинхронный батчинг** с настраиваемым размером и интервалом.
- **Retry с экспоненциальным backoff** + jitter, полное соблюдение `Retry-After`.
- **Disk buffering** — `.els-buffer.jsonl` байт-в-байт совместим с Go и C# SDK.
- **Sampling и MinLevel фильтр**; critical всегда проходит при
  `alwaysCaptureCritical = true` (по умолчанию).
- **User context** с `Map<String, Object>` extras.
- **Хуки**: синхронный `BeforeSend`, асинхронный `BeforeSendAsync`
  (комбинируется через `CompletableFuture`), `OnError`.
- **`tryHealthAsync()`** — non-throwing probe возвращает `ElsHealthResult`.
- **`StatsListener`** push event для observability-дашбордов.
- **`Els.isRetryable(throwable)`** — разворачивает `CompletionException` /
  `ExecutionException`, ходит по `getCause()`.
- **Корректное завершение**: `client.close()` дренирует очередь и
  персистит остаток в disk buffer.

## Шпаргалка

| Что нужно | Как |
|---|---|
| Быстрый захват в консоли | `ElsClient.builder().build()` или `Els.init(opts)` |
| Spring Boot 3 | `els-spring-boot-starter` + `application.yml` |
| SLF4J / Logback | `ElsAppender` из `els-slf4j` |
| Liveness probe | `els-spring-boot-starter` поднимает `elsHealthIndicator` в Actuator |
| Без 500 от middleware | `els.middleware.mode=CAPTURE_AND_HANDLE` |
| PII-маскирование | `ElsOptions.beforeSend(...)` или `.beforeSendAsync(...)` |
| Сэмплинг без потери critical | `sampleRate=0.1`, `alwaysCaptureCritical=true` (default) |
| Подписаться на внутренние метрики | `client.addStatsListener(stats -> ...)` |

## Примеры

- [Минимальный quick-start (EN)](examples/en/minimal-quickstart) / [(RU)](examples/ru/minimal-quickstart)
- [Базовый (EN)](examples/en/basic) / [(RU)](examples/ru/basic)
- [Spring Boot MVC (EN)](examples/en/spring-boot-mvc) / [(RU)](examples/ru/spring-boot-mvc)
- [SLF4J / Logback (EN)](examples/en/slf4j-logback) / [(RU)](examples/ru/slf4j-logback)
- [Worker (EN)](examples/en/worker) / [(RU)](examples/ru/worker)
- [Filtering (EN)](examples/en/filtering) / [(RU)](examples/ru/filtering)

## Справочник полей

См. [docs/FIELDS.md](docs/FIELDS.md) (EN) и [docs/FIELDS_RU.md](docs/FIELDS_RU.md) (RU).

## Публикация на Maven Central

См. [docs/PUBLISHING.md](docs/PUBLISHING.md) — настройка GPG + Sonatype
user token + GitHub Actions secrets для `release.yml`.

## Лицензия

MIT
