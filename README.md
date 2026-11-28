# AI Research Assistant

Chat with your own PDF documents and get answers with page citations. Built with Java 21, Spring Boot 4, Spring AI, PostgreSQL with pgvector and Kafka.

The project is under construction. The backend foundation is in place; authentication, uploads, search, chat and agents are still to come.

## Requirements

- JDK 21
- Maven 3.9
- Docker, running

## Configuration

Copy `.env.example` to `.env` and fill in your values. `.env` is ignored by Git.

```powershell
Copy-Item .env.example .env
```

## Run

Start the database:

```powershell
docker compose -f deploy/compose.yaml up -d --wait
```

Start the backend:

```powershell
mvn -f backend/pom.xml spring-boot:run
```

| URL | Shows |
|---|---|
| http://localhost:8080/swagger-ui.html | API documentation |
| http://localhost:8080/actuator/health | Health |

## Test

```powershell
mvn -f backend/pom.xml verify
```

## Layout

| Path | Contains |
|---|---|
| `backend/` | Spring Boot application |
| `deploy/` | Local infrastructure |
| `.github/workflows/` | Continuous integration |
