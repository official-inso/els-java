# Inso.Els — Java SDK для ELS

> ⚠️ **В работе.** v0.1.0 собирается серией коммитов. Core-библиотека уже
> компилируется; тесты, Spring Boot starter, SLF4J appender, примеры и полная
> документация будут добавлены до тега `v0.1.0`, который публикуется на
> Maven Central.

Официальный Java SDK для **сервиса логирования ошибок ELS**. Wire-формат
совместим с [Go](https://github.com/official-inso/els-go) и
[C#](https://github.com/official-inso/els-csharp) SDK.

[English version](README.md)

## Пакеты

| Артефакт | Что внутри |
|---|---|
| `io.github.official-inso:els-core` | Основной SDK: клиент, опции, batching-worker, transport, disk buffer. |
| `io.github.official-inso:els-spring-boot-starter` | Spring Boot 3 auto-configuration + MVC exception resolver + Actuator health indicator. |
| `io.github.official-inso:els-slf4j` | SLF4J / Logback appender. |

## Установка (планируется после публикации на Maven Central)

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("io.github.official-inso:els-core:0.1.0")
    implementation("io.github.official-inso:els-spring-boot-starter:0.1.0")   // опционально
    implementation("io.github.official-inso:els-slf4j:0.1.0")                  // опционально
}
```

### Maven

```xml
<dependency>
    <groupId>io.github.official-inso</groupId>
    <artifactId>els-core</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Лицензия

MIT
