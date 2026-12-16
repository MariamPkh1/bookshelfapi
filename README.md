# Bookshelf API

A library management backend built with Spring Boot and PostgreSQL. It manages books, categories, tags and loans, supports cover image uploads, and includes a simple web page to use it.

## Requirements

- Java 17+
- PostgreSQL

## Setup

Create the database in PostgreSQL:

```sql
CREATE USER bookshelf_user WITH PASSWORD 'password123';
CREATE DATABASE bookshelf_db OWNER bookshelf_user;
```

## Run

```powershell
.\mvnw.cmd spring-boot:run
```

(On macOS/Linux: `./mvnw spring-boot:run`)

The **dev** profile is active by default (`spring.profiles.active=dev`): SQL logging on, `ddl-auto=update`.

To run with the **prod** profile:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=prod"
```

Then open:

- Web page: http://localhost:8080
- API docs (Swagger): http://localhost:8080/swagger-ui/index.html
- Library config (profiles + properties): http://localhost:8080/api/library

Anyone can browse the catalog. Staff sign-in (stored in PostgreSQL table `app_users`, password hashed with BCrypt):

- Username: `staff`
- Password: `staffpass123`

Sample catalog data is added automatically on the first start. The staff account is created on startup if it is missing.

## Configuration

Shared settings live in `application.properties`. Profile-specific overrides:

| File | When | Notable settings |
|------|------|------------------|
| `application-dev.properties` | default local run | `ddl-auto=update`, SQL logging |
| `application-prod.properties` | `--spring.profiles.active=prod` | `ddl-auto=validate`, quieter logs, env-based secrets |

Custom settings are bound with `@ConfigurationProperties`:

- `app.library.*` → `LibraryProperties` (name, default loan days)
- `app.security.*` → `SecurityProperties` (used once to seed the staff row in `app_users`)

Authentication uses `DatabaseUserDetailsService` (implements `UserDetailsService`) so logins are checked against the database, not an in-memory user list.
