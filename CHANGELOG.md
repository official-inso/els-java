# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.2.0] - 2026-05-20

### Changed

- **Breaking:** the ELS endpoint is now hardcoded in the SDK. `ElsOptions.endpoint`
  is optional (defaults to the production URL) and no longer reported as a
  required field by `validate()`/`normalize()`. Set it only for
  self-hosted/testing.

## [0.1.x]

### Added

- Initial Java SDK with async batching, retry, disk buffering.
- `els-core` package (Java 17+, zero runtime dependencies).
- `els-spring-boot-starter` for Spring Boot 3+ auto-configuration.
- `els-slf4j` Logback appender.
- Examples (EN/RU) for plain JVM, Spring Boot MVC, Spring Boot WebFlux, SLF4J, Worker, Resilience, MultiTenant.
- Documentation (EN/RU): `README`, `docs/FIELDS`, `docs/ARCHITECTURE`, `docs/PUBLISHING`.

### DX polish (pre-release)

- `Els` static facade: capture-before-init prints a one-time warning to
  `System.err` instead of silently dropping events.
- `ElsOptions.normalize()` collects every configuration problem and reports
  them in a single `ElsConfigurationException` (no more fix-one,
  rebuild, fix-next loop).
- `ElsClient`: new default methods — `clearUser()`, synchronous `send(...)`,
  `sendEntry(...)`, `flush(...)`, `health()`, `tryHealth()` — friendly to
  CLI / batch jobs that don't need futures.
- `CaptureOptions`: short factory methods — `of(url)`, `of(url, level)`,
  `of(url, level, meta)`, `withLevel(level)`.
- `Els` facade: synchronous `send`/`flush`/`tryHealth` proxies and
  `tryHealthAsync` that returns a structured failure when no client is
  active.
- `ElsAppender`: validates configuration in `start()` (reports a clear error
  via Logback's status manager when neither client nor endpoint/apiKey are
  set) and supports self-bootstrap via `<endpoint>` / `<apiKey>` in
  `logback.xml`.
- `ElsExceptionResolver` (Spring Boot starter): `CAPTURE_AND_HANDLE` now
  uses `response.sendError(500)` instead of a 302 `RedirectView("error")`,
  so JSON API clients see a proper 500 and `BasicErrorController` handles
  rendering.

[Unreleased]: https://github.com/official-inso/els-java/compare/HEAD
