# Citizen reporting and the public map

RoadSafe is a classroom demonstration. Use sample data. It does not contact emergency responders. SMS fallback writes a simulated message to the server log.

## Follow one report through the application

1. Open `/citizen/map.html`. The public list comes from `GET /api/accidents/active`. Log in as a citizen to submit. In the form, use browser GPS on localhost or HTTPS, tap the map or enter coordinates. The location becomes public.
2. `citizen.js` sends JSON. Spring Security validates the bearer token and checks the role. `ReportController.create` reads the identity from `CurrentUser`. The browser cannot choose the reporter ID.
3. `CreateAccidentRequest` checks required fields, latitude, longitude and the 1,000-character description limit. Invalid input returns 400. `ReportService.findPossibleDuplicate` uses the most recent ten minutes of active reports and Haversine distance. A match within 100 metres returns 409 before any new report or alert.
4. The citizen may cancel, confirm the existing accident if eligible, or explicitly submit a different report with `?reportAnyway=true`. The duplicate search is advisory. Simultaneous submissions can both pass it.
5. `ReportSubmission.submit` starts one database transaction. `ReportService` saves the accident. `DispatchService` creates one waiting need per required service type, finds nearby services and records notification attempts. `FirstAidService` supplies the guide. If the database transaction rolls back, the queued alerts are discarded.
6. After commit, the service dashboard receives a private alert or the server simulates SMS. Samidi's volunteer service selects available approved volunteers with a recent location within 1.5 km, excluding the reporter. A separate public message includes only map fields. These messages are best effort. Counts describe targets selected, not confirmed delivery or service acceptance.
7. HTTP 201 returns a `CreateAccidentResponse`. The citizen sees service counts and the first-aid guide with Back, Next and optional Read aloud. A selected photo is sent separately after creation. Retrying a failed upload uses the saved ID.
8. The map listens on `/ws/public` and refreshes from the public API. It reconnects after a disconnect and polls every 30 seconds. Red indicates waiting, orange indicates a response, and resolved reports disappear from the active list. My reports retains the status and timestamps.

## Data and privacy

| Data | Behaviour |
|---|---|
| accidents | Stores reporter ID, coordinates, type, severity, injury flag, description, status and timestamps. |
| accident_confirmations | Unique accident and user pair. The reporter counts as one. A row lock protects the count when simultaneous witnesses confirm. |
| accident_photos | One private image per report. Only its owner can upload or read it. Use a sample JPEG or PNG up to 5 MiB and 20 megapixels. |
| service_needs and notifications | Track requested service types and intended alert channels. |
| PublicAccident | Omits identity, private description, injury flag and photo. Multiple service rows are grouped under one ID. |

## Rehearse with separate browser profiles

Run `./mvnw test`, then `./mvnw spring-boot:run` from backend with Java 25. Use separate browser profiles because tabs in the same profile share login storage. The demo accounts below are seeded on a fresh database.

1. Open the public map signed out. Log in as `ambulance@demo.com` with `service123` in another profile.
2. Sign in as `volunteer@demo.com` with `volunteer123`. Open Volunteer, select the demo location and go online.
3. Sign in as `citizen@demo.com` with `citizen123`. Submit a serious collision with injuries at 7.2100, 79.8400 and a harmless sample photo. Inspect the 201 response and step through the guide. Check My reports and the private image.
4. Verify the public marker, the ambulance case and the volunteer request. The volunteer can accept and mark arrival. Reporting the location again as a witness within ten minutes should offer confirmation without dispatching twice.
5. Sign in as `police@demo.com` with `service123`. For each requested service, run Accept → On the way → Arrived → Done. The report leaves the map only after all needs finish. Check the resolved record in My reports.

For a focused regression check run `./mvnw -Dtest=ReportingIntegrationTest test`. The test replaces the final message transport with a mock to count messages and inspect privacy. Use the browser rehearsal to exercise real local sockets.
