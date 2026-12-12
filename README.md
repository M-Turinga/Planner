# Planner

Planner — веб-приложение на базе [Jmix](https://www.jmix.io) для планирования задач и лабораторных работ.

## Возможности

- карточки задач, категорий и лабораторных работ;
- планирование задач по дням;
- статусы, дедлайны и отслеживание выполнения;
- лабораторные таблицы с динамическими полями и шаблонами;
- аналитика задач и лабораторных работ текущего пользователя;
- PostgreSQL через Docker Compose;
- встроенная HSQLDB для локальной разработки;
- REST API и документация Swagger.

## Требования

- Java 21;
- Docker Desktop — для запуска PostgreSQL и production-версии.

## Локальный запуск

Для запуска приложения со встроенной HSQLDB выполните в корне проекта:

```powershell
.\gradlew.bat bootRun
```

Приложение будет доступно по адресу <http://localhost:8080>.

Данные локальной базы хранятся в `.jmix/hsqldb`.

### Данные для входа

- Логин: `admin`
- Пароль: `admin`


Обычный пользователь:
- Логин: `admin`
- Пароль: `admin`


## Docker

Сначала соберите production JAR:

```powershell
.\gradlew.bat bootJar -PvaadinProduction=true
```

Затем запустите приложение и PostgreSQL:

```powershell
docker compose up --build
```

Приложение будет доступно по адресу <http://localhost:8080>.

PostgreSQL хранится в Docker volume `planner-postgres-data`.

Остановить контейнеры без удаления данных:

```powershell
docker compose down
```

Если порт `8080` занят, используйте другой порт:

```powershell
$env:APP_PORT=8081
docker compose up --build
```

После этого приложение будет доступно по адресу <http://localhost:8081>.

## REST API и Swagger

Документация API:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

REST API доступен по адресу `/api/v1` и использует HTTP Basic Authentication с теми же данными пользователей, что и веб-приложение.

Доступны операции с:

- задачами;
- категориями;
- расписанием на день;
- лабораторными таблицами;
- лабораторными работами.

К сожалению, Jmix использует свои методы, поэтому методы REST представлены такими, какими могли бы быть в теории на сайте.



## Разработка

Проект можно открыть в IntelliJ IDEA с установленной поддержкой Jmix.

Полезные ссылки:

- [Документация Jmix](https://docs.jmix.io)
- [Примеры приложений Jmix](https://www.jmix.io/live-demo)
