# Run and test checklist

## Customer browser test
1. Start the Java application or Docker Compose. Visit http://localhost:8080.
2. Filter by a genre and search a title. Click Book tickets, choose date/time.
3. Select a standard and a premium seat; verify displayed sum.
4. Register (test account), click Continue, confirm the demo payment.
5. See ticket reference and My tickets. Open the same show again: booked seats are disabled.
6. Cancel your booking. Return to the same show: seats become available; payment is REFUNDED.
7. Sign out. Sign in again; cancelled history is still present.
8. After stopping/restarting with the same DB, sign in again to check persistence.

## Administrator
Set ADMIN_PASSWORD as specified in README before first startup. Login with admin@cinenook.local.
Open Admin, add a movie, edit it, schedule a future show with a new screen, then see it
in Explore. Try scheduling another movie at the same time/screen; API should reject it.
Archive the movie; it disappears from the catalogue but existing booking history stays.

## Postman
1. Import both JSON files under postman/.
2. Select the CineNook Local environment; baseUrl is http://localhost:8080.
3. Run the Customer flow folder in order; dynamic IDs, email, token, and reference are saved automatically.
4. The duplicate seat test must return 409; cancellation must return 200 with REFUNDED.
5. Use the Admin flow separately. Set adminPassword in the environment to your local password first.
6. Never import real credentials or share environment exports with secrets.

## Local development commands
```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
java -jar .\target\cinenook-1.0.0.jar
```
With Linux/macOS, use ./mvnw instead. Integration tests create an isolated in-memory H2 database.

### Expected tests
- Public catalog, 84 seats, health endpoint.
- Auth and admin role enforcement, wrong credentials, duplicate email, logout.
- Book standard + premium, ownership, duplicate seat conflict, cancellation and refund.
- Wrong-show seat and repeated seat ID rejected.
- Race between two users: exactly one booking succeeds.
- Admin catalogue, schedule overlap, update, archive.
- Pricing polymorphism.

## Troubleshooting
| Problem | What to do |
|---|---|
| java not recognized | Install JDK 17/21 and add bin to PATH; reopen terminal. |
| Port 8080 already in use | For local Java set $env:PORT="8081", then open localhost:8081; for compose change host port 8080:8080 to 8081:8080. Update Postman baseUrl. |
| Maven download fails | Check internet/proxy; on Windows the first wrapper run downloads Maven/dependencies. If a ready JAR is included, run it directly instead. |
| DB locked | Stop other CineNook Java processes using the same H2 file. |
| Docker engine error | Start Docker Desktop and wait for the engine; check docker info. |
| Admin link missing | Confirm ADMIN_PASSWORD was set before the first appropriate startup, sign in with admin@cinenook.local, inspect logs. |
| No shows | Seeded fictional shows are created for upcoming days on startup if a movie has no future shows. Admin can schedule new ones. |
| Login after restart fails with 401 | In-memory bearer tokens expire on restart; sign in again. |
| PostgreSQL password error after changing .env | Existing DB volume retains original credentials. Restore the original password or change it through DB administration (do not delete your data). |
