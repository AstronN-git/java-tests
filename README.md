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

## Регистрация и вход

- `POST /api/v1/auth/register` принимает `login` и `password`. Успешная регистрация возвращает `201`, занятый логин — `409`.
- `POST /api/v1/auth/login` принимает те же поля и возвращает `accessToken` и `expiresIn`. JWT действует один час.
- `GET /api/v1/auth/me` принимает `Authorization: Bearer <accessToken>` и возвращает логин.

Логин учитывает регистр. Flyway создаёт таблицу `app_users`, Hibernate проставляет `createdAt` и `updatedAt`, а пароль хранится как BCrypt-хеш. Next.js хранит токен в cookie с флагом `HttpOnly`.

По умолчанию Spring генерирует ключ JWT при старте. Чтобы вход сохранялся после перезапуска, задай `JWT_SECRET` в окружении или в локальном `.env`. Ключ — Base64 от случайных 32 байт или больше, например результат `openssl rand -base64 32`. При доступе через HTTPS в Compose задай `AUTH_COOKIE_SECURE=true`.
