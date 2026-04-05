# whisper-batch-review-service

Готовый multi-module проект на Spring Boot 3 в стиле вашего примера:

- `API` — DTO и контракт сервиса;
- `Client` — HTTP-клиент публичного API;
- `Impl` — контроллеры, in-memory store, интеграции с faster-whisper и Ollama, WebSocket и UI;
- `Boot` — приложение, `application.yml`, fat-jar и runtime bundle task;
- `Transport-Common` — endpoint constants.

## Что делает сервис

1. Пользователь открывает веб-морду.
2. Наверху UI показывается IP клиента — это и есть идентификатор его сессии.
3. Пользователь указывает путь к каталогу с WAV-файлами, размер whisper-модели и LLM preset (`OLLAMA` или `QWEN3`).
4. Сервис по очереди обходит все WAV-файлы в каталоге.
5. Для каждого файла:
   - отправляет запрос в faster-whisper backend по path или upload;
   - достаёт текст транскрибации либо читает `.txt` по пути из ответа;
   - отправляет транскрибацию в Ollama и получает score 0..100;
   - отправляет второй prompt на обзор тем разговора;
   - отправляет третий prompt на перевод на русский;
   - пишет два итоговых txt-файла;
   - показывает прогресс в UI через WebSocket.
6. После завершения формируются download-ссылки, manifest и ZIP с результатами.

## Что было дополнительно исправлено

- whisper запросы приведены к вашему реальному контракту: `path` + вложенный `parameters`, а для upload — multipart `file` и JSON part `request`;
- batch-сервис стал пробрасывать `X-Request-ID` в whisper backend и умеет адресно отменять активную whisper-задачу;
- исправлена упаковка артефактов: manifest теперь попадает в итоговый ZIP;
- добавлены безопасная отмена job, внутренний snapshot и системные метрики;
- WebSocket теперь не требует `clientId` в query string — клиент определяется по IP/headers;
- live-обновления больше не тащат тяжёлые job-объекты: WebSocket шлёт лёгкий summary, а детальные данные страница догружает через REST;
- для длинных whisper / LLM стадий добавлен heartbeat, чтобы UI не зависал визуально на больших файлах;
- batch умеет переживать часть ложных 500 от whisper backend, если внутренняя задача фактически завершилась и уже отдала `outputFilePath`;
- ошибки whisper/Ollama теперь поднимаются в UI и manifest в более читаемом виде, без сырого JSON-обёртывания от `RestTemplate`;
- итоговые txt теперь начинаются с числа интересности, например `29_... - 1. Обзорно о чем говорили.txt`;
- добавлен keyword override: если рядом с YAML лежит `interest-keywords.json` и найдено ключевое слово в транскрибации или LLM-выходе, score автоматически становится `100/100`.

## Сборка

```bash
./gradlew clean :Boot:runtimeZip
```

Что получится:

- fat-jar: `Boot/build/libs/whisper-batch-review-service.jar`
- runtime dir: `Boot/build/runtime/`
- zip с jar + yaml + json: `Boot/build/distributions/whisper-batch-review-service-runtime.zip`

## Запуск

```bash
cd Boot/build/runtime
java -jar whisper-batch-review-service.jar --spring.config.location=./application.yml
```

## URL

- UI: `http://localhost:8080/`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- WebSocket progress: `ws://localhost:8080/ws/progress`

## Публичные endpoint'ы

- `GET /api/v1/client-info`
- `POST /api/v1/jobs`
- `GET /api/v1/jobs`
- `GET /api/v1/jobs/{jobId}`
- `POST /api/v1/jobs/{jobId}/cancel`
- `GET /api/v1/jobs/{jobId}/artifacts/{artifactId}`

## Внутренние endpoint'ы для observability

- `GET /api/internal/v1/snapshot`
- `GET /api/internal/v1/jobs`
- `POST /api/internal/v1/jobs/{jobId}/cancel`

## Важные YAML настройки

В `conversation-analysis.*` можно менять:

- URL faster-whisper backend;
- URL Ollama;
- whisper input mode: `PATH` или `UPLOAD`;
- вложенную структуру whisper request (`parameters`, field names, default beam size, default temperature, additional arguments);
- JSON pointers, по которым искать текст/путь в ответе whisper backend;
- path mappings для случаев, когда whisper возвращает путь контейнера, а читать нужно через другой mount;
- prompt'ы для score / summary / translation;
- модель по умолчанию для `OLLAMA` preset и отдельно для `QWEN3`.

## Результаты

По умолчанию результаты складываются в:

```text
<исходный_каталог>/_conversation_analysis/<jobId>/...
```

Для каждого WAV создаются минимум два файла:

1. `<score>_... - 1. Обзорно о чем говорили.txt`
2. `<score>_... - 2. Перевод транскрибации на русский.txt`

Дополнительно:

- `job-manifest.json`
- `job-<jobId>-results.zip`
