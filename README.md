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

## Logging

Logging uses Spring Boot's built-in Logback, configured in `logback-spring.xml`:

| Appender | Output | Rolling policy |
|----------|--------|----------------|
| `CONSOLE` | terminal | none |
| `FILE` | `logs/bookshelf.log` | daily and at 10 MB, 14 days, 100 MB total |
| `ERROR_FILE` | `logs/bookshelf-error.log` (ERROR only) | daily and at 5 MB, 30 days, 50 MB total |

The **dev** profile logs the application at `DEBUG`; **prod** logs it at `INFO`. Each line carries a request ID, also returned in the `X-Request-Id` header, and the staff username. CRUD changes, sign-in attempts and errors are logged. Passwords, the `Authorization` header and request bodies are never logged, and borrower emails are masked.

## Languages

Validation messages, error responses and status messages are available in Georgian and English.

- `?lang=ka` or `?lang=en` chooses the language.
- Without `lang`, the `Accept-Language` header is used.
- If neither is given, or the language is not supported, Georgian is used.
- The chosen language is returned in the `Content-Language` header.

Messages live in `messages.properties` (Georgian, the default and fallback), `messages_ka.properties` and `messages_en.properties`.

```powershell
curl.exe "http://localhost:8080/api/books/999999?lang=en"
curl.exe -H "Accept-Language: en" "http://localhost:8080/api/books/999999"
```

Deletes return a translated `message` body. Creates and updates return the translated status in the `X-Status-Message` header, percent-encoded UTF-8. The web page has a Georgian/English switcher and starts in Georgian.

## Tests

```powershell
.\mvnw.cmd test
```
