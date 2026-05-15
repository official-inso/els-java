# Inso ELS — Java SDK

Официальный Java SDK для **Error Logs Service (ELS)** — управляемого SaaS централизованного сбора событий (от debug до fatal) с AI-диагностикой ошибок. Асинхронный батчинг, retry с экспоненциальным backoff, буферизация на диск, Spring Boot 3 starter, SLF4J/Logback appender. Wire-формат совместим с [Go](https://github.com/official-inso/els-go) и [C#](https://github.com/official-inso/els-csharp) SDK.

> 🇬🇧 [English version → README.md](README.md)

## Что вы получаете

ELS из коробки даёт встроенную админ-панель. Каждое событие, отправленное этим SDK, попадает туда — с полнотекстовым поиском, фасетной фильтрацией, AI-диагностикой и обнаружением регрессий по версиям.

| | |
|---|---|
| ![Список логов](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/01-error-logs-list.png) | ![Карточка события](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/02-event-detail-info.png) |
| Виртуальная таблица с фасетным сайдбаром (приложение, окружение, **версия**, источник, уровень, браузер, IP, категория). Live-режим обновляет данные каждые 5с. | Полные метаданные события: время, гео, окружение, **версия приложения**, fingerprint, session, карточки повторений, корреляция в рамках сессии. |
| ![AI-диагностика](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/03-error-detail-ai.png) | ![Аналитика](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/04-analytics-dashboard.png) |
| Распарсенный stack trace + AI-анализ: что сломалось, где, как чинить. | Timeline, donut'ы, топ URL/IP, тепловая карта по часам, **виджет регрессий по версиям**. |

Ещё нет API-ключа? **[Зарегистрируйтесь на lk.insoweb.ru](https://lk.insoweb.ru)** — займёт минуту.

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

## Миграция

### С Logback (standalone)

**Было:**

```xml
<!-- logback.xml -->
<configuration>
  <appender name="HTTP" class="ch.qos.logback.classic.net.SocketAppender">
    <remoteHost>logs.example.com</remoteHost>
    <port>514</port>
  </appender>
  <root level="INFO">
    <appender-ref ref="HTTP" />
  </root>
</configuration>
```

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
private static final Logger log = LoggerFactory.getLogger(MyClass.class);
log.info("User {} logged in", userId);
log.error("Payment failed", ex);
```

**Стало:**

```java
// logback.xml менять не обязательно — оставьте ваш Console appender.
// Добавьте ELS appender программно ИЛИ через logback.xml:

import com.inso.els.slf4j.ElsAppender;
import com.inso.els.ElsClient;
import com.inso.els.ElsLevel;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;

ElsClient client = ElsClient.builder()
    .endpoint("https://api.insoweb.ru/els")
    .apiKey(System.getenv("ELS_API_KEY"))
    .appSlug("my-service")
    .build();

ElsAppender appender = new ElsAppender();
appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
appender.setClient(client);
appender.setMinLevel(ElsLevel.INFO);
appender.start();

((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(appender);
```

| Logback | ELS | Заметки |
|---|---|---|
| `<appender class="...">` | `ElsAppender` | Один appender в сторону ELS |
| `<root level="INFO">` | `appender.setMinLevel(ElsLevel.INFO)` | То же |
| `RollingFileAppender` | Server-side retention | Ротация файлов — вне scope |
| MDC (`MDC.put`) | `client.user(...)` или `child.with(meta)` | |
| Layouts / encoders | Всегда JSON на проводе | Формат не настраивается |

**Подводные камни:**

- `ConsoleAppender` оставьте для локального dev — ELS это удалённый sink, не замена stdout.
- `AsyncAppender` не нужен: SDK async по умолчанию.

---

### С Log4j2

**Было:**

```xml
<!-- log4j2.xml -->
<Configuration>
  <Appenders>
    <Http name="Http" url="https://logs.example.com/ingest" />
  </Appenders>
  <Loggers>
    <Root level="info"><AppenderRef ref="Http" /></Root>
  </Loggers>
</Configuration>
```

```java
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
private static final Logger log = LogManager.getLogger();
log.info("User {} logged in", userId);
log.error("Payment failed", ex);
```

**Стало:** прокиньте Log4j2 через SLF4J (`log4j-to-slf4j`), затем подключите `ElsAppender` как выше. Call-сайты менять не нужно.

```xml
<dependency>
  <groupId>org.apache.logging.log4j</groupId>
  <artifactId>log4j-to-slf4j</artifactId>
</dependency>
<dependency>
  <groupId>io.github.official-inso</groupId>
  <artifactId>els-slf4j</artifactId>
  <version>0.1.0</version>
</dependency>
```

| Log4j2 | ELS | Заметки |
|---|---|---|
| `LogManager.getLogger()` | `LoggerFactory.getLogger()` | Или Log4j API через `log4j-to-slf4j` |
| Log4j2-appenders | `ElsAppender` через SLF4J | Мост через SLF4J — минимум изменений |
| ThreadContext (`ThreadContext.put`) | `client.user(...)` или `child.with(meta)` | |
| `RollingFileAppender` | Server-side retention | Вне scope |

**Подводные камни:**

- Не смешивайте «Log4j-binding-to-SLF4J» и «SLF4J-binding-to-Log4j» — выбирайте одно направление.
- Log4j2 async loggers не нужны; ELS async по умолчанию.

---

### С чистого SLF4J

Вы уже используете SLF4J — добавьте только мост.

**Было:**

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
private static final Logger log = LoggerFactory.getLogger(MyClass.class);
log.info("User {} logged in", userId);
```

**Стало:** добавьте `els-slf4j` и подключите `ElsAppender` (см. раздел Logback). Изменений в call-сайтах не нужно.

```xml
<dependency>
  <groupId>io.github.official-inso</groupId>
  <artifactId>els-slf4j</artifactId>
  <version>0.1.0</version>
</dependency>
```

| SLF4J | ELS | Заметки |
|---|---|---|
| `LoggerFactory.getLogger(X.class)` | без изменений | Drop-in |
| `log.info(template, args)` | без изменений | Авто-роутинг в ELS через `ElsAppender` |
| MDC | без изменений в коде | MDC-ключи мапьте в meta через небольшую обёртку, если нужно на проводе |

**Подводные камни:**

- Несколько SLF4J-bindings в classpath дают warning на старте — оставьте один (Logback) и положите `els-slf4j` рядом.

---

### С sentry-java

**Было:**

```java
import io.sentry.Sentry;
import io.sentry.SentryOptions;

Sentry.init(options -> {
    options.setDsn("https://public@sentry.example.com/1");
    options.setEnvironment("production");
    options.setRelease("1.2.3");
});

Sentry.captureException(ex);
Sentry.captureMessage("payment timeout");
Sentry.setUser(new User() {{ setId("42"); }});
```

**Стало:**

```java
import com.inso.els.ElsClient;
import com.inso.els.ElsLevel;
import com.inso.els.UserContext;

ElsClient client = ElsClient.builder()
    .endpoint("https://api.insoweb.ru/els")
    .apiKey(System.getenv("ELS_API_KEY"))
    .appSlug("my-service")
    .deploymentEnv("PRODUCTION")
    .appVersion("1.2.3")
    .build();

client.setUser(new UserContext("42", null, null, null));
client.captureError(ex, "/api/pay");
client.captureMessage("payment timeout", ElsLevel.WARNING, "/api/pay");
```

| Sentry | ELS | Заметки |
|---|---|---|
| `Dsn` | `endpoint` + `apiKey` + `appSlug` | Три явных поля |
| `setEnvironment` | `deploymentEnv` | Фиксированный enum |
| `setRelease` | `appVersion` | Любая строка ≤128 |
| `captureException(ex)` | `client.captureError(ex)` | |
| `captureMessage(msg)` | `client.captureMessage(msg, level, url)` | |
| `setUser(...)` | `client.setUser(new UserContext(...))` | |
| `BeforeSendCallback` | `ElsOptions.beforeSend(...)` / `beforeSendAsync(...)` | |
| Performance / tracing | не предоставляется | ELS — про логи |
| Source maps / SCM | не предоставляется | Парьте с другим инструментом |

**Подводные камни:**

- Spring-интеграция Sentry (`sentry-spring-boot-starter`) оборачивает Spring exception resolver. Замените на `els-spring-boot-starter` — starter подставит эквивалентный `HandlerExceptionResolver`.
- Breadcrumbs аналога не имеют — используйте `child(...)` per request.

---

## Примеры

- [Минимальный quick-start (EN)](examples/en/minimal-quickstart) / [(RU)](examples/ru/minimal-quickstart)
- [Базовый (EN)](examples/en/basic) / [(RU)](examples/ru/basic)
- [Spring Boot MVC (EN)](examples/en/spring-boot-mvc) / [(RU)](examples/ru/spring-boot-mvc)
- [SLF4J / Logback (EN)](examples/en/slf4j-logback) / [(RU)](examples/ru/slf4j-logback)
- [Worker (EN)](examples/en/worker) / [(RU)](examples/ru/worker)
- [Filtering (EN)](examples/en/filtering) / [(RU)](examples/ru/filtering)

## Справочник полей

См. [docs/FIELDS.md](docs/FIELDS.md) (EN) и [docs/FIELDS_RU.md](docs/FIELDS_RU.md) (RU).

## Почему ELS

ELS для JVM — сфокусированный SaaS для логирования, а не observability-комбайн. Оптимизирован под скорость захвата, AI-диагностику и дешевизну интеграции.

- **Меньше веса.** `els-core` без runtime-зависимостей — один jar, без relocations.
- **Ноль внешних API.** Только `POST /errors[/batch]` и `GET /health`.
- **AI-диагностика** на каждом stack trace, из коробки — без аддонов.
- **5 минут интеграции.** Один Maven-coordinate, один бин — готово.
- **Прозрачные тарифы.** Цены в личном кабинете.

### Подробное сравнение

| Категория | ELS | Sentry | Datadog / New Relic | Grafana Loki | LogRocket / Logtail / BetterStack |
|---|---|---|---|---|---|
| Модель хостинга | Managed SaaS | SaaS или self-hosted | Только SaaS | Self-hosted / Grafana Cloud | SaaS |
| Runtime-зависимости SDK | Ноль | Средне (саб-SDK, интеграции) | Тяжёлый агент + tracing | Promtail / агент | Средне |
| Время интеграции | ~5 мин | 10–20 мин | 30–60 мин | Часы — дни | 10–20 мин |
| AI-диагностика | Встроена | Платный аддон | Платный аддон | Нет | Нет |
| Группировка / fingerprint | Да | Да | Да | Вручную через LogQL | Частично |
| Source-map upload | Нет | Да | Да | н/п | Частично |
| Session replay (frontend) | Нет | Платно | Платно | н/п | Да (core) |
| Distributed tracing / APM | Нет | Частично | Да (core) | Да с Tempo | Нет |
| Метрики инфраструктуры | Нет | Нет | Да (core) | Да с Mimir | Нет |
| Хранение на free-тарифе | 24 часа | 30 дней (лимит объёма) | Только триал | Self-cost | 3–30 дней |
| Поддержка / документация на русском | Нативно | Сообщество | Ограничено | Сообщество | Нет |

### Когда ELS — неподходящий выбор

- Нужен один вендор на **APM + логи + метрики** одним счётом — берите Datadog или New Relic.
- Триаж фронтенда строится вокруг **DOM session replay** — LogRocket или Sentry Replay.
- Публичное мобильное приложение, нужны symbolication и ANR-детект — Firebase Crashlytics или Sentry Mobile.

Во всех остальных сценариях — backend-ошибки, JS-ошибки фронта, request-логи, структурированные события с version-aware-аналитикой — ELS даёт самый короткий путь до рабочей панели.

→ **Регистрация на [lk.insoweb.ru](https://lk.insoweb.ru)** для API-ключа.

## Другие ELS SDK

Тот же wire-формат, та же панель — выбирайте по стеку.

**JVM** (этот репо)
- `io.github.official-inso:els-core` — основной SDK
- `io.github.official-inso:els-spring-boot-starter` — Spring Boot 3 auto-config
- `io.github.official-inso:els-slf4j` — Logback appender

**Node.js**
- [`@inso_web/els-client`](https://github.com/official-inso/els-client) — базовый TS / Node / browser клиент
- [`@inso_web/els-express`](https://github.com/official-inso/els-express) — Express middleware
- [`@inso_web/els-next`](https://github.com/official-inso/els-next) — хелперы Next.js
- [`@inso_web/els-nest`](https://github.com/official-inso/els-nest) — NestJS module
- [`@inso_web/els-react`](https://github.com/official-inso/els-react) — React Provider, hooks, ErrorBoundary
- [`@inso_web/els-vue`](https://github.com/official-inso/els-vue) — Vue 3 plugin

**Другие стеки**
- [`Inso.Els`](https://github.com/official-inso/els-csharp) — .NET (Core + ASP.NET Core + ILogger)
- [`github.com/official-inso/els-go`](https://github.com/official-inso/els-go) — Go

## Тарифы

Free-тариф — **хранение логов 24 часа**. Полный прайс на **[lk.insoweb.ru](https://lk.insoweb.ru)**.

## Публикация на Maven Central

См. [docs/PUBLISHING.md](docs/PUBLISHING.md) — настройка GPG + Sonatype
user token + GitHub Actions secrets для `release.yml`.

## Лицензия

MIT
