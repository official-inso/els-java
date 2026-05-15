# Error entry fields

All fields the .NET SDK can send to the ELS API. JSON property names use the
wire format from the [Go SDK](https://github.com/official-inso/els-go) so
records are interchangeable across SDKs.

## Required

| Field | Type | Max length | Description |
|-------|------|-----------|-------------|
| `message` | string | 10,000 | Error message. |
| `url` | string | 2,000 | URL where the error occurred. Use `CaptureOptions.builder().url(...)` or `WithHttpContext()`. |

## Auto-filled by the SDK

| Field | Default source | Description |
|-------|----------------|-------------|
| `timestamp` | `DateTimeOffset.UtcNow` | RFC 3339 / ISO 8601 UTC. |
| `level` | `ElsOptions.defaultLevel()` | `critical` / `error` / `warning` / `info` / `debug`. |
| `source` | `ElsOptions.defaultSource()` | `server` / `client`. |
| `appSlug` | `ElsOptions.appSlug()` | Application identifier. |
| `deploymentEnv` | `ElsOptions.deploymentEnv()` | Normalized server-side (`dev` → `DEV`, …). |
| `serviceName` | `ElsOptions.serviceName()` | Microservice name. |
| `sessionId` | Auto-generated | Process-level session identifier (`els-<hex>`). |
| `stack` | Exception or current stack | Only for `CaptureError`. |

## Optional

Set via `CaptureOptions.WithXxx()` or directly on `ErrorEntry`:

| Field | Type | Option | Description |
|-------|------|--------|-------------|
| `stack` | string | `captureOptions.stack(s)` | Override the auto-captured stack. |
| `componentStack` | string | `captureOptions.componentStack(s)` | Framework component trace. |
| `userAgent` | string | `captureOptions.userAgent(ua)` | Client UA. |
| `language` | string | `captureOptions.language(l)` | Client locale, e.g. `"en-US"`. |
| `screenSize` | string | — | `WxH`, client-side only. |
| `viewportSize` | string | — | `WxH`, client-side only. |
| `referrer` | string | `captureOptions.referrer(r)` | HTTP Referer. |
| `httpStatus` | number | `captureOptions.httpStatus(s)` | Status code of the failed response. |
| `durationMs` | number | `captureOptions.durationMs(ms)` | Duration of the failed operation. |
| `appVersion` | string | `captureOptions.appVersion(v)` | Per-entry version override. |
| `serviceName` | string | `captureOptions.serviceName(n)` | Per-entry service override. |
| `sessionId` | string | `captureOptions.sessionId(id)` | Per-entry session override. |
| `meta` | object | `captureOptions.meta(m)` / `captureOptions.putMeta(k, v)` | Arbitrary key-value data. |

## Convenience options

| Option | Effect |
|--------|--------|
| `captureOptions.cause(ex)` | Flattens `getCause()` (up to 8 levels) and `Throwable.getCause()` into `meta["error.causes"]`. |
| `captureOptions.url(req.method() + " " + req.path())` *(`els-spring-boot-starter`)* | Extracts URL, UA, Referer, Accept-Language, request id, forwarded-for; adds `http.method`, `http.host`, `http.remoteAddr`, etc. to `meta`. |
| `captureOptions.url(req.method() + " " + req.path())` *(`els-spring-boot-starter`)* | Same, but takes an `HttpRequest` directly. |

## Level values

| Wire value | Enum | When to use |
|------------|------|-------------|
| `critical` | `ElsLevel.CRITICAL` | System down, data loss. Never sampled out. |
| `error` | `ElsLevel.ERROR` | Operation failed. |
| `warning` | `ElsLevel.WARNING` | Potential issue. |
| `info` | `ElsLevel.INFO` | Significant event. |
| `debug` | `ElsLevel.DEBUG` | Diagnostic detail. |

## Source values

| Wire value | Enum | Description |
|------------|------|-------------|
| `server` | `ElsSource.SERVER` | Backend / server-side. |
| `client` | `ElsSource.CLIENT` | Frontend / browser / mobile. |

## Environment normalization

ELS normalizes `deploymentEnv` case-insensitively:

| You send | Stored as |
|----------|-----------|
| `dev`, `development`, `test` | `DEV` |
| `staging`, `stage`, `stg` | `STAGING` |
| `prod`, `production` | `PRODUCTION` |
| anything else | upper-cased |

## Server-generated fields

These are computed server-side; the SDK does not set them:

| Field | Description |
|-------|-------------|
| `traceId` | Unique per-record identifier. |
| `browser` | Parsed from `userAgent`. |
| `urlPath` | Normalized path (UUIDs / numeric ids replaced). |
| `errorCategory` | Auto-categorized from message. |
| `fingerprint` | Hash of message + first stack frame + source. |
| `ip` | Client IP. |

## User context meta keys

When `client.setUser(...)` is set, the SDK adds the following entries to `meta` for every
subsequent capture:

| Meta key | Source |
|----------|--------|
| `user.id` | `UserContext.id()` |
| `user.email` | `UserContext.email()` |
| `user.name` | `UserContext.name()` |
| `user.<k>` | Each `UserContext.extra` entry |
