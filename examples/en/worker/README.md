# Worker example (EN)

Standalone long-running JVM worker. Captures every scheduled-job failure
into ELS; Ctrl+C triggers graceful shutdown and drains the queue.

```bash
export ELS_API_KEY=your-api-key
./gradlew :example-en-worker:run
```
