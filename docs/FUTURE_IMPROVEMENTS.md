# Future improvements

Items deferred from v0.1.0 and tracked for later releases.

## Quarkus extension

Quarkus is the third major JVM ecosystem (after plain JVM and Spring Boot).
A `els-quarkus` extension with `@ConfigMapping`, `RuntimeValue`, and
`HttpServerOptionsCustomizer` integration is on the roadmap.

## Spring Boot 2.7 backport

Spring Boot 2.7 hits end-of-life in 2025 but is still widely deployed.
A `els-spring-boot2-starter` module would target Java 8 / 11 with javax.\*
imports.

## Kotlin coroutine API

Provide `suspend`-aware wrappers around `CompletableFuture` for Kotlin
projects: `client.sendErrorAsync(...).await()` becomes `client.sendError(...)`.

## Native Image (GraalVM AOT)

Although the current JSON serializer is reflection-free, several internal
classes use `java.util.LinkedHashMap` / reflection on `HttpResponse` headers
that aren't yet annotated for `native-image`. A `reflect-config.json` and
matching tests are tracked here.

## Reactive transport (WebFlux)

The `els-spring-boot-starter` currently captures via the MVC
`HandlerExceptionResolver`. WebFlux uses a different exception plumbing
(`WebExceptionHandler`). A separate `WebFluxConfig` block under the same
starter would close that gap.

## Additional examples

The first release ships 6 example pairs (EN + RU). The following scenarios
are queued for v0.2:

- `health-checks` — explicit Actuator example beyond the auto-wired indicator
- `multi-tenant` — per-request `UserContext` via Spring `RequestScope`
- `custom-http-client` — BYO `java.net.http.HttpClient` (proxy / mTLS)
- `resilience` — Resilience4j on top of the SDK transport
- `webflux` — Spring Boot 3 + WebFlux reactive
- `quarkus` — Quarkus integration example (depends on the extension above)

## Spring Boot 3 WebFilter as middleware default

Currently the starter wires only `HandlerExceptionResolver`. Some
deployments prefer servlet `Filter`-based capture (for example, when MVC is
disabled and you only serve static content). A configurable
`ElsWebFilter` is planned.

## Trusted Publishing instead of long-lived secrets

Sonatype Central Portal now supports OIDC-based publishing without
long-lived `MAVEN_CENTRAL_PASSWORD`. Once the official Gradle plugin
support lands, the publish workflow can move off the user-token model.
