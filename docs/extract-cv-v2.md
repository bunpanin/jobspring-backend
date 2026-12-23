# ExtractCv v2: Ollama vision

## Flow

Upload PDF → render its pages as PNG images → send ordered images to Ollama → return CV JSON.

Java renders the pages without extracting their text. Ollama reads the page images, so v2 also accepts scanned PDFs. This endpoint does not save a candidate or CV to the database.

## Postman request

```http
POST http://localhost:9090/api/v1/ExtractCv-v2
```

Select **Body → form-data**:

| Key | Type | Value |
| --- | --- | --- |
| `file` | File | Select your CV PDF |

Let Postman generate the multipart Content-Type header and boundary.

## Configuration

V2 uses the existing settings:

```properties
ollama.base-url=http://localhost:11434
ollama.model=qwen3.5:4b
```

The configured Ollama installation and model must support vision/image input. Start the backend and Ollama yourself when ready to test. Automated verification uses in-process HTTP mocks and does not start these services.

## Response

On success, HTTP 200 returns an envelope with `success: true`, a message, and a `data` object containing:

| Field | Description |
| --- | --- |
| `fileName` | Uploaded filename |
| `totalPages` | Number of processed pages |
| `aiData` | Structured CV data |
| `model` | `Ollama` |

`aiData` uses the same sections as v1: `personalInformation`, `workExperiences`, `educations`, `skills`, `languages`, and `references`. V2 does not return `extractedText` or page images.

## Limits and failures

- Maximum upload: 10 MiB, matching the current multipart upload limit.
- Maximum pages: 10. Longer documents are rejected rather than partially processed.
- Pages render at up to 150 DPI, with a maximum dimension of 2500 pixels.
- Maximum total rendered PNG bytes: 32 MiB before base64 encoding.
- HTTP 400: missing/empty/invalid upload or exceeded limits.
- HTTP 422: unreadable or password-protected PDF.
- HTTP 502: Ollama is unavailable or returns invalid CV JSON.
- HTTP 413 can be returned by Spring before the controller if multipart upload limits are exceeded.

V1 remains available at `POST /api/v1/extract-edf` and continues to extract PDF text before calling Ollama. The Java package for v2 is `jobspring_backend.features.Candidates.ExtractCvV2`; Java identifiers cannot contain hyphens.

The implementation is verified with generated PDFs and mocked Ollama responses. Live model accuracy and inference time depend on your model and hardware and were not tested by starting services.

## Verification

The 26 focused v2 and Ollama unit tests pass, including an in-memory bean-wiring check, and production sources compile. Full test-source compilation is currently blocked by existing stale fixtures in:

- `CandidateGetByIdTest`
- `AchievementServiceImplTest`
- `EducationServiceImplTest`
- `EducationLevelServiceImplTest`
- `CvServiceImplTest`
- `CreateWholeCandidateServiceImplTest`

Those failures reference removed fields or older constructors outside the v2 extraction change.
