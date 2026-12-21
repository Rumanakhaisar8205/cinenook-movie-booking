# Validation results

Validated with OpenJDK 21, Spring Boot 3.5.9, H2, and a headless Chromium browser.

## Automated Java tests — PASS

```text
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
```

All 7 tests in CineNookIntegrationTest were executed. They cover catalogue, authentication,
authorization, booking and refund, duplicate/wrong-show IDs, concurrent reservation,
admin catalogue/show scheduling, and polymorphic money calculation.

The build environment contained a Java 21 runtime with compiler modules but not the
full compiler release metadata. Validation used Java source/target 17 compiler options.
On a normal JDK 17/21 installation, the Maven wrapper uses the pom's standard Java 17
release configuration.

## Live HTTP API smoke test — PASS

Health, 4 seed movies, showtimes, 84 seats, registration/sign-in, access control,
a real two-thread HTTP booking race (201 and 409), ownership, refund and release,
admin add/schedule/overlap rejection/archive, logout.

## Browser smoke test — PASS

Desktop movie catalogue to showtimes to interactive selection of standard and premium
seats, sign-up, demo payment, confirmed ticket, cancellation and refund, admin login,
admin movie creation, and mobile layout with no page-level horizontal overflow.
No browser JavaScript errors were observed during that test.

## H2 file database persistence — PASS

Registered and booked a seat, stopped the app, restarted using the same H2 file,
signed in, retrieved the ticket and checked the seat remained booked.

## Not executed

Docker Compose/PostgreSQL was supplied as an optional configuration; Docker and
PostgreSQL servers were not installed in the validation environment. Test that path
on your own Docker Desktop before using it for deployment. No external live host,
payments, email or GitHub push was performed. This is a portfolio application, not
a production ticketing service.

## Build artifact

Maven packaging completed successfully with all seven tests passing. The resulting
Spring Boot executable, including its runtime dependencies, is bundled as
dist/cinenook.jar so a first local run can be done without Maven or Docker.
