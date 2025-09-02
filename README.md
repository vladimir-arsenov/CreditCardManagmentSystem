# Система управления банковскими картами

REST API для управления пользователями и банковскими картами.

---

## Запуск

1. Склонировать проект:
   git clone https://github.com/vladimir-arsenov/CreditCardManagmentSystem.git
   cd CreditCardManagementSystem

2. Создать файл `.env` в корне проекта:
   POSTGRES_DB=bankdb
   POSTGRES_USER=bankuser
   POSTGRES_PASSWORD=bankpass
   POSTGRES_PORT=5432
   EVENT_SERVICE_PORT=8080

3. Запуск в Docker:
   docker compose up --build

   Будут подняты два контейнера:
    - postgres — PostgreSQL 15 с volume `bank_data`
    - app — Spring Boot сервис (собирается из Dockerfile)

4. Проверка:
   API: http://localhost:8080/api/v1  
   Swagger UI: http://localhost:8080/swagger-ui.html  
   OpenAPI JSON: http://localhost:8080/v3/api-docs
5. Остановить контейнеры:  
   docker compose down  
   Удалить данные Postgres:  
   docker volume rm bank_data

---

## Доступ

Пользователь ADMIN (создаётся миграциями Liquibase):
- phone: 1010
- password: password

Пользователь USER:
Создаётся через API `POST /api/v1/users` (только админ).

---

## Тесты

Unit-тесты:
./mvnw test

---

## Возможности

ADMIN:
- CRUD для пользователей
- Создание / блокировка / активация / удаление карт
- Просмотр всех карт

USER:
- Просмотр своих карт (с пагинацией)
- Запрос блокировки карты
- Переводы между картами
- Просмотр баланса

---

## Технологии
- Java 17
- Spring Boot 3
- Spring Security + JWT
- Spring Data JPA
- PostgreSQL 15
- Liquibase
- Docker / Docker Compose
- Swagger (springdoc-openapi)
- JUnit 5, Mockito, Testcontainers

---