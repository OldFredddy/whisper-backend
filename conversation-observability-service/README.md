# conversation-observability-service

Отдельный Spring Boot 3 микросервис для общей панели наблюдаемости над:

- `whisper-batch-review-service`
- `whisper-faster-backend`

## Что показывает

- количество активных web sessions в batch-сервисе;
- количество известных клиентов/IP;
- сколько batch job'ов и whisper task'ов есть всего и сколько сейчас активны;
- сколько файлов обработано и сколько txt уже сохранено;
- CPU / heap по обоим upstream-сервисам и локально у самой observability-панели;
- списки batch job'ов и whisper task'ов с кнопками остановки;
- фактическую собранную команду запуска whisper, device / compute_type и хвост stdout/stderr для диагностики.

## Что умеет

- агрегировать snapshot из двух сервисов;
- показывать приятный HTML/CSS/JS dashboard;
- проксировать cancel-команды:
  - batch job cancel;
  - whisper task cancel.

## Сборка

```bash
./gradlew clean :Boot:runtimeZip
```

## Запуск

```bash
cd Boot/build/runtime
java -jar conversation-observability-service.jar --spring.config.location=./application.yml
```

## URL

- UI: `http://localhost:8090/`
- Swagger UI: `http://localhost:8090/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8090/v3/api-docs`

## Endpoint'ы

- `GET /api/v1/dashboard/snapshot`
- `POST /api/v1/dashboard/batch/jobs/{jobId}/cancel`
- `POST /api/v1/dashboard/whisper/tasks/{taskId}/cancel`

## Конфиг upstream-сервисов

```yaml
observability:
  batch:
    base-url: http://localhost:8080
    snapshot-path: /api/internal/v1/snapshot
    cancel-path-template: /api/internal/v1/jobs/{jobId}/cancel
  whisper:
    base-url: http://localhost:8020
    snapshot-path: /api/internal/v1/snapshot
    cancel-path-template: /api/internal/v1/tasks/{taskId}/cancel
```
