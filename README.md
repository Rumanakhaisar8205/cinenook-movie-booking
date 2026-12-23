# CineNook — Movie Booking System

**[Live demo — open CineNook](https://cinenook-live-demo.onrender.com/)** · [API health check](https://cinenook-movie-booking.onrender.com/api/health)

The UI is served immediately by a free Render static site, and connects to the real Render Java 21/Spring Boot API and Neon PostgreSQL database. The free API may take a few minutes to wake after inactivity; the UI shows connection progress and retries readiness without replaying bookings. The original backend URL still serves the same UI. Sign up using a demo account to explore booking; payments are simulated.

A complete Java movie-ticket booking project built for learning OOP, REST APIs,
relational databases and full-stack development. The cinema, films and showtimes
are fictional. Payments and refunds are simulated; no real money or card details.

## Features

- Browse/search/filter movies, choose a show date and showtime.
- Interactive 84-seat auditorium (7 rows × 12 seats, two pricing categories).
- Register/sign in; BCrypt password hashing and expiring bearer tokens.
- Book up to eight seats, server-calculated prices, booking confirmation and printable ticket.
- View personal booking history, cancel before show time, release seats and simulate refund.
- Admin: add/edit/archive movies and schedule non-overlapping shows (auto-generate seating).
- Transactional seat reservation: a database row lock prevents two users booking the same seat.
- Seeded fictional catalogue and venues; responsive Bootstrap + custom CSS interface.
- File-backed H2 default; optional PostgreSQL via Docker Compose.
- Postman collection, automated Java tests, CI workflow, diagrams and interview notes.

## Start here (Windows, VS Code)

### Fastest: run the bundled executable (offline ZIP only)

The original offline ZIP includes a ready-built `dist/cinenook.jar`. The GitHub repository and deployment source ZIP exclude build artifacts; use the source-build option below if you do not have the JAR. If using the original offline ZIP, open the
`CineNook` folder in VS Code, and in its PowerShell terminal run:

```powershell
java -version
java -jar .\dist\cinenook.jar
```

Or double-click `run-local.bat`. Open **http://localhost:8080** after the app starts.
This route does not require Maven, Docker, a database install, or an internet
connection once Java is installed. Java 21 is recommended.

The source-build and Docker alternatives below are for learning and development.

**Choose just ONE of these options.** No MongoDB, Node.js, frontend build or cloud database is required.

### Option A: Java only, easiest for learning

Install JDK 17 or 21 (21 recommended) if `java -version` fails. Open PowerShell in the
extracted **CineNook** folder (the folder containing `pom.xml`).

```powershell
java -version
.\mvnw.cmd spring-boot:run
```

First run downloads Maven and Java dependencies from Maven Central. Allow a few minutes.
The Java server serves both the REST APIs and the web UI.

Open **http://localhost:8080** in your browser. Register using your own test email/password,
choose a movie and show, select seats, and confirm a *demo* payment. The ticket appears
under My tickets. No credit card required.

H2 stores data in `data/cinenook.mv.db`. Stopping the server with Ctrl+C does not delete
your bookings. The app creates its tables on startup. Do not manually edit that file.

If you have the original offline ZIP, its bundled `dist/cinenook.jar` can run without Maven or downloads:
```powershell
java -jar .\dist\cinenook.jar
```
Or double-click `run-local.bat`; it chooses the JAR if available, otherwise the wrapper.

### Option B: Docker Desktop + PostgreSQL

Start Docker Desktop and wait for its engine to be running.
From the same folder, use:

```powershell
docker compose up --build
```

Open **http://localhost:8080**. This runs two containers, a Java application and PostgreSQL.
The database stays in a named volume. No separate PostgreSQL installation.
To stop: Ctrl+C, then `docker compose down`.
**Do not use `docker compose down -v` unless you intentionally want to delete all stored data.**

H2 and Docker PostgreSQL are independent databases; accounts/bookings do not automatically
transfer between them.

### Admin sign-in (optional)

There is **no hard-coded default admin password**. Set one on first startup.
A user with the email `admin@cinenook.local` is seeded only when the password is supplied.
Use 12–72 UTF-8 bytes; choose your own strong value.

For Java, in PowerShell before starting the app:
```powershell
$env:ADMIN_PASSWORD = "YourOwnStrongLocalPassword!"
.\mvnw.cmd spring-boot:run
```

For a ready JAR, substitute the last command with `java -jar .\dist\cinenook.jar`.
For Docker, copy the example and edit the passwords:
```powershell
Copy-Item .env.example .env
notepad .env
docker compose up --build
```

Sign in as `admin@cinenook.local` with your chosen password. The Admin link appears in the
navigation. For a previously-created admin, changing the environment value does not overwrite
the stored password. Never commit `.env` or personal data.

## Study the project

```text
CineNook/
  pom.xml                         Maven dependencies and build
  mvnw / mvnw.cmd / .mvn/          Maven wrapper (no global Maven required)
  src/main/java/com/cinenook/
    CineNookApplication.java      Application entry point
    domain/                       8 JPA entities, enums, domain methods
    repository/                   Spring Data JPA repositories
    service/                      Authentication, pricing, bookings, catalogue, admin
    config/                       Security and demo data
    web/                          REST controllers, DTOs, error handling
  src/main/resources/
    application.properties        H2 profile, environment options
    application-postgres.properties
    static/                       HTML, CSS, JavaScript, Bootstrap, local images
  src/test/java/                  Integration and pricing tests
  docs/                           Architecture, OOP, SQL and interview guide
  postman/                        Importable collection and local environment
  Dockerfile / compose.yaml       Java + optional PostgreSQL
  .github/workflows/ci.yml         Continuous integration
```

Read [ARCHITECTURE.md](docs/ARCHITECTURE.md), [OOP_AND_INTERVIEW.md](docs/OOP_AND_INTERVIEW.md),
and [RUN_AND_TEST.md](docs/RUN_AND_TEST.md). Do not memorize code blindly; understand the path
from a user click to a SQL transaction.

## API summary

All paths start with `/api`. Customer and admin endpoints require
`Authorization: Bearer <token>` returned by register/login.

| Method | Path | Access |
|---|---|---|
| GET | /health | Public |
| GET | /movies | Public |
| GET | /movies/{id}/shows | Public |
| GET | /shows/{id}/seats | Public |
| GET | /theatres | Public |
| POST | /auth/register | Public |
| POST | /auth/login | Public |
| GET | /auth/me | Signed in |
| POST | /auth/logout | Signed in |
| POST | /bookings | Signed in |
| GET | /bookings | Signed in, own records only |
| POST | /bookings/{reference}/cancel | Booking owner |
| GET | /admin/movies | Admin |
| POST | /admin/movies | Admin |
| PUT | /admin/movies/{id} | Admin |
| DELETE | /admin/movies/{id} | Admin (soft archive) |
| POST | /admin/shows | Admin |

Run tests: ` .\mvnw.cmd test ` (Windows) or `./mvnw test` (macOS/Linux).
Package: ` .\mvnw.cmd clean package `. Open the Postman collection in Postman for API examples.

## Publish to GitHub (source code)

1. Create a new, empty GitHub repository named `cinenook-movie-booking`.
2. From the extracted project folder in PowerShell (Git installed):

```powershell
git init
git add .
git commit -m "Build CineNook movie booking system"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/cinenook-movie-booking.git
git push -u origin main
```

Replace YOUR_USERNAME. `.gitignore` excludes the database, build outputs and `.env`.
Use `git status` before committing to ensure secrets are not included.

**GitHub stores the source code; GitHub Pages cannot run a Java backend.**
For a future live demo, deploy the Spring Boot Docker image to a Java/container host
with a persistent database and HTTPS. The app accepts a host-provided `PORT` variable
and JDBC connection settings. Verify database persistence, costs and account security
before publishing. No cloud service or GitHub repository has been created by this ZIP.

## Scope and limitations

This is an educational, local portfolio app, not a real commercial ticketing platform.
The mock processor does not contact a payment gateway. The seat layout is fixed; venues
are seeded examples. Showtimes are in India Standard Time, and demo shows are replenished
on startup if a seeded catalogue movie has no future shows.

The app uses in-memory expiring session tokens (restart signs everyone out), ORM schema
updates rather than versioned migrations, and a simplified whole-show database lock.
No temporary seat holds, email/SMS, accessible/companion seat types, real payment
reconciliation or seat-level contention optimization. Movie descriptions, ratings
(certificates) and schedules are invented demo data. A real deployment would need
rate limiting, account recovery, monitoring, migration tooling, durable session storage,
managed secrets and a real payment integration. The current demo is intended for local use.

See [ASSET_CREDITS.md](docs/ASSET_CREDITS.md) for the locally bundled imagery and Bootstrap.

## Screenshots from the browser smoke test

Movie browsing:

![CineNook home](docs/screenshots/home.png)

Seat selection and real-time local price preview:

![Seat selection](docs/screenshots/seat-selection.png)

## Cloud deployment

For a free portfolio demo with the **real Java backend and persistent PostgreSQL**,
see [DEPLOYMENT.md](docs/DEPLOYMENT.md). The supplied render.yaml configures the
Docker web service on Render and expects a separate Neon database. Enter your
database credentials and optional admin password in Render's secret environment
variables, not in the public repository. Use the live demo link above after deployment.
