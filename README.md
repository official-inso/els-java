# Inso.Els — Java SDK for ELS

> ⚠️ **Work in progress.** v0.1.0 is being assembled in a series of commits.
> The core library compiles; tests, Spring Boot starter, SLF4J appender,
> examples, and full documentation will land before tag `v0.1.0` is published
> to Maven Central.

Official Java SDK for the **Error Logs Service (ELS)**. Wire-compatible with
the [Go](https://github.com/official-inso/els-go) and
[C#](https://github.com/official-inso/els-csharp) SDKs.

[Русская версия](README_RU.md)

## Packages

| Artifact | What it is |
|---|---|
| `io.github.official-inso:els-core` | Core SDK: client, options, batching worker, transport, disk buffer. |
| `io.github.official-inso:els-spring-boot-starter` | Spring Boot 3 auto-configuration + MVC exception resolver + Actuator health indicator. |
| `io.github.official-inso:els-slf4j` | SLF4J / Logback appender. |

## Install (planned, after Maven Central publish)

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("io.github.official-inso:els-core:0.1.0")
    implementation("io.github.official-inso:els-spring-boot-starter:0.1.0")   // optional
    implementation("io.github.official-inso:els-slf4j:0.1.0")                  // optional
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

## License

MIT
