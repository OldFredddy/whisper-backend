# whisper-faster-backend

Spring Boot 3 backend-обёртка над `whisper-faster.exe`.

Структура проекта:

- `API` — request/response модели и исключения;
- `Client` — клиентская библиотека для публичных endpoint'ов;
- `Impl` — контроллеры, запуск `ProcessBuilder`, workspace/output storage и internal task registry;
- `Boot` — приложение, `application.yml`, fat-jar и runtime bundle task;
- `Transport-Common` — endpoint constants.

## Что было доработано

- добавлен `taskId` в `TranscriptionResponse`;
- `X-Request-ID` теперь используется как id задачи, поэтому batch-сервис может адресно отменять текущий whisper-вызов;
- поддержана отмена через internal endpoint с остановкой `Process`;
- добавлены внутренние snapshot/task endpoint'ы для observability;
- исправлен сценарий с автоопределением языка: `language=auto/detect/null` не ломает backend и не отправляется в CLI как `--language=auto`;
- `device` больше не зашит как `gpu`: теперь это YAML-настройка с нормализацией legacy значения `gpu -> cuda`;
- в internal task snapshot теперь видны `commandLine`, `effectiveDevice`, `computeType`, `exitCode` и хвост process output;
- backend стал устойчивее к ложным 500 после успешного завершения `whisper-faster.exe`: сбор stdout теперь best-effort и не валит задачу сам по себе;
- итоговый `.txt` ищется не только в одном каталоге, а по workspace более гибко, с приоритетом по имени исходного файла;
- сохранённые output txt теперь сохраняют читабельные Unicode-имена файлов, а не превращают всё в подчёркивания;
- проект переведён на `mavenCentral()` и fat-jar runtime bundle.

## Сборка

```bash
./gradlew clean :Boot:runtimeZip
```

## Запуск

```bash
cd Boot/build/runtime
java -jar whisper-faster-backend.jar --spring.config.location=./application.yml
```

## URL

- Swagger UI: `http://localhost:8020/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8020/v3/api-docs`
- Health: `http://localhost:8020/api/v1/whisper/health`

## Публичные endpoint'ы

- `POST /api/v1/whisper/transcribe/path`
- `POST /api/v1/whisper/transcribe/upload`

## Внутренние endpoint'ы для observability и batch cancel

- `GET /api/internal/v1/snapshot`
- `GET /api/internal/v1/tasks`
- `GET /api/internal/v1/tasks/{taskId}`
- `POST /api/internal/v1/tasks/{taskId}/cancel`

## Важные YAML настройки

```yaml
whisper:
  executable-path: C:/projects/s2t_gui/target/whisper/whisper-faster.exe
  output-root-dir: C:/whisper_workdir/output
  workspace-root-dir: C:/whisper_workdir/work
  device: cuda
  compute-type: auto
  output-format: txt
  parallelism: 1
  timeout-minutes: 240
  request-id-header-name: X-Request-ID
  task-history-limit: 5000
  cancel-destroy-grace-seconds: 3
```

## Примечание

Если batch-сервис пробрасывает `X-Request-ID`, одинаковый id будет виден и в internal whisper snapshot, и в логике отмены. Это упрощает связку между двумя микросервисами.
