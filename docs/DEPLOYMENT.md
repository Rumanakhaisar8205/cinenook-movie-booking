# Publish CineNook with Java + PostgreSQL (free-tier portfolio demo)

This guide deploys the actual Spring Boot application and database. It does not replace the Java backend with a static demo. A GitHub repository alone does not host a Spring Boot service.

## 1. GitHub repository

Create a new repository named `cinenook-movie-booking` in your GitHub account. To publish using the terminal, choose an empty repository without adding a README, .gitignore, or license. Open **the folder containing pom.xml** in VS Code.

In Windows PowerShell:

```powershell
git init
git branch -M main
git add .
git status --short
git commit -m "Build CineNook Java movie booking system"
git remote add origin https://github.com/YOUR_USERNAME/cinenook-movie-booking.git
git push -u origin main
```

Replace YOUR_USERNAME. If Git asks for sign-in, use Git Credential Manager's browser authentication or GitHub CLI. Do not paste a GitHub password or token into a repository URL.

If this is your first Git commit, configure Git identity with your own name and GitHub account email (or your GitHub noreply email), then rerun the commit.

Before committing, check that dist/, target/, data/, .env, credentials and personal records are not included. The Maven wrapper and public code go to GitHub; an executable jar is not required for Render.

## 2. Database: Neon free plan

Use a new, separate Neon PostgreSQL project named `cinenook`. Choose the free plan and a Singapore region when available (same region as the Render service). Do not reuse the Meeting Organizer Agent database.

Open the Neon Connect dialog. A direct connection (pooling toggle OFF) is appropriate for this small HikariCP connection pool and Hibernate schema preparation.

Use the database hostname, database name, username and password from the connection details. Render stores the three separate variables:

| Name | Example (placeholders only) |
|---|---|
| DB_URL | jdbc:postgresql://YOUR-NEON-HOST/YOUR_DATABASE?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory&channelBinding=require |
| DB_USER | YOUR_DATABASE_USER |
| DB_PASSWORD | YOUR_DATABASE_PASSWORD |

The JDBC URL must start with jdbc:postgresql:// and have no embedded password. Use the exact host and database from Neon. The server certificate and hostname are verified against Java's trusted certificates. Keep the password private; never put it into GitHub or a public file. If SSL certificate validation fails, inspect the provider's certificate/trust-store guidance; do not disable SSL or certificate validation.

Hibernate will initialize the tables on the first successful run and seed example movies, theatres and shows.

## 3. Render Docker web service

Create a free Render Web Service or create a Blueprint from the repository (render.yaml supplied). Grant Render access to only the CineNook repository. Follow the GitHub connection/sign-in prompts yourself.

Blueprint uses the supplied Dockerfile, free compute, Singapore region and `/api/health`. Fill in DB_URL, DB_USER, DB_PASSWORD and a strong unique ADMIN_PASSWORD (12–72 UTF-8 bytes) as secret environment values. The admin email is admin@cinenook.local. Do not paste credentials into a public issue, README or chat.

For a manual Web Service configuration use:

- Source: your GitHub repository, branch main.
- Runtime: Docker.
- Root directory: leave blank if pom.xml is at repo root.
- Dockerfile path: ./Dockerfile.
- Compute: Free.
- Region: Singapore (or same nearby region as database).
- Environment: use all values in render.yaml, replacing sync:false secrets with your own values.
- Health check: /api/health.
- Render automatically supplies PORT. The Docker entrypoint serves frontend and API at the same origin.

Select Deploy and watch its logs. Wait until the health check passes. The first cloud seeding may take longer than local H2 because PostgreSQL is remote.

## 4. Verify

Open the actual Render public URL and its /api/health endpoint. Make a fictional customer account, choose two seats, complete demo payment, verify ticket history, cancel, and check seats are available again. Test from another browser in private mode. Only after verifying should you add the public URL to README and your resume.

## Free-tier limitations

This setup uses a free Render Docker web service plus a separate free Neon database. Render's own free Postgres instances expire after 30 days, which is why Neon is recommended for the saved bookings. Free services have usage limits and free plans can change. Render may spin down after inactivity, and Neon can scale to zero; opening the portfolio demo after idle time can take about a minute. Restarting the Java app logs users out because demo bearer sessions are in memory, but booking/customer records remain in Neon. Never deploy to a paid plan without approving the cost.

Do not configure a payment method or upgrade to paid compute to complete this free demo. Monitor usage in both dashboards. No real card/payment integration or production customer data should be used.

Official documentation:
- https://render.com/docs/free
- https://render.com/docs/blueprint-spec
- https://render.com/docs/docker
- https://neon.com/docs/introduction/plans
- https://neon.com/docs/connect/connect-securely
