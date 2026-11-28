# AI Research Assistant

Chat with your own PDF documents and get answers with page citations. Built with Java 21, Spring Boot 4, Spring AI, PostgreSQL with pgvector and Kafka.

The project is under construction. The backend foundation is in place; authentication, uploads, search, chat and agents are still to come.

## Requirements

- JDK 21
- Maven 3.9
- A Neon PostgreSQL database
- Docker, running, for tests only

## Configuration

Copy `.env.example` to `.env` and fill in your values. `.env` is ignored by Git.

```powershell
Copy-Item .env.example .env
```

Set the database values from your Neon project. `DATABASE_URL` uses the pooled host, `DATABASE_MIGRATION_URL` the direct host. Use a development branch, not production.

## Run

Start the backend:

```powershell
mvn -f backend/pom.xml spring-boot:run
```

| URL | Shows |
|---|---|
| http://localhost:8080/swagger-ui.html | API documentation |
| http://localhost:8080/actuator/health | Health |

## Test

Tests start a temporary PostgreSQL container and never touch the database in `.env`.

```powershell
mvn -f backend/pom.xml verify
```

## Layout

| Path | Contains |
|---|---|
| `backend/` | Spring Boot application |
| `.github/workflows/` | Continuous integration |
