# QuizArena

QuizArena is a server-rendered online quiz competition platform built with Java 17, Spring Boot, Thymeleaf, Spring Security, JPA, MySQL, and Flyway. It supports administrator-managed quizzes and participant attempts with server-side scoring.


## Screenshots

### Admin Dashboard

![QuizArena Admin Dashboard](screenshots/ADMIN_PAGE.png)

### Backend Code Structure

![QuizArena Backend Code](screenshots/Backend_Code.png)

### User Dashboard

![QuizArena User Dashboard](screenshots/User_Page.png)

## Implemented features

- Session-based authentication with BCrypt password hashing, CSRF protection, role-based ADMIN and USER access, and public USER registration.
- Environment-based, idempotent initial administrator provisioning with credential validation.
- ADMIN workflows for creating and editing draft quizzes, managing questions and four answer choices, publishing/unpublishing/closing quizzes, managing participant account availability, and reviewing/filtering results.
- Asia/Kolkata quiz availability input and display, with UTC `Instant` persistence/comparison and a consistent opening-inclusive, closing-exclusive window.
- USER quiz browsing, one attempt per quiz, saved answers, server-enforced deadlines and scoring, attempt history, results, and leaderboards.
- Site-wide light/dark mode toggle with the preference saved in the browser.
- Flyway-managed MySQL schema with Hibernate schema validation; database cleaning is disabled.

## Project structure

```text
src/main/java/com/quizarena/
  config/       Application, security, database, and scheduling configuration
  controller/   Spring MVC web controllers and scheduled expiry processing
  dto/          Validated request and view models
  model/         JPA entities and domain enums
  repository/    Spring Data JPA repositories
  security/      Spring Security user identity integration
  service/       Service contracts and implementations
src/main/resources/
  db/migration/ Versioned Flyway schema migration
  templates/    Thymeleaf pages
  static/       CSS and other static assets
src/test/java/   Unit, MVC/security, and repository tests
```

## Architecture

The application uses Spring MVC controllers, request/view DTOs, service interfaces and implementations, Spring Data JPA repositories, and domain models under `com.quizarena`. Authentication uses Spring Security sessions and BCrypt. Flyway owns schema creation; Hibernate validates the migrated schema and does not create or update tables.

## Prerequisites

- JDK 17
- Maven 3.9.16 (or the included wrapper, configured for Maven 3.9.10)
- MySQL 8.0.16+ (the migration uses enforced check constraints) and an independently created `quizarena_db` schema

The application does not create or reset databases.

## Configuration

Copy `.env.example` to a local ignored `.env` file and replace its placeholders, or set the variables in your shell. Spring Boot loads the optional `.env` file from the project working directory; shell environment variables take precedence.

Required database variables:

- `DB_URL` must explicitly use `quizarena_db`, for example `jdbc:mysql://localhost:3306/quizarena_db`
- `DB_USERNAME`
- `DB_PASSWORD`

Optional variables:

- `ADMIN_USERNAME`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD`: leave all three blank to skip provisioning, or supply all three together. The initializer validates the username and email, requires at least 12 password characters and no more than 72 UTF-8 bytes, stores a BCrypt hash, and only creates the account when the username does not already exist. Existing administrator credentials are never overwritten.
- `PORT`: application port; defaults to `8083`.
- `THYMELEAF_CACHE`: template cache setting; defaults to `true`.
- `SESSION_COOKIE_SECURE`: set to `true` when the application is served over HTTPS; defaults to `false` for local HTTP.

The checked-in `.env.example` contains placeholders only. Do not commit real credentials. Use a least-privilege MySQL account limited to `quizarena_db`.

## Database setup

Create `quizarena_db` and its dedicated application account yourself using an administrative MySQL client. Do not grant the QuizArena app account permissions over other schemas. On first application startup, Flyway applies the versioned schema migration only to the explicitly configured `DB_URL`. No migration is run by unit tests.

## Run

First create the dedicated `quizarena_db` schema and a least-privilege application account in the QuizArena MySQL instance. Then create and edit the ignored local configuration file (replace every placeholder locally; do not commit credentials):

```bat
copy .env.example .env
notepad .env
mvnw.cmd spring-boot:run
```

The default local URL is `http://localhost:8083`. For HTTPS deployments, set `SESSION_COOKIE_SECURE=true`; keep database/admin secrets in the deployment secret store. On first startup Flyway applies the QuizArena migration to `quizarena_db`. 

## Tests

```bat
mvnw.cmd clean test
mvnw.cmd clean package
```

Tests use unit mocks, MockMvc security and rendered-template checks, and an isolated in-memory H2 repository test. They do not connect to MySQL or run the production Flyway migration. MySQL installation/version and production-schema compatibility must be verified separately against the independent QuizArena database.

## Roles

- `USER`: browse quizzes, participate, review own results, and read leaderboards.
- `ADMIN`: manage quiz content, manage participant account availability, and search participant results with average-score reporting.

Public registration creates only `USER` accounts. Administrator creation is controlled by the environment-based seed configuration.

## Quiz and account behavior

- Participants can edit their display name and email from their profile; usernames remain fixed.
- Administrators enter and view quiz availability in `Asia/Kolkata`; the application converts those values to UTC `Instant`s for persistence and comparisons. A quiz is available from its opening instant (inclusive) until its closing instant (exclusive).
- A quiz moves from `DRAFT` to `PUBLISHED`, then may be unpublished only before any attempt starts or closed. Closing a quiz finalizes its active attempts.
- Quizzes with attempts cannot be edited or deleted. Question and option changes are locked after publication and require returning an eligible quiz to draft.
- Attempts are finalized by the server at the deadline, including when a participant closes the browser. Results are calculated on the server and are visible only after submission/expiry.
- Administrators can search or disable/enable USER accounts and filter results by quiz, participant, and status.

## Current limitations and future improvements

- The application currently provides server-rendered pages; it does not expose a documented public REST API or provide a separate SPA/mobile client.
- Password reset, email verification/notifications, and account self-service recovery are not implemented.
- The test suite validates behavior with unit, MockMvc, and H2 tests; it does not provide a repeatable automated browser suite or CI deployment pipeline.
- Production hosting, operational monitoring/alerting, and backup/restore procedures must be supplied by the deployment environment.

## Security notes

Passwords are stored as BCrypt hashes. CSRF protection is enabled for form posts. Quiz answers and scores are validated and evaluated by backend services. Correct answers are not part of pre-submission views. Detailed results are restricted to their owner and administrators.

- Site-wide light/dark mode toggle with the preference saved in the browser. (Trying to fix this)
