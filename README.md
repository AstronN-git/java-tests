# Сервис для проведения тестов

Заготовка для проекта по [заданию курса](https://gitverse.ru/kataus/hse_samples/wiki/WIKIHS_SMPLS-3).

## Запуск

```sh
docker compose up --build
```

- Фронтенд Next.js доступен на http://localhost:3000.
- API Spring Boot доступен на http://localhost:8080. Проверка связи с PostgreSQL — `curl -fsS http://localhost:8080/api/v1/status`.
- PostgreSQL хранит данные в томе `postgres-data` и доступен в сети Compose.

Для разработки фронтенда с горячей перезагрузкой понадобятся JDK 21 и Node.js 22.

```sh
docker compose up -d --build backend
./gradlew :backend:generateFrontendApi
cd frontend
npm install
npm run dev
```

## Контракт API

[api/openapi.yaml](api/openapi.yaml) — общий контракт. Gradle запускает OpenAPI Generator при сборке бэкенда и создаёт интерфейсы Spring и модели в `backend/build/generated/openapi`. Задача `:backend:generateFrontendApi` создаёт клиент TypeScript в `frontend/src/generated`. Образ фронтенда получает этот клиент при сборке.

Spring Security пропускает запрос к эндпоинту состояния без токена. Для проверки входящих JWT можно задать `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI` в окружении Spring. Выпуск токенов, аккаунты и логика тестирования относятся к следующим этапам проекта.
