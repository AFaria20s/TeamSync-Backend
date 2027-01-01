<div align="center">

<img src="src/main/resources/static/logo_teamsync.png" alt="TeamSync logo" width="140" />

# TeamSync Backend

A Spring Boot REST API for managing cycling teams, athletes, staff, sponsors, competitions, and results.

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Security](https://img.shields.io/badge/Auth-JWT-black?style=flat-square&logo=jsonwebtokens&logoColor=white)](https://jwt.io/)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

</div>

---

## Overview

TeamSync is the backend API for a cycling team management platform. It is designed to keep a team's operational data in one place: team profile, managers, athletes, staff members, staff roles, addresses, sponsors, disciplines, competitions, and race results.

The project focuses on a simple but important rule: authenticated users only work with data from their own team. The current authentication flow is manager-based, using Spring Security and JWT tokens. After login, the backend uses the authenticated manager's team to scope team-owned resources such as athletes, staff, sponsors, staff roles, and results.

This repository contains the backend only. The frontend is developed separately at [TeamSync-Frontend](https://github.com/AFaria20s/TeamSync-Frontend).

## Main Features

- **JWT authentication** for manager login and stateless API requests.
- **Team-scoped data access** for the main business resources.
- **Athlete management** with profile, contact, license, nationality, and account data.
- **Staff management** with custom team-specific staff roles.
- **Sponsor management** with contact details, type, status, and contract dates.
- **Competition and result tracking** for cycling events and athlete performance.
- **Discipline catalog** for cycling disciplines used by teams and competitions.
- **PostgreSQL persistence** through Spring Data JPA and Hibernate.
- **Generated OpenAPI documentation** with springdoc-openapi and Swagger UI.

## Tech Stack

| Area | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 |
| API | Spring Web MVC |
| Security | Spring Security, JWT, BCrypt |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Build tool | Maven Wrapper |
| API docs | springdoc-openapi, Swagger UI |
| Utilities | Lombok, Bean Validation |

## Deployment

The backend is deployed on [Render](https://render.com) using Docker.

**Live API:** https://teamsync-backend-vdtx.onrender.com
**Swagger UI:** https://teamsync-backend-vdtx.onrender.com/swagger-ui/index.html

The database is hosted on [Supabase](https://supabase.com) (PostgreSQL 17).

Environment variables required for deployment:
- `DB_URL` — JDBC connection string
- `DB_USERNAME` — database user
- `DB_PASSWORD` — database password
- `JWT_SECRET` — secret for signing JWT tokens
- `JWT_EXPIRATION` — token expiration in milliseconds
- `SUPABASE_URL` — Supabase project URL used by server-side storage uploads
- `SUPABASE_SERVICE_ROLE_KEY` — private Supabase service-role key (server only; never expose it to the frontend)
- `SUPABASE_STORAGE_BUCKET` — public Storage bucket used for manager profile pictures
- `BREVO_API_KEY` — private Brevo API key used to send account verification emails
- `BREVO_SENDER_EMAIL` — sender address verified in Brevo
- `BREVO_SENDER_NAME` — optional sender display name (defaults to `TeamSync`)
- `FRONTEND_URL` — frontend origin used in verification links (local default `http://localhost:3000`)

Manager profile pictures are uploaded through `PUT /api/manager/profile-picture` as
`multipart/form-data` using the `file` field. The backend validates the image, uploads
it to Supabase Storage, and stores the resulting public URL. The frontend must never
receive or use the service-role key. `DELETE /api/manager/profile-picture` removes the
stored picture.

For local development, export the three Supabase variables before starting Spring
Boot (or configure them in the IDE run environment):

```bash
export SUPABASE_URL=https://<project-ref>.supabase.co
export SUPABASE_SERVICE_ROLE_KEY=<server-only-service-role-key>
export SUPABASE_STORAGE_BUCKET=<public-bucket-name>
```

For local Brevo setup, put the values in the gitignored
`src/main/resources/application-local.properties` file as described below. Keep
the Brevo API key on the server only.

## Project Structure

```text
src/main/java/org/afonso/teamsync
├── controller/      REST endpoints
├── dto/             Request and response payload models
├── entity/          JPA entities mapped to database tables
├── repository/      Spring Data repositories
├── security/        JWT, authentication filter, and security config
└── service/         Business logic and team-scoped operations

src/main/java/org/afonso/exceptions
└── Global exception handling and custom exceptions
```

## Domain Model

TeamSync currently works with these main resources:

| Resource | Purpose |
| --- | --- |
| `Team` | Stores the team profile, including name, acronym, license, phone, location, and description. |
| `Manager` | Authenticated account type used to access the API. Managers belong to a team. |
| `Athlete` | Rider profile with email, password, phone, license, nationality, and team relationship. |
| `Staff` | Team staff member with account information, contact details, address, and staff role. |
| `StaffRole` | Custom role defined by each team, such as coach, mechanic, or physiotherapist. |
| `Sponsor` | Team sponsor profile with contact information, type, status, and contract period. |
| `Address` | Reusable address information for people and sponsors. |
| `Discipline` | Cycling discipline such as road, XCO, XCC, DHI, or time trial. |
| `Competition` | Race or event with name, location, date, and discipline. |
| `Result` | Athlete result in a competition, including description, position, finish time, points, and DNF state. |

Results can be created for multiple riders in one request with `POST /api/results/batch`. Provide a `competitionId`, a non-empty `athleteResults` list containing each rider's position, finish time, points, and DNF status, and an optional shared `description`; the API creates one result record per rider atomically.

```json
{
  "competitionId": "competition-uuid",
  "athleteResults": [
    {
      "athleteId": "athlete-uuid",
      "position": 1,
      "finishTime": "PT2H14M32S",
      "points": 25,
      "dnf": false
    }
  ],
  "description": "Windy conditions on the final climb."
}
```

## Authentication

Only `/api/auth/**` is public. Every other endpoint requires a valid JWT token.

Login request:

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "email": "manager@example.com",
  "password": "your-password"
}
```

Successful response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

Use the token in later requests:

```http
Authorization: Bearer <token>
```

The application authenticates managers through `ManagerRepository`. The public
registration endpoint creates the first team and manager, then requires email
verification before login is enabled.

Registration creates the first `Team` and its first `Manager` together, then sends
a 24-hour email verification link. A manager can sign in only after following that
link. If the link expires, the frontend can request another one from the login
page.

### Email Verification with Brevo

1. Create a Brevo account at [brevo.com](https://www.brevo.com/).
2. In **Settings → Senders, domains & dedicated IPs → Senders**, add and verify the
   sender email address you want TeamSync to use. Brevo requires a verified sender.
3. In **SMTP & API → API Keys**, create an API key. Use the API key (not the SMTP
   key) as `BREVO_API_KEY`.
4. In `src/main/resources/application-local.properties`, replace the prepared
   values below. That file is gitignored, so these local credentials won't be
   committed:

   ```properties
   brevo.api-key=paste-your-brevo-v3-api-key-here
   brevo.sender-email=verified-sender@example.com
   brevo.sender-name=TeamSync
   app.frontend-url=http://localhost:3000
   ```

   For Render, set the corresponding `BREVO_API_KEY`, `BREVO_SENDER_EMAIL`,
   `BREVO_SENDER_NAME`, and `FRONTEND_URL` environment variables in the backend
   service's **Environment** settings. Never put the Brevo key in the frontend
   `.env` file.

5. Registration is `POST /api/auth/register`. Verification is
   `POST /api/auth/verify-email?token=<link-token>`. Resend is
   `POST /api/auth/resend-verification` with `{"email":"manager@example.com"}`.

#### Test the flow locally

1. Put your Brevo API key and verified sender email in
   `application-local.properties` as shown above.
2. Start the backend with `mvn spring-boot:run` and the frontend with `npm run dev`
   from the frontend project. The frontend `.env` should point `VITE_API_URL` to
   `http://localhost:8080`.
3. Open `http://localhost:3000/register`, create an account, and open the email
   sent by Brevo.
4. Follow the link, then sign in at `/login`. Before verification, login returns
   an instruction to verify the email. To check resend behavior, use the resend
   link on the login or registration confirmation screen.

## API Documentation

API documentation is generated at runtime with springdoc-openapi.

After starting the application, open:

```text
http://localhost:8080/swagger-ui.html
```

The raw OpenAPI specification is available at:

```text
http://localhost:8080/v3/api-docs
```

Swagger UI supports JWT-protected endpoints through the `Authorize` button. Login with `/api/auth/login`, then authorize with the returned token before calling protected endpoints.

## Getting Started

### Requirements

- Java 21 or newer
- PostgreSQL 16 or compatible PostgreSQL version
- Git
- Maven is optional because the project includes `mvnw` and `mvnw.cmd`

### 1. Clone the Repository

```bash
git clone https://github.com/AFaria20s/TeamSync-Backend.git
cd TeamSync-Backend
```

### 2. Create the Database

Create a local PostgreSQL database:

```sql
CREATE DATABASE teamsync;
```

### 3. Configure the Application

Copy the example configuration:

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Update `src/main/resources/application.properties` with your local database credentials:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/teamsync
spring.datasource.username=your_user
spring.datasource.password=your_password
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true

spring.application.name=teamsync
server.port=8080

springdoc.api-docs.path=/v3/api-docs
springdoc.swagger-ui.path=/swagger-ui.html

jwt.secret=replace-with-a-long-random-secret-of-at-least-32-characters
jwt.expiration=86400000
```

Generate a local JWT secret with:

```bash
openssl rand -base64 64
```

### 4. Prepare the Schema

The application is configured with `spring.jpa.hibernate.ddl-auto=validate`, which means Hibernate expects the database tables to already exist.

For local development, if you do not already have the schema created, you can temporarily use:

```properties
spring.jpa.hibernate.ddl-auto=update
```

Start the app once so Hibernate creates or updates the tables, then switch back to `validate` when you want stricter schema checks.

### 5. Seed an Initial Manager

Login depends on an existing manager record. At minimum, the database needs:

- one `team`
- one `manager` linked to that team
- a BCrypt password hash in `manager.password_hash`

There is currently no public signup endpoint in this backend, so seed the first team and manager directly in the database or with your own SQL seed script.

### 6. Run the API

On Linux or macOS:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

The API starts on:

```text
http://localhost:8080
```

Swagger UI starts on:

```text
http://localhost:8080/swagger-ui.html
```

### 7. Login and Make a Request

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"manager@example.com","password":"your-password"}'
```

Use the returned token:

```bash
curl http://localhost:8080/api/team \
  -H "Authorization: Bearer <token>"
```

## Development Commands

Run the application:

```bash
./mvnw spring-boot:run
```

Run tests:

```bash
./mvnw test
```

Build the project:

```bash
./mvnw clean package
```

Run the packaged jar:

```bash
java -jar target/teamsync-0.0.1-SNAPSHOT.jar
```

## Security Notes

- Keep `jwt.secret` out of version control.
- Use a strong secret with at least 32 characters.
- Store passwords only as BCrypt hashes.
- Do not trust `teamId` values from request bodies for team-owned data; the backend derives the team from the authenticated manager.
- Keep `ddl-auto=validate` outside local experimentation to avoid accidental schema changes.

## Current Limitations

- Manager registration is not exposed as a public API endpoint yet, but account creation is planned and already under development.
- Role-specific authorization rules are not fine-grained yet; non-auth endpoints are protected, but most access control currently depends on authentication and service-level team scoping.
- Some resources, such as disciplines, competitions, and addresses, are currently global rather than team-scoped.
- The project does not currently include database migration files or seed scripts.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.

---

<div align="center">

Built by [AFaria20s](https://github.com/AFaria20s)

</div>
