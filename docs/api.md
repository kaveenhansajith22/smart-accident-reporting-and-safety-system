# API contract
Copy sections 5 to 9 of the project brief here during Stage 0.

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
