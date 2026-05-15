# els-slf4j

Logback appender for [`els-core`](https://central.sonatype.com/artifact/io.github.official-inso/els-core).
Routes SLF4J `Logger` calls to ELS so existing logging code automatically
captures errors without rewrites.

![ELS dashboard — event detail with AI diagnosis](https://raw.githubusercontent.com/official-inso/els-go/main/docs/screenshots/03-error-detail-ai.png)

## Install

```kotlin
dependencies {
    implementation("io.github.official-inso:els-slf4j:0.1.0")
}
```

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-slf4j</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Quick start

```java
ElsAppender appender = new ElsAppender();
appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
appender.setClient(elsClient);
appender.setMinLevel(ElsLevel.WARNING);
appender.start();
((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(appender);

// Existing SLF4J calls auto-capture:
logger.error("user {} failed", userId, throwable);
```

### `logback.xml` configuration

The appender can also bootstrap its own `ElsClient` from XML, without any
programmatic setup:

```xml
<appender name="ELS" class="dev.insoweb.els.slf4j.ElsAppender">
    <endpoint>https://api.insoweb.ru/els</endpoint>
    <apiKey>${ELS_API_KEY}</apiKey>
    <appSlug>my-service</appSlug>
    <minLevel>WARNING</minLevel>
</appender>
<root level="INFO">
    <appender-ref ref="ELS"/>
</root>
```

When `endpoint`/`apiKey` are set in XML, the appender owns the `ElsClient`
lifecycle and closes it on `LoggerContext` stop.

## Links

- Source: <https://github.com/official-inso/els-java>
- Maven Central: <https://central.sonatype.com/artifact/io.github.official-inso/els-slf4j>
- License: MIT

---

# els-slf4j (RU)

Logback appender для [`els-core`](https://central.sonatype.com/artifact/io.github.official-inso/els-core).
Маршрутизирует вызовы SLF4J `Logger` в ELS — существующий код логирования
автоматически захватывает ошибки без переписывания.

## Установка

```kotlin
dependencies {
    implementation("io.github.official-inso:els-slf4j:0.1.0")
}
```

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-slf4j</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Быстрый старт

```java
ElsAppender appender = new ElsAppender();
appender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
appender.setClient(elsClient);
appender.setMinLevel(ElsLevel.WARNING);
appender.start();
((Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).addAppender(appender);

// Существующие SLF4J-вызовы автоматически захватываются:
logger.error("пользователь {} упал", userId, throwable);
```

### Конфигурация через `logback.xml`

Appender умеет сам создавать `ElsClient` из XML — программная настройка
необязательна:

```xml
<appender name="ELS" class="dev.insoweb.els.slf4j.ElsAppender">
    <endpoint>https://api.insoweb.ru/els</endpoint>
    <apiKey>${ELS_API_KEY}</apiKey>
    <appSlug>my-service</appSlug>
    <minLevel>WARNING</minLevel>
</appender>
<root level="INFO">
    <appender-ref ref="ELS"/>
</root>
```

Когда `endpoint`/`apiKey` заданы в XML, appender владеет жизненным циклом
`ElsClient` и закрывает его при остановке `LoggerContext`.

## Ссылки

- Исходники: <https://github.com/official-inso/els-java>
- Maven Central: <https://central.sonatype.com/artifact/io.github.official-inso/els-slf4j>
- Лицензия: MIT
