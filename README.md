# Smart Road Accident Reporting and Safety System

Final project. Backend: Java + Spring Boot 4.0.10 (Maven). See `docs/` for diagrams and the API list.

## Run locally

Use Java 25 and run these commands from the repository root.

```bash
cd backend
./mvnw test
./mvnw spring-boot:run
```

Open the [public map](http://localhost:8080/citizen/map.html) or
[log in](http://localhost:8080/auth/login.html). On a new development database
the demo citizen is `citizen@demo.com` with password `citizen123`. Use a private
window with `volunteer@demo.com` and `volunteer123` to try a second witness.
Use sample data only. Reports do not contact emergency services.

An empty JWT secret generates a fresh key at startup, so log in again after
restarting. To persist sessions, set APP_JWT_SECRET privately to a random
secret of at least 32 characters. Keep it out of Git.

## Trace a report

1. Log in and open the browser Network panel. Check the POST to
   `/api/accidents` and the 201 response. Keep the token private.
2. The JWT filter sets the authenticated identity. Spring Security checks the
   citizen role. ReportController reads the user ID through CurrentUser.
3. ReportService checks for a recent nearby report. For a new accident it
   saves the report with that user ID. A photo is uploaded separately.
4. Open My reports to see the new ID. In the second window, use the same
   coordinates to try the duplicate warning and confirm the existing report.

See [the API notes](docs/api.md) for the duplicate and photo rules.
