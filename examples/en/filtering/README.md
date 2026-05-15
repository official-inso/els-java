# Filtering example (EN)

Demonstrates combined `MinLevel`, `SampleRate`, sync `BeforeSend`
(email masking) and async `BeforeSendAsync` (block tenants). Critical-level
entries always pass.

```bash
export ELS_API_KEY=your-api-key
./gradlew :example-en-filtering:run
```
