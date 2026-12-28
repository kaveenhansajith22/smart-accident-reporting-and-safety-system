# API contract
## Citizen reports

See [reporting and public map](reporting-and-public-map.md) for the full workflow.
Use a citizen bearer token for protected routes. The active map is public.

| Method | Route | Result |
|---|---|---|
| POST | `/api/accidents` | 201 with id, servicesAlerted and firstAid or 409 for a nearby match |
| GET | `/api/accidents/active` | Public active reports, service needs and responder counts |
| GET | `/api/accidents/mine` | Signed-in citizen's report history |
| POST | `/api/accidents/{id}/confirm` | Updated confirmationCount or 409 if already counted or closed |

Example request

```json
{"type":"COLLISION","severity":"SERIOUS","injured":true,"latitude":7.21,"longitude":79.84}
```

A successful response includes a generated id, service target counts by type
(including zero when none are nearby), and a firstAid object with steps and
disclaimer. A public new_accident event carries the same fields as a public
map row plus the event name. Private service messages have a different payload.

## Accident photos

Only the signed-in citizen who created the report can upload or view its photo.
Keep the report ID returned by `POST /api/accidents`. The photo is optional,
so a failed upload can be retried without creating another report.

1. Send `POST /api/accidents/{id}/photo` with a multipart form field named
   `photo`. Use a JPEG or PNG up to 5 MiB and 20 megapixels.
2. A successful upload returns HTTP 200 with the private path, for example
   `{"photoUrl":"/api/accidents/10/photo"}`. Uploading again replaces the image.
3. Send an authenticated `GET` to that path to receive the original image bytes.
   The image may contain camera metadata. Keep the database private and use
   sample images for demonstrations. The public map omits the photo.

From the backend folder, run `./mvnw -Dtest=AccidentPhotoTest test` to exercise
both endpoints using signed test tokens through the JWT filter and an in-memory H2 database.

## Possible duplicate when reporting

Submit the usual JSON to `POST /api/accidents` as a signed-in citizen.
The server checks reports created in the last 10 minutes (UTC), including
the cutoff. Only REPORTED and IN_PROGRESS accidents within 100 metres qualify.
Witnesses can describe the same crash differently, so the type need not match.
The nearest match wins, with the newest report first for equal distances.

With no match, HTTP 201 returns the new report ID as usual. With a match,
HTTP 409 returns a warning and leaves both reports and confirmations unchanged.

```json
{
  "message": "An accident was reported nearby. Is this the same accident?",
  "accidentId": 10,
  "type": "COLLISION",
  "distanceMeters": 56,
  "canConfirm": true
}
```

Keep the form and any selected photo while the citizen decides.

- **Same accident** — if `canConfirm` is true, send `POST /api/accidents/10/confirm`
  with the returned ID and no body. Otherwise the citizen already counts.
- **Different accident** — resend the original form JSON to
  `POST /api/accidents?reportAnyway=true`. Only upload a photo after a 201,
  using the newly created ID.
- **Cancel** — make no further request.

The warning is advisory. Simultaneous submissions can both pass the check
before either report has been saved.


## Dispatch and service side

All four endpoints need a signed-in user with role SERVICE.
Errors use the agreed format `{ "message": "..." }`.
401 means not logged in. 403 means wrong role or not your case.

### Accept a case

Send `PATCH /api/accidents/{id}/accept` with no body. The service claims the
need of its own type for that accident. The first service to press Accept wins,
because the check and the write are one atomic database update.

- HTTP 200 with `{"message":"You accepted this case"}`: you won the slot.
- HTTP 409: someone was faster, or no waiting need of your type exists.
  An unknown accident id also gives 409.

The accident becomes IN_PROGRESS if it was REPORTED. A public `need_update`
message is sent (and `status_update` if the accident status changed).

### Update the status

Send `PATCH /api/accidents/{id}/status?status=ON_THE_WAY`. Allowed values are
`ON_THE_WAY`, `ARRIVED` and `DONE`, in this order only:
ACCEPTED, ON_THE_WAY, ARRIVED, DONE.

- HTTP 200: updated. `ARRIVED` stores `arrivedAt` and `DONE` stores `doneAt`.
- HTTP 403: this case was not accepted by your service (or it has no accepted need).
- HTTP 409: wrong order, for example ACCEPTED straight to DONE.
- HTTP 400: unknown status value.

When every need of the accident is DONE, the accident becomes RESOLVED.
Public `need_update` messages are sent, and `status_update` when the accident
becomes RESOLVED.

### Pending and history

`GET /api/services/me/pending` returns the waiting cases of the signed-in
service's type, nearest first. RESOLVED and FALSE_ALARM accidents are left out.
It is not limited by distance. Use it to catch up after reconnecting.

`GET /api/services/me/history` returns the cases this service accepted,
newest first.

Each case looks like this. It never includes the reporter's id or name.
`distanceKm` is measured from the service's own location.

```json
{
  "accidentId": 12,
  "serviceNeeded": "AMBULANCE",
  "status": "WAITING",
  "type": "COLLISION",
  "severity": "SERIOUS",
  "injured": true,
  "description": "text",
  "latitude": 7.209,
  "longitude": 79.839,
  "distanceKm": 1.2,
  "acceptedAt": null,
  "doneAt": null
}
```

### Dispatch rules

- AMBULANCE if injured, or severity is SERIOUS or CRITICAL.
- FIRE if the type is FIRE or ROLLOVER.
- POLICE if the type is COLLISION, PEDESTRIAN, ROLLOVER or MOTORCYCLE,
  or severity is CRITICAL.
- If nothing matches, POLICE.

The search tries 10 km, then 25 km, then 50 km, and stops at the first radius
that finds an available service. It alerts up to 3 nearest per type.
Escalation only covers needs still WAITING, uses 25 km then 50 km, and skips
services that were already alerted.

### Live messages

Dispatch sends a `new_accident` alert to each chosen service, and accept and
status changes send `need_update` and `status_update` to the public map.
Delivery (WebSocket, with the SMS fallback) is handled by `AlertService`
(see the realtime section). The dashboard also reloads pending cases every
15 seconds, so nothing is missed while disconnected.
The messages carry the real values:
- `need_update`: `{event, id, serviceType, status}` where `status` is the new need status
  (ACCEPTED, ON_THE_WAY, ARRIVED or DONE).
- `status_update`: `{event, id, status}` where `status` is the new accident status
  (IN_PROGRESS when the first need is accepted, RESOLVED when all needs are DONE).
