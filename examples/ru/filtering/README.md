# Filtering пример (RU)

Комбинирует `MinLevel`, `SampleRate`, синхронный `BeforeSend`
(маскирует email) и асинхронный `BeforeSendAsync` (отбрасывает
заблокированных tenant'ов). Critical всегда проходит.

```bash
export ELS_API_KEY=ваш-api-ключ
./gradlew :example-ru-filtering:run
```
