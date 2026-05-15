# Worker пример (RU)

Долгоживущий JVM worker. Каждый сбой scheduled-задачи захватывается в ELS;
Ctrl+C — корректное завершение с дренированием очереди.

```bash
export ELS_API_KEY=ваш-api-ключ
./gradlew :example-ru-worker:run
```
