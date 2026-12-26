# Job API: Postman testing samples

Base URL: `http://localhost:9090/api/v1/Job`

Use capital **J** in `Job`. Create a job first, then use the returned `jobId` in the get, update, and delete URLs. The examples below use `1`; replace it with your actual ID.

## Postman setup

For **POST** and **PUT** requests:

1. Select the HTTP method and paste the URL.
2. Open **Body > raw > JSON**.
3. Paste the matching JSON sample below.
4. Confirm the header is `Content-Type: application/json`.
5. Click **Send**.

For **GET** and **DELETE**, select **Body > none**.

## Creator field (`createdBy`)

`createdBy` is a numeric `Long`, for example `7`. Replace the sample number with the creator identifier you want to record.

| Request | How to use `createdBy` |
| --- | --- |
| POST `/api/v1/Job` | Include `"createdBy": 7` in the create body |
| POST `/api/v1/Job/multiple` | Include a creator value in each job object |
| GET list or get by ID | The response includes the saved creator value |
| PUT `/api/v1/Job/{id}` | Leave `createdBy` out; the original value is preserved |

The field is optional. Omitting it on creation stores `null`. It is currently request-provided metadata; it is not derived from a logged-in user.

## Company assignment (`companyId`)

Creating a job now requires a positive `companyId` for an existing active company.
First create a company using the Company API and use its returned `companyId`.
The samples use IDs `1` and `2`; replace them with your actual company IDs.

Every object in a bulk create request must include its own `companyId`. Missing or nonpositive
company IDs return HTTP 400. A missing or deleted company returns HTTP 404.
Responses include `companyId`, and updates preserve the original company.

## 1. Create one job

```text
POST http://localhost:9090/api/v1/Job
```

Body:

```json
{
  "companyId": 1,
  "jobTitle": "Backend Developer",
  "createdBy": 7,
  "industry": "Information Technology",
  "employmentType": "FULL_TIME",
  "workMode": "ONSITE",
  "contactNumber": "012345678",
  "email": "careers@example.com",
  "province": "Phnom Penh",
  "khan": "Toul Kork",
  "dateline": "2027-01-31",
  "location": "Toul Kork, Phnom Penh",
  "latitude": "11.5564",
  "longitude": "104.9282",
  "salaryType": "MONTHLY",
  "salaryMin": "800.00",
  "salaryMax": "1500.00",
  "currency": "USD",
  "salaryVisible": true,
  "additionalBenefits": [
    "Health insurance",
    "Lunch allowance"
  ],
  "description": "Develop REST APIs using Java, Spring Boot, and PostgreSQL.",
  "requirements": "Experience with Java, REST APIs, SQL, and Git."
}
```

Expected: **201 Created**. The response includes the generated `jobId`, the saved `createdBy`, job details, `createdAt`, and `updatedAt`.

## 2. Get all jobs

```text
GET http://localhost:9090/api/v1/Job
```

Body: **none**.

Expected: **200 OK**, with a JSON array of active jobs ordered by newest ID first. An empty list returns `[]`.

## Get jobs by company

```text
GET http://localhost:9090/api/v1/Job/company/1
```

Body: **none**. Replace `1` with an active company's ID.

Expected: **200 OK** with only that company's non-deleted jobs, newest job ID first.
An existing company with no active jobs returns `[]`. A missing or deleted company returns
**404 Not Found**; a nonpositive company ID returns **400 Bad Request**.

Older jobs without a company reference remain readable through the existing endpoints with
`companyId=null`. They are excluded from company-filtered results until assigned to a company.

## 3. Get one job

```text
GET http://localhost:9090/api/v1/Job/1
```

Body: **none**.

Expected: **200 OK**, with the requested job. A missing or deleted ID returns **404 Not Found**.

## 4. Update a job

```text
PUT http://localhost:9090/api/v1/Job/1
```

Body:

```json
{
  "jobTitle": "Senior Backend Developer",
  "industry": "Information Technology",
  "employmentType": "FULL_TIME",
  "workMode": "HYBRID",
  "contactNumber": "098765432",
  "email": "hr@example.com",
  "province": "Phnom Penh",
  "khan": "Chamkar Mon",
  "dateline": "2027-02-28",
  "location": "Chamkar Mon, Phnom Penh",
  "latitude": null,
  "longitude": null,
  "salaryType": "MONTHLY",
  "salaryMin": "1200.00",
  "salaryMax": "2000.00",
  "currency": "USD",
  "salaryVisible": false,
  "additionalBenefits": [
    "Health insurance",
    "Annual bonus",
    "Training budget"
  ],
  "description": "Design backend services, review code, and mentor junior developers.",
  "requirements": "At least 3 years of Java and Spring Boot experience, with strong SQL knowledge."
}
```

Expected: **200 OK**, with updated job details.

`PUT` replaces the full form. Include every required field. Omitted optional fields are cleared; omitted or null benefits become `[]`. The job ID, original `createdBy`, `companyId`, and creation timestamp are retained. Leave `createdBy` and `companyId` out of the update body.

