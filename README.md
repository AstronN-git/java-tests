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
- `POST /api/v1/auth/login` принимает те же поля и возвращает JWT для доступа и JWT для обновления. Сроки в секундах указаны в `expiresIn` и `refreshExpiresIn`.
- `POST /api/v1/auth/refresh` принимает `refreshToken` и возвращает новый `accessToken`.
- `GET /api/v1/auth/me` принимает `Authorization: Bearer <accessToken>` и возвращает логин.

Логин учитывает регистр. Flyway создаёт таблицу `app_users`, Hibernate проставляет `createdAt` и `updatedAt`, а пароль хранится как BCrypt-хеш.

Next.js хранит оба JWT в `HttpOnly` cookie. JWT доступа действует до часа, JWT обновления — семь дней с момента входа. Если до истечения JWT доступа осталось 30 секунд или меньше, Next.js обновляет его при следующем запросе. Выход удаляет оба токена из браузера. Скопированный токен остаётся действительным до истечения своего срока.

По умолчанию Spring генерирует ключ JWT при старте. Чтобы вход сохранялся после перезапуска, задай `JWT_SECRET` в окружении или в локальном `.env`. Ключ — Base64 от случайных 32 байт или больше, например результат `openssl rand -base64 32`. При доступе через HTTPS в Compose задай `AUTH_COOKIE_SECURE=true`.

## Создание теста

После входа кнопка «Создать тест» открывает форму на `/tests/new`. Тест сохраняется автору через `POST /api/v1/tests`. Вопросы хранятся в PostgreSQL в одном поле `jsonb`. В каждом вопросе есть `statement`, массив `options` и номер правильного варианта `correctAnswer` с единицы.

Кнопка «Мои тесты» открывает список тестов автора на `/tests`. Из списка можно открыть тест с ответами, отредактировать его или удалить после подтверждения. API возвращает `404` для отсутствующего теста и для теста другого автора.

## Тесты бэкенда

```sh
./gradlew :backend:test
```

Тесты запускают Spring MVC и фильтры Spring Security через MockMvc. Репозитории и JDBC-запрос проверки состояния подменяются моками, поэтому для запуска достаточно JDK 21.
