# OpenPath web client

The React client provides public discovery, resource details, authentication, learner dashboard, learning paths, contributor submission, document upload, and reviewer approval screens.

```bash
npm install
copy .env.example .env
npm run dev
```

The API defaults to `http://localhost:8081/api`; set `VITE_API_URL` for another environment. The client uses the JWT returned by the authentication endpoints and sends it through an Axios interceptor.

Reviewer registration is protected by the backend `REVIEWER_INVITE_CODE`; the code is never bundled into the frontend.

Contributors can switch between an external link and an uploaded document from the contribution form. Supported uploads are PDF, DOC, DOCX, XLS, XLSX, and CSV files up to 25 MB.
