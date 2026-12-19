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
both endpoints using simulated Spring Security users and an in-memory H2 database.
