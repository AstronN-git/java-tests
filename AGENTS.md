# Работа с репозиторием

Для создания тестов через MCP открой [инструкцию для агента](frontend/src/app/AGENTS/AGENTS.md). Сайт отдаёт этот файл по пути `/AGENTS`.

## Структура

- Бэкенд использует Java 21, Spring Boot, Hibernate и PostgreSQL. В `ru.hse.testservice` группируй классы сначала по типу — `configuration`, `controller`, `service`, `repository`, `entity`, `mcp`. В крупных пакетах выделяй подпакеты по предметной области.
- В `backend/src/test/java` применяй тот же принцип. Например, HTTP-тесты авторизации лежат в `controller.auth`, а сквозные сценарии с PostgreSQL — в `integration`.
- Общая логика REST и MCP живёт в сервисах. В REST определяй автора по проверенному JWT, в MCP — по владельцу активного API-ключа. При выдаче теста участнику скрывай правильные ответы.
- Изменения схемы БД оформляй новой миграцией в `backend/src/main/resources/db/migration`. Для полей времени создания и обновления используй `BaseEntity`.
- Контракт REST меняй в [api/openapi.yaml](api/openapi.yaml). Java-интерфейсы и модели, а также клиент TypeScript генерируются при сборке.
- Фронтенд использует Next.js App Router и Tailwind. Сохраняй простую вёрстку и существующий стиль форм.

## Проверки и ревью

Запускай `./gradlew :backend:test` из корня. Для интеграционных тестов нужен Docker. Перед сборкой фронтенда выполни `./gradlew :backend:generateFrontendApi`, затем в `frontend` запусти `npm install` и `npm run build`.

Перед коммитом покажи краткое резюме изменений и результаты проверок. Дождись просьбы закоммитить и используй настроенного автора Git.
