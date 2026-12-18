# OpenPath: API testing and judge presentation with Postman

Use [OpenPath.postman_collection.json](OpenPath.postman_collection.json) with [OpenPath.local.postman_environment.json](OpenPath.local.postman_environment.json). The collection contains **42 requests**, ordered from registration through publication, learning progress, analytics, and expected errors. It saves each role's JWT and all database IDs automatically.

## 1. Start the database and API

You need Java 17 or newer, Docker Desktop for the supplied MySQL setup, and the [Postman desktop app](https://www.postman.com/downloads/). The frontend is optional for API testing.

In PowerShell, from the project root:

```powershell
cd C:\Users\ryoku\Documents\projects\OpenPath
docker compose up -d mysql
docker compose ps
```

Wait until MySQL is healthy. If you already use a separately configured MySQL database, use its settings instead.

Open a second PowerShell terminal:

```powershell
cd C:\Users\ryoku\Documents\projects\OpenPath\backend
if (!(Test-Path .env)) { Copy-Item .env.example .env }
```

Open `backend/.env` in your editor. Keep existing working database settings. For the supplied Docker configuration, these are:

```dotenv
SERVER_PORT=8081
DB_URL=jdbc:mysql://localhost:3307/openpath?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=openpath_user
DB_PASSWORD=openpath_password
```

Make sure `JWT_SECRET` contains your local signing secret. If setting up a new environment, generate one with:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

Paste the result into `JWT_SECRET` in `.env`. Also set a nonempty `REVIEWER_INVITE_CODE` of your choice in `.env`. You will enter that same invite code in Postman. An existing configured code works; changing it is unnecessary. Keep these values local.

Then, from the **backend directory**, run:

```powershell
.\mvnw.cmd spring-boot:run
```

Keep this terminal open. Wait for `Tomcat started on port 8081` and `Started OpenPathApplication`. A change to `.env` requires restarting the backend. The API imports `.env` relative to its working directory.

Open [Swagger UI](http://localhost:8081/swagger-ui.html) to confirm the server responds. In Postman the base URL will be `http://localhost:8081/api`.

## 2. Import the two files into Postman

1. Open Postman desktop and select a workspace.
2. Click **Import**, then select these two files from this project's `postman` folder:
   - `OpenPath.postman_collection.json`
   - `OpenPath.local.postman_environment.json`
3. Under **Collections**, confirm **OpenPath API - Judge Demo** appears with seven numbered folders.
4. Under **Environments**, open **OpenPath Local**.
5. Leave `baseUrl` as `http://localhost:8081/api` unless your server port differs.
6. Set `reviewerInviteCode` to the **exact** `REVIEWER_INVITE_CODE` from `backend/.env`. Use its local/current value (the field name varies by Postman version). The template marks it as secret; keep it local when sharing the environment.
7. Save, then select **OpenPath Local** in the environment selector at the top right.

Only `baseUrl` and `reviewerInviteCode` belong in this environment. The collection manages the generated emails, tokens, and IDs. Remove old environment/global variables with those same names if you previously created them, because they can override collection values.

## 3. Rehearse by running the entire collection

1. Select the collection's menu and choose **Run collection** (or **Run**).
2. Select **OpenPath Local** and keep **all 42 requests checked in their existing order**.
3. Set **Iterations = 1**. Do not supply a data file. If you want to inspect the generated variables or perform the optional upload afterward, enable **Keep variable values** (also called **Persist variables** in some versions) in the runner's settings.
4. Run locally with the desktop app. If using Postman's web app, select the **Desktop Agent** so requests can reach `localhost`.
5. Start the run and inspect its test results. Every assertion should pass, including requests that intentionally return an error.

The first request generates fresh email addresses and clears previous tokens/IDs. Each complete run creates three new demo accounts, one published article, one published learning path, an enrollment, progress, and notifications. It removes its bookmark at the end; the other demo records remain available for inspection. Use your local demo database.

For another full rehearsal, run the collection again from request **01**. Unique emails prevent duplicate-account failures. When clicking requests manually, do not resend request 01 halfway through: it starts a new run and resets the IDs.

## 4. Present the workflow manually to the judge

For an easy live presentation, start a fresh run by sending requests **01-06**, then continue in numerical order. For each request, show its **method and URL**, **Body** where applicable, the response **status**, the response **JSON**, and the **Test Results** tab. To show the assertions, open **Scripts > Post-response** (called **Tests** in older versions).

The **Authorization** tab already selects the correct role's bearer token. Public requests use **No Auth**. You do not need to paste JWTs or edit IDs between requests.

| Requests | Action and expected result | What to explain |
| --- | --- | --- |
| 01-02 | Register learner: `201`; login: `200` | Registration creates the account; login returns a signed JWT and learner profile. |
| 03-04 | Register contributor: `201`; login: `200` | Contributors can add learning resources and paths. |
| 05-06 | Register invited reviewer: `201`; login: `200` | A reviewer account requires the server's invite code. |
| 07 | `POST /resources` -> `201`, `DRAFT` | The resource includes language, format, duration, bandwidth, and accessibility metadata. |
| 08 | `GET /resources/mine` -> `200` | The contributor can see their draft. |
| 09 | Public `GET /resources/{id}` -> `404` | Drafts are hidden from the public. This rejection is expected. |
| 10 | Premature publication -> `422` | Publication requires an approved accessibility review. |
| 11 | `POST /resources/{id}/submit` -> `200`, `SUBMITTED` | The contributor submits the draft for review. |
| 12 | Reviewer queue -> `200` | The reviewer can find the submitted resource. |
| 13 | `PATCH /resources/{id}/review` -> `200`, `APPROVED` | The reviewer records verified accessibility features and approves the article. Unavailable or inapplicable features can remain `false`. |
| 14 | `POST /resources/{id}/publish` -> `200`, `PUBLISHED` | The approved resource becomes publicly available. |
| 15 | Filtered resource search -> `200` | Language, level, format, duration, and bandwidth filters return this run's resource. |
| 16 | Public resource detail -> `200` | Learners can read the published resource; the API records a view. |
| 17 | `POST /learning-paths` -> `201`, `DRAFT` | The contributor creates an ordered path using the published resource. |
| 18 | Publish path -> `200`, `PUBLISHED` | A path can be published when its resources are published. |
| 19-20 | Public path list/detail -> `200` | The published path exposes readable step titles. |
| 21-22 | Add bookmark: `201`; list: `200` | A learner saves a published resource. |
| 23 | Enroll -> `201`, `ACTIVE` | The learner joins the published path. |
| 24 | Update progress -> `200`, `COMPLETED` | Completion uses the actual path item ID returned at creation. |
| 25-26 | Read progress/enrollments -> `200` | Completion persists; the one-step path's enrollment becomes `COMPLETED`. |
| 27-28 | Read notifications and mark one read -> `200` | Enrollment and completion generate notifications. |
| 29 | Accessibility analytics -> `200` | Report totals include published resources, bandwidth coverage, reviews, starts, completions, and views. |
| 30 | CSV export -> `200`, `text/csv` | The reviewer can download the report. |
| 31-40 | Expected validation/security failures | The API rejects invalid input, missing credentials, forbidden roles, duplicates, and invalid state changes. |
| 41-42 | Delete bookmark: `204`; empty list: `200` | Removing a saved resource persists, and `204` correctly has no response body. |

Show the successful flow first, then explain the expected failures. A red HTTP status in a response does not mean the test failed: its assertion should be green when that error is expected.

## 5. Explain the error tests

| Request | Expected status | Reason |
| --- | --- | --- |
| 31 | `400 Bad Request` | Invalid email; the response includes `fieldErrors.email`. Login checks that a password is present; password length is validated at registration. |
| 32 | `401 Unauthorized` | Wrong password for an existing learner. |
| 33 | `401 Unauthorized` | Protected bookmarks endpoint called without a token. |
| 34 | `403 Forbidden` | A learner token cannot open the reviewer queue. |
| 35 | `403 Forbidden` | Reviewer registration without an invite code. |
| 36 | `409 Conflict` | An account already exists for the same email. |
| 37 | `409 Conflict` | The learner already joined this path. |
| 38 | `409 Conflict` | The learner already bookmarked this resource. |
| 39 | `422 Unprocessable Entity` | A published resource cannot be submitted again as a draft. |
| 40 | `404 Not Found` | The requested resource does not exist. |

Suggested explanation: "A 401 means authentication is missing or invalid. A 403 means access is forbidden, including a valid account using the wrong role. A 409 prevents duplicate data. A 422 rejects an action that violates the workflow."

## 6. Show how automatic tests and variables work

Open request **07**, then **Scripts > Post-response**. Its assertions check `201`, JSON content, `DRAFT`, and a valid returned ID. It also saves that ID:

```javascript
pm.collectionVariables.set('resourceId', String(body.id));
```

The `body` variable is defined above that line in the included script. Subsequent URLs use `{{resourceId}}`. Login requests similarly save `learnerToken`, `contributorToken`, and `reviewerToken`. The path creation response saves `pathId` and `itemId`, and enrollment saves `enrollmentId`.

Explain that `resourceId`, `pathId`, `itemId`, and `enrollmentId` identify different records and are captured from real responses. They must not all be assumed to equal `1`.

The request payloads use valid JSON. `accessibilityAttrs` and `checklistJson` are JSON-encoded **strings** because that is the API contract. The collection handles their escaping already.

## 7. Optional: demonstrate a document upload

Do this **after** the main run so it does not overwrite its resource variables. The automated 42-request collection uses an external article and does not require a local file.

1. Create a new request named **Optional - upload CSV** and save it inside a **separate collection** so it does not get added to the 42-request runner.
2. Use `POST http://localhost:8081/api/resources/upload` (or the actual `baseUrl` plus `/resources/upload`).
3. Open the main collection's **Variables** tab, copy the current `contributorToken`, and use it as this new request's **Authorization > Bearer Token**. Separate collections do not share collection variables.
4. In **Body**, select **form-data** and enter these rows:

| Key | Type | Value |
| --- | --- | --- |
| `file` | File | Select `postman/fixtures/openpath-demo.csv` from this project. |
| `title` | Text | `Accessible CSV demo` |
| `topic` | Text | `Web` |
| `language` | Text | `en` |
| `level` | Text | `BEGINNER` |
| `format` | Text | `CSV` |
| `durationMinutes` | Text | `5` |
| `lowBandwidth` | Text | `true` |
| `accessibilityAttrs` | Text | `{"captions":true,"keyboardNavigation":true,"altText":true,"contrast":true,"documentFormat":true}` |

5. Let Postman generate `Content-Type: multipart/form-data` with its boundary; remove any manually entered JSON Content-Type header.
6. Click **Send**. Expect `201`, `status: DRAFT`, `uploadedFile: true`, and `originalFilename: openpath-demo.csv`. Note the returned document's `id`.
7. In the separate collection, create `POST http://localhost:8081/api/resources/<document-id>/submit`, using the contributor bearer token. Send with no body; expect `200`, `SUBMITTED`.
8. Create `PATCH http://localhost:8081/api/resources/<document-id>/review`, using the main collection's current `reviewerToken`. Choose **Body > raw > JSON**:

```json
{
  "decision": "APPROVED",
  "checklistJson": "{\"captions\":true,\"keyboardNavigation\":true,\"altText\":true,\"contrast\":true,\"documentFormat\":true}",
  "comments": "Document accessibility checked for demo"
}
```

9. Send the review; expect `200`, `APPROVED`. Create and send `POST http://localhost:8081/api/resources/<document-id>/publish`, with the reviewer bearer token and no body; expect `200`, `PUBLISHED`.
10. Create `GET http://localhost:8081/api/resources/<document-id>/file` with **No Auth**. Expect `200` and the CSV contents. Use Postman's response save/download control (or **Send and Download**, where available) to save the document.

Replace `<document-id>` with the returned numeric ID, without angle brackets. The API supports PDF, DOC, DOCX, XLS, XLSX, and CSV uploads up to 25 MB. Match the `format` to the selected file.

## 8. A short judge presentation script

"OpenPath provides accessible learning resources. I will demonstrate its API directly with Postman. First, I register and authenticate the three roles. A contributor creates a draft; the reviewer approves its accessibility checklist and publishes it. The public catalogue then finds it using accessibility-related discovery metadata. The contributor publishes a learning path, and a learner saves the resource, enrolls, and completes the step. Finally, I show notifications, reviewer analytics, and CSV export. These expected error tests demonstrate that the API enforces validation, authentication, role permissions, duplicate prevention, and publication rules."

Finish by running the collection once more and showing its passing test summary. Keep a screenshot of a successful local run as backup if presentation time is limited. Avoid displaying the environment editor or full JWT values while presenting.

## 9. Troubleshooting

| Symptom | Fix |
| --- | --- |
| `ECONNREFUSED` on port 8081 | Start the backend, wait for its startup message, and check `baseUrl`. |
| MySQL connection failure | Start Docker Desktop, run Compose, wait for a healthy database, and check port `3307` and the DB credentials in `.env`. |
| Port 8081 already in use | Reuse the running OpenPath server, or stop your previous backend terminal before starting another instance. |
| Reviewer registration returns `403` at request 05 | Match Postman's local `reviewerInviteCode` to `REVIEWER_INVITE_CODE` in the backend configuration; restart the API if you changed it. |
| `{{...}}` remains unresolved | Select the correct collection and environment, then send requests from 01 in order. Remove conflicting old variables. |
| Unexpected `401` on a protected request | Check the role-specific Authorization tab and rerun that role's login. Tokens expire; the default lifetime is 24 hours. |
| Unexpected `403` | Check that the request is using the token for the required role. |
| Unexpected `409` while clicking manually | Registration, enrollment, or bookmarking was already sent. Continue from the saved state or restart the entire demo at 01. |
| Unexpected `422` | Check the resource/path state. Resource publication requires submit, approve, then publish. Paths require published resources. |
| Empty filtered search | Publish the resource first. Request 15 deliberately searches only the current run's unique title. |
| Wrong progress item | Use `itemId` from the learning path response, rather than `resourceId`. |
| Report totals exceed one | Expected: analytics includes existing demo records and prior runs in the report date range. |
| Request 31 fails a test | Check that you imported the updated collection; the error body uses `fieldErrors` and only email is invalidated by this login example. |
| Upload returns `400` or `415` | Use form-data, the exact field names, a File row, and let Postman generate its multipart boundary. |

Do not change a failed test's expected status just to make it pass. Check the request, role, and prerequisite state first.

## Local verification

On December 18, 2026, this collection passed two complete runs against the local Spring Boot/MySQL API using Newman 6.2.1, Postman's command-line collection runner. Each run completed **42 requests and 155 assertions with zero failures**. The runs used different generated accounts, confirming that a fresh full run can be repeated without resetting the database.

The optional CSV example was also checked against the API: upload, anonymous draft-file rejection, submission, approval, publication, and byte-for-byte download all passed. The supplied environment and collection files contain no populated invite code or JWT values. These checks exercised the collection and API; the Postman desktop interface was not operated during this verification.
