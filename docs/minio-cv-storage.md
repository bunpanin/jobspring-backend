# CV storage with MinIO

CV uploads use the existing `MinioClient` bean from `MinioConfig`.
`MinioCvFileStorage` is the primary `CvFileStorage` implementation used by `CvServiceImpl`.

## Configuration

Create the private `jobspring-files` bucket before uploading. The backend needs permission to
upload and read objects in that bucket. Configuration uses these existing properties:

```properties
server.port=9090
minio.endpoint=http://localhost:9000
minio.access-key=${MINIO_ACCESS_KEY}
minio.secret-key=${MINIO_SECRET_KEY}
minio.bucket=jobspring-files
```

The environment variable form above keeps credentials outside source code. The storage integration
does not create buckets or contact MinIO during Spring bean initialization.
If Spring Boot runs in a container, use the MinIO service hostname instead of `localhost`.

## Upload with Postman

Request: `POST http://localhost:9090/api/v1/cvs`

Select **Body > form-data**:

| Key | Type | Example |
| --- | --- | --- |
| candidateId | Text | An existing candidate ID, such as `3` |
| file | File | A PDF CV no larger than 10 MB |

Let Postman generate the multipart Content-Type header and boundary.

The backend validates the candidate and file, stores the PDF as `cvs/<UUID>.pdf` in MinIO,
then saves that object key and the original filename in `candidate_cvs`.
Repeated uploads with the same original filename get different object keys.
The response remains the existing CV response, including `viewUrl`.

## Existing endpoints

| Method | Path | Behavior |
| --- | --- | --- |
| POST | `/api/v1/cvs` | Upload a PDF to MinIO and save CV metadata |
| GET | `/api/v1/cvs/candidate/{candidateId}` | List active CVs |
| GET | `/api/v1/cvs/{cvId}/download` | Stream the file with attachment disposition |
| GET | `/api/v1/cvs/{viewToken}/view` | Stream the PDF inline using the returned view URL |
| PATCH | `/api/v1/cvs/{cvId}/primary` | Select the primary CV |
| DELETE | `/api/v1/cvs/{cvId}` | Soft-delete the database record |

The bucket stays private; view and download requests pass through the backend's existing routes.
Their existing access rules are preserved. Object storage does not add candidate authentication.

## Existing files and errors

- Existing bare filenames continue to load from `app.cv.storage-directory` (default `uploads/cvs`).
  Keep that directory if old CV records still reference local files.
- New records with `cvs/` keys load only from MinIO. A failed MinIO read never returns a local file instead.
- Missing MinIO objects return HTTP 404.
- Upload failures, missing buckets, permission errors and other MinIO read failures return HTTP 502.
- Deletion remains a soft delete. The object stays stored, matching the prior local-file behavior.
- MinIO-backed view and download responses stream the full file. HTTP Range / partial-content
  responses are not implemented by this adapter.
- The V1 and V2 extraction endpoints keep their existing extraction behavior.

## Verification

`MinioCvFileStorageTest` uses a mocked MinIO client and temporary local files. It covers uploaded
bytes and metadata, unique keys, stream closure, legacy reads, missing objects, storage errors,
invalid paths and Spring bean selection. No running MinIO, database, Ollama or backend is needed.

Run the focused checks from the project directory:

```bash
./gradlew --no-daemon -I gradle/minio-storage-tests.gradle test
```

This optional init script selects the storage and CV flow test sources. It leaves the normal test
task unchanged when omitted. The existing full suite has unrelated compilation errors involving
removed `createdBy`, job-level `status`, and older CV fields; those are outside this integration.
