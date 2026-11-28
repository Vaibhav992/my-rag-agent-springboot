# AI Research Assistant

Chat with your own PDF documents and get answers with page citations. Built with Java 21, Spring Boot 4, Spring AI, PostgreSQL with pgvector and Kafka.

The project is under construction.

| Ready | Still to come |
|---|---|
| Accounts, email verification, JWT sessions, Google and GitHub sign-in | Compare and study agents |
| Roles, rate limiting, audit log, workspaces | Admin reports |
| Encrypted user API keys, credits and spending limits | Frontend |
| Chunked PDF uploads and background indexing with live progress | Kubernetes and deployment |
| Notifications in the app and by email | |
| Search, chat with page citations, confidence check, answer review | |
| Research agent | |
| Credit purchases with Stripe | |

## Requirements

- JDK 21
- Maven 3.9
- Docker
- A Neon PostgreSQL database

## Configuration

Copy `.env.example` to `.env`. `.env` is ignored by Git.

```powershell
Copy-Item .env.example .env
```

| Variable | Value |
|---|---|
| `DATABASE_URL` | Neon pooled host |
| `DATABASE_MIGRATION_URL` | Neon direct host |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | From Neon |
| `JWT_SECRET` | 32 random bytes, Base64 |
| `KEY_ENCRYPTION_MASTER_KEY` | 32 random bytes, Base64. Encrypts stored API keys; never lose it |
| `ADMIN_EMAILS` | Comma-separated administrator emails |
| `GOOGLE_*`, `GITHUB_*` | Optional, enables that sign-in |
| `EMAIL_PROVIDER`, `RESEND_API_KEY` | `resend` and your key, or `smtp` to use the local mail catcher |
| `DEEPSEEK_API_KEY`, `COHERE_API_KEY` | Platform keys for answers and embeddings |
| `STORAGE_*` | S3-compatible object storage: endpoint, region, bucket and credentials |
| `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET` | Optional, enables credit purchases. Use test keys |

Generate a secret:

```powershell
$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

Use a Neon development branch. Starting the application applies database migrations to whatever `.env` points to.

## Run

Start Kafka, Redis and a mail catcher:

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
| http://localhost:8025 | Emails, when `EMAIL_PROVIDER=smtp` |

## Test

Tests start temporary containers and never touch the services in `.env`.

```powershell
mvn -f backend/pom.xml verify
```

## Layout

| Path | Contains |
|---|---|
| `backend/` | Spring Boot application |
| `deploy/` | Local infrastructure |
| `.github/workflows/` | Continuous integration |