## 5. Create multiple jobs

```text
POST http://localhost:9090/api/v1/Job/multiple
```

Body: a JSON **array**, not a single object. Optional fields can be omitted.

```json
[
  {
    "companyId": 1,
    "jobTitle": "Frontend Developer",
    "createdBy": 7,
    "industry": "Information Technology",
    "employmentType": "FULL_TIME",
    "workMode": "REMOTE",
    "contactNumber": "012345678",
    "email": "careers@example.com",
    "dateline": "2027-02-15",
    "latitude": null,
    "longitude": null,
    "salaryType": "MONTHLY",
    "salaryMin": "700.00",
    "salaryMax": "1300.00",
    "currency": "USD",
    "salaryVisible": true,
    "additionalBenefits": [
      "Internet allowance"
    ],
    "description": "Build responsive web interfaces using React and TypeScript.",
    "requirements": "Experience with React, TypeScript, HTML, and CSS."
  },
  {
    "companyId": 2,
    "jobTitle": "QA Engineer",
    "createdBy": 8,
    "industry": "Information Technology",
    "employmentType": "FULL_TIME",
    "workMode": "ONSITE",
    "contactNumber": "098765432",
    "email": "hr@example.com",
    "province": "Phnom Penh",
    "khan": "Toul Kork",
    "dateline": "2027-02-28",
    "salaryType": "MONTHLY",
    "salaryMin": "600.00",
    "salaryMax": "1100.00",
    "currency": "USD",
    "salaryVisible": false,
    "additionalBenefits": [],
    "description": "Prepare test plans and validate REST APIs and web applications.",
    "requirements": "Experience with manual testing, Postman, and SQL."
  }
]
```

Expected: **201 Created**, with an array of created jobs. All entries are validated before any are saved. An empty array, null entry, or invalid entry returns **400 Bad Request**.

## 6. Delete a job

```text
DELETE http://localhost:9090/api/v1/Job/1
```

Body: **none**.

Expected: **204 No Content**, with an empty response body.

This sets `isDeleted=true`. The database record remains, but list and read operations exclude it. Calling GET, PUT, or DELETE for the deleted ID returns **404 Not Found**.

## Check that updates preserve the creator

1. Create a job using section 1 with `"createdBy": 7` and note the returned `jobId`.
2. Get that ID and confirm the response has `"createdBy": 7`.
3. Update that ID using the complete body in section 4, which does not send `createdBy`.
4. Confirm both the update response and the next GET response still have `"createdBy": 7`.

## 7. Validation tests

Use the create sample from section 1 and change one value per request:

| Change | Expected status |
| --- | --- |
| Set `jobTitle` to `""` | 400 |
| Set `email` to `"invalid-email"` | 400 |
| Remove `salaryVisible` | 400 |
| Remove `companyId` on create | 400 |
| Use a nonexistent or deleted `companyId` | 404 |
| Omit `createdBy` on create | 201; creator is stored as null |
| Set `createdBy` to `"not-a-number"` | 400 |
| Set `salaryVisible` to `false` | 201; valid input |
| Set `salaryMin` to `"-1.00"` | 400 |
| Set `salaryMin` to `"2000.00"` while max remains `"1500.00"` | 400 |
| Set `salaryMin` to `"800.001"` | 400 |
| Set `dateline` to `"31/01/2027"` | 400 |
| Set `latitude` to `"91"` | 400 |
| Set both coordinates to `null` | 201; valid input |
| Send GET `/api/v1/Job/0` | 400 |

Each successful create test creates a new record with its own ID.

## Field rules

- Create additionally requires `companyId`; update preserves the existing company.

- `createdBy` is an optional numeric `Long` supplied in the create JSON. It is returned in responses and preserved on updates. It is request-provided metadata, not an authenticated identity.
- Required for both create and update: `jobTitle`, `contactNumber`, `email`, `dateline`, `salaryType`, `salaryMin`, `salaryMax`, `currency`, `salaryVisible`, `description`, and `requirements`.
- Keep the spelling `dateline` and use `YYYY-MM-DD`.
- Decimal strings are accepted from the frontend. Responses use JSON numbers.
- Salaries must be nonnegative, with at most 13 integer digits and 2 fractional digits. Maximum salary must be at least the minimum. Zero is valid.
- Latitude ranges from -90 to 90; longitude ranges from -180 to 180. Both are optional.
- Benefits are optional; entries must be nonblank strings of at most 255 characters.
- Text is trimmed, blank optional text becomes `null`, and currency is uppercased.
- `employmentType`, `workMode`, and `salaryType` are currently strings, not restricted enums.

## Focused checks

```bash
./gradlew --no-daemon -I gradle/job-tests.gradle test
```

This optional init script selects the Job service, controller, and entity test sources. Tests use mocked repositories, real Bean Validation, and MockMvc without starting project services. Omitting the init script leaves the ordinary full test configuration unchanged.
