# Company API: Postman samples

Base URL: `http://localhost:9090/api/v1/Company` (capital `C`).

Use **Body > raw > JSON** with `Content-Type: application/json` for POST and PUT.
Use no body for GET and DELETE. Replace sample company ID `1` with the ID returned by create.

## Endpoints

| Method | Path | Result |
| --- | --- | --- |
| POST | `/api/v1/Company` | Create a company, HTTP 201 |
| POST | `/api/v1/Company/multiple` | Create a JSON array of companies, HTTP 201 |
| GET | `/api/v1/Company` | List active companies, newest ID first |
| GET | `/api/v1/Company/{id}` | Get an active company |
| GET | `/api/v1/Company/user/{userId}` | List active companies for a user |
| PUT | `/api/v1/Company/{id}` | Replace profile fields, HTTP 200 |
| DELETE | `/api/v1/Company/{id}` | Soft-delete a company, HTTP 204 |

## 1. Create

```text
POST http://localhost:9090/api/v1/Company
```

```json
{
  "companyName": "Example Technology",
  "userId": "employer-7",
  "industry": "Information Technology",
  "description": "We develop web applications and backend services.",
  "contactEmail": "hr@example.com",
  "contactNumber": "012345678",
  "website": "https://example.com",
  "address": "Toul Kork",
  "city": "Phnom Penh",
  "country": "Cambodia",
  "logoObjectKey": "company-logos/example.png",
  "companySize": "51-200",
  "foundedYear": 2018
}
```

Expected: **201 Created**. The response includes `companyId`, the profile fields, `userId`,
`createdAt`, and `updatedAt`. Only `companyName` and `userId` are required for creation.

`userId` is a string identifier. The current entity permits multiple companies for the same user.
`logoObjectKey` stores a key for a separately uploaded logo; this JSON endpoint does not upload files.

## 2. Get all

```text
GET http://localhost:9090/api/v1/Company
```

Expected: **200 OK** with an array. Only active companies are returned. No matches returns `[]`.

## 3. Get by ID

```text
GET http://localhost:9090/api/v1/Company/1
```

Expected: **200 OK** with one company, or **404 Not Found** for a missing/deleted company.

## 4. Get by user ID

```text
GET http://localhost:9090/api/v1/Company/user/employer-7
```

Expected: **200 OK** with a list of the user's active companies, newest ID first.
No matching user ID returns an empty array, not an error.

## 5. Update

```text
PUT http://localhost:9090/api/v1/Company/1
```

```json
{
  "companyName": "Example Technology Cambodia",
  "industry": "Software Development",
  "description": "We build software for local and international clients.",
  "contactEmail": "careers@example.com",
  "contactNumber": "098765432",
  "website": "https://example.com",
  "address": "Chamkar Mon",
  "city": "Phnom Penh",
  "country": "Cambodia",
  "logoObjectKey": "company-logos/example-updated.png",
  "companySize": "201-500",
  "foundedYear": 2018
}
```

Expected: **200 OK** with the updated profile.

`PUT` requires `companyName`. Omitted optional fields are cleared. The existing `userId`,
company ID and creation timestamp are preserved; `updatedAt` is refreshed.
Leave `userId` out of the update body.

## 6. Create multiple

```text
POST http://localhost:9090/api/v1/Company/multiple
```

```json
[
  {
    "companyName": "Lotus Software",
    "userId": "employer-7",
    "industry": "Information Technology",
    "city": "Phnom Penh",
    "country": "Cambodia"
  },
  {
    "companyName": "Mekong Design",
    "userId": "employer-8",
    "industry": "Design",
    "city": "Siem Reap",
    "country": "Cambodia"
  }
]
```

Expected: **201 Created** with an array of created companies. All entries are validated before
saving. Empty arrays, null entries, and invalid entries return **400 Bad Request**.

## 7. Delete

```text
DELETE http://localhost:9090/api/v1/Company/1
```

Expected: **204 No Content** with no response body. The row is retained with `isDeleted=true`.
Deleted companies disappear from list/user results, and return HTTP 404 for get, update and repeated delete.

## Validation checks

| Test | Expected result |
| --- | --- |
| Missing or blank `companyName` | HTTP 400 |
| Missing or blank `userId` on create | HTTP 400 |
| Invalid nonempty `contactEmail` | HTTP 400 |
| Company name longer than 150 characters | HTTP 400 |
| Negative or zero `foundedYear` | HTTP 400 |
| Optional fields omitted | Valid |
| Nonpositive numeric company ID | HTTP 400 |

Text fields are trimmed; optional blank values that pass validation become `null`.

## Focused checks

```bash
./gradlew --no-daemon -I gradle/company-tests.gradle test
```

These checks use real Bean Validation, mocked repositories, and MockMvc. They do not require
a running backend, database, MinIO, or Ollama. The optional init script selects Company test
sources without changing the ordinary full test configuration.
