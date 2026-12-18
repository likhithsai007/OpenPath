# OpenPath API

Spring Boot REST API for resource discovery, accessibility review, learning paths, enrollment, progress, bookmarks, notifications, and analytics.

Resources can be external HTTP/HTTPS links or uploaded documents. Uploaded resources support PDF, DOC, DOCX, XLS, XLSX, and CSV files up to 25 MB. Files are stored in `UPLOAD_DIR` (default `backend/uploads`) and are served through the resource file endpoint after publication.

## Run locally

1. Start MySQL with `docker compose up -d mysql` (the container is exposed on host port `3307` by default to avoid conflicts with local MySQL installations), or create a database named `openpath` manually, then copy `.env.example` to `.env`.
2. Generate a local JWT secret in PowerShell with `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))` and set it as `JWT_SECRET` in `.env`. The example's database URL, username, and password match the Compose defaults.
3. Run `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`).
4. Open Swagger UI at `http://localhost:8081/swagger-ui.html`.

The schema is also available at `src/main/resources/db/schema.sql`. Hibernate updates the schema in development through `spring.jpa.hibernate.ddl-auto=update`. For a reviewer account, set an administrator-only `REVIEWER_INVITE_CODE` on the server and send that code with the registration request; do not include it in the frontend bundle.

## Verification

`mvnw.cmd test` runs the backend tests against an isolated H2 database. The [Postman walkthrough](../postman/README.md) explains how to import and run the 42-request collection, configure the reviewer invite, and present successful workflows and expected errors to a judge.
