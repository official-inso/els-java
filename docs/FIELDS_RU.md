# Поля записи ошибки

Все поля, которые .NET SDK может отправить в ELS. JSON-имена полей совпадают с
wire-форматом [Go SDK](https://github.com/official-inso/els-go), так что записи
взаимозаменяемы между SDK.

## Обязательные

| Поле | Тип | Макс. длина | Описание |
|------|------|-------------|----------|
| `message` | string | 10 000 | Текст ошибки. |
| `url` | string | 2 000 | URL, где произошла ошибка. Через `CaptureOptions.builder().url(...)` или `WithHttpContext()`. |

## Автозаполняемые SDK

| Поле | Источник по умолчанию | Описание |
|------|----------------------|----------|
| `timestamp` | `DateTimeOffset.UtcNow` | RFC 3339 / ISO 8601 UTC. |
| `level` | `ElsOptions.defaultLevel()` | `critical` / `error` / `warning` / `info` / `debug`. |
| `source` | `ElsOptions.defaultSource()` | `server` / `client`. |
| `appSlug` | `ElsOptions.appSlug()` | Идентификатор приложения. |
| `deploymentEnv` | `ElsOptions.deploymentEnv()` | Нормализуется на сервере (`dev` → `DEV`, …). |
| `serviceName` | `ElsOptions.serviceName()` | Имя микросервиса. |
| `sessionId` | Автогенерация | Process-level идентификатор сессии (`els-<hex>`). |
| `stack` | Из исключения или текущий стек | Только для `CaptureError`. |

## Опциональные

Задаются через `CaptureOptions.WithXxx()` либо прямо на `ErrorEntry`:

| Поле | Тип | Опция | Описание |
|------|------|-------|----------|
| `stack` | string | `captureOptions.stack(s)` | Переопределяет авто-стек. |
| `componentStack` | string | `captureOptions.componentStack(s)` | Компонентный стек фреймворка. |
| `userAgent` | string | `captureOptions.userAgent(ua)` | UA клиента. |
| `language` | string | `captureOptions.language(l)` | Локаль, например `"en-US"`. |
| `screenSize` | string | — | `WxH`, только клиентская сторона. |
| `viewportSize` | string | — | `WxH`, только клиентская сторона. |
| `referrer` | string | `captureOptions.referrer(r)` | HTTP Referer. |
| `httpStatus` | number | `captureOptions.httpStatus(s)` | Код ответа упавшей операции. |
| `durationMs` | number | `captureOptions.durationMs(ms)` | Длительность упавшей операции. |
| `appVersion` | string | `captureOptions.appVersion(v)` | Per-entry переопределение версии. |
| `serviceName` | string | `captureOptions.serviceName(n)` | Per-entry имя сервиса. |
| `sessionId` | string | `captureOptions.sessionId(id)` | Per-entry session id. |
| `meta` | object | `captureOptions.meta(m)` / `captureOptions.putMeta(k, v)` | Произвольные key-value. |

## Удобные опции

| Опция | Эффект |
|-------|--------|
| `captureOptions.cause(ex)` | Разворачивает `getCause()` (до 8 уровней) и `Throwable.getCause()` в `meta["error.causes"]`. |
| `captureOptions.url(req.method() + " " + req.path())` *(`els-spring-boot-starter`)* | Извлекает URL, UA, Referer, Accept-Language, request id, forwarded-for; добавляет `http.method`, `http.host`, `http.remoteAddr` и др. в `meta`. |
| `captureOptions.url(req.method() + " " + req.path())` *(`els-spring-boot-starter`)* | То же, но принимает `HttpRequest` напрямую. |

## Значения уровня

| Wire-значение | Enum | Когда использовать |
|---------------|------|-------------------|
| `critical` | `ElsLevel.CRITICAL` | Сервис лежит, потеря данных. Никогда не сэмплируется. |
| `error` | `ElsLevel.ERROR` | Операция упала. |
| `warning` | `ElsLevel.WARNING` | Потенциальная проблема. |
| `info` | `ElsLevel.INFO` | Значимое событие. |
| `debug` | `ElsLevel.DEBUG` | Диагностические детали. |

## Значения source

| Wire-значение | Enum | Описание |
|---------------|------|----------|
| `server` | `ElsSource.SERVER` | Backend / серверная сторона. |
| `client` | `ElsSource.CLIENT` | Frontend / браузер / мобильный клиент. |

## Нормализация окружения

ELS приводит `deploymentEnv` к каноническому виду:

| Что отправлено | Сохраняется как |
|----------------|----------------|
| `dev`, `development`, `test` | `DEV` |
| `staging`, `stage`, `stg` | `STAGING` |
| `prod`, `production` | `PRODUCTION` |
| прочее | в верхний регистр |

## Поля, генерируемые сервером

Эти поля считаются на сервере; SDK их не задаёт:

| Поле | Описание |
|------|----------|
| `traceId` | Уникальный идентификатор записи. |
| `browser` | Распарсенный браузер из `userAgent`. |
| `urlPath` | Нормализованный path (UUID / числовые id заменяются). |
| `errorCategory` | Категория по `message`. |
| `fingerprint` | Хэш `message` + первый фрейм стека + `source`. |
| `ip` | IP клиента. |

## Ключи user-контекста в meta

Когда выставлен `client.setUser(...)`, SDK добавляет в `meta` каждой последующей записи:

| Ключ meta | Источник |
|-----------|----------|
| `user.id` | `UserContext.id()` |
| `user.email` | `UserContext.email()` |
| `user.name` | `UserContext.name()` |
| `user.<k>` | Каждый ключ `UserContext.extra` |
