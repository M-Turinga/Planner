# Planner

This is a web application based on the [Jmix](https://www.jmix.io) framework.

Planner helps organize personal tasks and laboratory works in one place. It
includes:

- card-based task, category, schedule, and laboratory-work screens;
- daily planning with date navigation, filters, and task lookup;
- task statuses, deadlines, completion tracking, and colored status indicators;
- laboratory tables with dynamic checkbox fields and reusable templates;
- analytics for the current user's tasks and laboratory works;
- PostgreSQL support through Docker Compose and embedded HSQLDB for development.

## Getting Started

The newly created project requires Java 17 or 21 and uses the embedded HSQL database.

Use the following resources to learn more about Jmix:
* [Jmix Documentation](https://docs.jmix.io)
* [Online Demo Applications](https://www.jmix.io/live-demo)
* [Jmix AI Assistant](https://ai-assistant.jmix.io) (also available in the **Jmix AI** tool window of IntelliJ IDEA)

## Development

- [Setup](https://docs.jmix.io/jmix/setup.html) your development environment.
- [Open](https://docs.jmix.io/jmix/studio/project.html#opening-existing-project) the project in the IDE.
- If you want to use AI agents to develop the application, check out the [Jmix AI Agent Guidelines](https://github.com/jmix-framework/jmix-agent-guidelines) repository.

## Running

To start the application, use the **Planner Jmix Application** run configuration in your IDE, or run the following command in the project root directory:

```bash
./gradlew bootRun
```

The application will be available at <http://localhost:8080>.

The default user credentials are:
* Login: `admin`
* Password: `admin`

The application keeps tasks and laboratory works separate. Laboratory tables
can contain any number of checkbox fields, and templates can be applied when
creating new tables. Analytics is available in separate `Tasks` and
`Laboratory works` tabs and is calculated only for the current user.

## Docker

The project includes a `Dockerfile` and a `docker-compose.yml` for running the
application with PostgreSQL.

First build the application JAR:

```powershell
.\gradlew.bat bootJar -PvaadinProduction=true
```

Then start the application and database:

```bash
docker compose up --build
```

The application will be available at <http://localhost:8080>.

The REST API documentation is available at:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

The API is available under `/api/v1` and uses HTTP Basic authentication with
the same Planner user credentials. It provides endpoints for tasks, categories,
daily schedules, laboratory tables, and laboratory works.

If port `8080` is already occupied, use another host port:

```powershell
$env:APP_PORT=8081
docker compose up --build
```

The application will then be available at <http://localhost:8081>.

PostgreSQL data is stored in the `planner-postgres-data` Docker volume.
To stop the containers without deleting data, use:

```bash
docker compose down
```
