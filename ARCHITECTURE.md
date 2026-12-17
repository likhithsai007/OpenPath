# OpenPath – Inclusive Learning Access Platform: Architecture & Database Design

> **Tagline:** Make learning resources easier to find, access, and complete.  
> **Domain:** Inclusive education · Accessible digital learning (SDG 4 & SDG 10)  
> **Tech Stack:** React (Hooks, React Router, Axios, Bootstrap/MUI, Recharts/Chart.js) · Spring Boot 3.x (Java 17+, Spring Web, Spring Security + JWT, Bean Validation, Spring Data JPA / Hibernate) · MySQL

---

## 1. System Overview & Roles

OpenPath is a resource discovery and learning-path platform built for learners with diverse connectivity, language, device, and accessibility needs. Contributors submit structured learning resources with accessibility metadata, reviewers verify those claims against a structured checklist before publication, and learners discover resources, bookmark them, enroll in ordered learning paths, and track progress.

### User Roles & Modules

| Role | Core Responsibilities |
|---|---|
| **Learner** | Searches and filters resources, sets language/access preferences, bookmarks resources, enrolls in learning paths, and updates item progress. |
| **Content Contributor** | Submits learning resources with metadata and self-reported accessibility attributes; builds ordered learning paths with prerequisites. |
| **Content Reviewer** | Audits submitted resources against the accessibility checklist, approves or requests changes, and views platform access analytics. |

```mermaid
flowchart LR
    L(["Learner"])
    C(["Content Contributor"])
    R(["Content Reviewer"])

    subgraph Modules["Core Platform Modules"]
        M1["Resource Catalogue"]
        M2["Accessibility Review"]
        M3["Personal Discovery"]
        M4["Learning Paths"]
        M5["Progress & Reminders"]
        M6["Learning Access Analytics"]
    end

    C --> M1
    C --> M4
    C --> M2
    R --> M2
    R --> M6
    L --> M3
    L --> M4
    L --> M5

    M1 --> M3
    M2 --> M1
    M4 --> M5
    M5 --> M6
    M1 --> M6
```

---

## 2. Full-Stack Architectural Diagram

The application follows a decoupled **SPA + REST API** architecture. The React frontend communicates exclusively over HTTPS/JSON with the Spring Boot backend using JWT bearer tokens. All external integrations (email reminders, file storage) are isolated behind backend adapters so the browser never holds third-party secret keys.

```mermaid
flowchart TB
    subgraph Users["Platform Users"]
        U1(["Learner"])
        U2(["Content Contributor"])
        U3(["Content Reviewer"])
    end

    subgraph Client["Presentation Tier — Browser (React SPA)"]
        RT["React Router<br/>(Public, Learner, Contributor, Reviewer Views)"]
        UI["Accessible React UI<br/>(Hooks + Bootstrap / Material UI)"]
        CH["Analytics Charts<br/>(Recharts / Chart.js)"]
        AX["Axios HTTP Client<br/>(JWT Bearer Interceptor)"]

        RT --> UI
        UI --> CH
        UI --> AX
    end

    subgraph Backend["Application Tier — Spring Boot 3.x (Java 17+)"]
        SEC["Spring Security<br/>(JWT Filter + RBAC Enforcement)"]
        CTL["REST Controllers<br/>(Bean Validation @Valid + DTOs)"]
        EXC["Global Exception Handler<br/>(400, 401, 403, 404, 409, 422)"]
        SVC["Service Layer (@Transactional)<br/>(Workflow Rules, Ownership & Cycle Checks)"]
        REPO["Spring Data JPA / Hibernate<br/>(Repositories & Entity Mapping)"]
        ADP["Backend Adapters<br/>(Email Reminders / File Storage / Mock)"]

        SEC --> CTL --> SVC --> REPO
        SVC --> ADP
        CTL -. "Errors" .-> EXC
        SVC -. "Domain Errors" .-> EXC
    end

    subgraph Data["Data & Tooling Tier"]
        DB[("MySQL 8.x<br/>Normalized Relational DB")]
        EXT["External Services<br/>(SMTP / Object Storage)"]
        DOCS["OpenAPI / Swagger UI<br/>& Postman Collection"]
    end

    U1 & U2 & U3 --> RT
    AX -- "HTTPS / JSON (JWT)" --> SEC
    REPO -- "JDBC / JPA" --> DB
    ADP -. "Server-side only" .-> EXT
    CTL -. "API Spec" .-> DOCS
```

---

## 2.1 End-to-End Application Flowchart

This flowchart illustrates the complete cross-role workflow across **Content Contributors**, **Content Reviewers**, and **Learners**—including validation gates, accessibility verification, prerequisite checks, and analytics separation.

```mermaid
flowchart TD
    Start(["User Opens OpenPath"]) --> Auth{"Authenticated?"}
    Auth -- "No (Public)" --> Disc["Browse & Filter Published Resources<br/>(Language, Level, Format, Low-Bandwidth)"]
    Disc --> ViewEvt["Log RESOURCE_VIEW_EVENT<br/>(Tracked separately from progress)"]
    Auth -- "Login / Register" --> JWT["POST /api/auth/login -> Issue JWT"]
    JWT --> Role{"Check User Role"}

    %% Contributor Flow
    Role -- "CONTRIBUTOR" --> SubRes["Submit Resource Metadata,<br/>External URL & Self-Reported Accessibility"]
    SubRes --> ValURL{"Metadata Complete<br/>& Valid URL?"}
    ValURL -- "No (400)" --> SubRes
    ValURL -- "Yes" --> StatusSub["Resource Status = SUBMITTED"]
    Role -- "CONTRIBUTOR" --> BuildPath["Create Learning Path & Add PathItems"]
    BuildPath --> CycleChk{"Circular Prerequisite<br/>or Self-Reference?"}
    CycleChk -- "Yes (422)" --> BuildPath
    CycleChk -- "No" --> SavePath["Save Path & Ordered Items"]

    %% Reviewer Flow
    StatusSub --> RevQueue["Reviewer Inspects Approval Queue"]
    Role -- "REVIEWER" --> RevQueue
    RevQueue --> Checklist["Verify Accessibility Checklist<br/>(Captions, Keyboard, Alt Text, Contrast, Format)"]
    Checklist --> Decision{"Reviewer Decision"}
    Decision -- "CHANGES_REQUESTED" --> FixRes["Contributor Updates & Resubmits"]
    FixRes --> StatusSub
    Decision -- "APPROVED" --> Publish["Resource Status = PUBLISHED"]
    Publish --> Disc

    %% Learner Flow
    Role -- "LEARNER" --> LDisc["Discover Published Resources"]
    LDisc --> Bmk["Bookmark Resource<br/>(POST /bookmarks -> 201 or 409)"]
    LDisc --> Enroll["Enroll in Learning Path<br/>(POST /enroll -> 201 or 409)"]
    Enroll --> UpdProg["Complete PathItem<br/>(PATCH /progress/{itemId})"]
    UpdProg --> OwnChk{"Enrolled Learner<br/>& Prereq Completed?"}
    OwnChk -- "No (403 / 422)" --> UpdProg
    OwnChk -- "Yes" --> MarkDone["PROGRESS = COMPLETED<br/>(+ completed_at)"]

    %% Analytics Flow
    Publish --> Analytics["Access Analytics Dashboard<br/>(Published Coverage, Low-Bandwidth, Starts vs Completions)"]
    Enroll --> Analytics
    MarkDone --> Analytics
    ViewEvt -. "Reported Separately" .-> Analytics
```

---

## 3. Backend Layered Structure

The backend enforces strict separation of concerns across `web/controller`, `service`, and `repository` layers. Clients never supply server-derived fields (`ownerId`, `role`, `status`, or audit timestamps).

```mermaid
flowchart TB
    subgraph web["web / controller"]
        AC["AuthController"]
        RC["ResourceController"]
        PC["LearningPathController"]
        EC["EnrollmentController"]
        BC["BookmarkController"]
        RPC["ReportController"]
    end

    subgraph service["service (@Transactional)"]
        RS["ResourceService"]
        RVS["AccessibilityReviewService"]
        PS["LearningPathService<br/>(Prerequisite Cycle Detection)"]
        ES["EnrollmentService"]
        PRS["ProgressService<br/>(Ownership & Prereq Checks)"]
        BS["BookmarkService"]
        AS["AnalyticsService"]
        NS["NotificationService"]
    end

    subgraph repo["repository (Spring Data JPA)"]
        UR["UserRepository"]
        LRR["LearningResourceRepository"]
        ARR["AccessibilityReviewRepository"]
        LPR["LearningPathRepository"]
        PIR["PathItemRepository"]
        ENR["EnrollmentRepository"]
        PGR["ProgressRepository"]
        BKR["BookmarkRepository"]
        RVR["ResourceViewEventRepository"]
    end

    AC --> UR
    RC --> RS
    RC --> RVS
    PC --> PS
    EC --> ES
    EC --> PRS
    BC --> BS
    RPC --> AS

    RS --> LRR
    RS --> RVR
    RVS --> ARR
    RVS --> LRR
    RVS --> NS
    PS --> LPR
    PS --> PIR
    ES --> ENR
    PRS --> PGR
    PRS --> ENR
    BS --> BKR
    AS --> LRR
    AS --> PGR
    AS --> ENR
    AS --> RVR
```

---

## 4. Frontend Structure

```mermaid
flowchart LR
    Router["React Router"]

    Router --> Pub["Public Routes"]
    Router --> Learner["Learner Routes"]
    Router --> Contrib["Contributor Routes"]
    Router --> Rev["Reviewer Routes"]

    Pub --> P1["Resource Discovery<br/>(Language, Level, Format, Low-Bandwidth Filters)"]
    Pub --> P2["Resource Detail<br/>(Metadata, Accessibility & Access Options)"]
    Pub --> P3["Login / Register"]

    Learner --> L1["Learner Dashboard<br/>(Active Paths, Progress & Bookmarks)"]
    Learner --> L2["Path Detail & Enrollment"]

    Contrib --> C1["Resource Submission Form"]
    Contrib --> C2["Learning Path Builder"]

    Rev --> R1["Approval Queue"]
    Rev --> R2["Accessibility Checklist Review"]
    Rev --> R3["Access Analytics Dashboard<br/>(Language, Low-Bandwidth & Completions)"]
```

---

## 5. Database Design: ER Diagram (Mermaid)

The relational schema is normalized for MySQL with explicit primary keys (`PK`), foreign keys (`FK`), unique constraints (`UK`), and audit timestamps.

> **Design Highlights:**
> - **Separate review records:** `LEARNING_RESOURCE` holds self-reported accessibility attributes; `ACCESSIBILITY_REVIEW` holds the reviewer's verified checklist and decision (`1` to `0..1`).
> - **Enrollment-scoped progress:** `PROGRESS` is linked to `ENROLLMENT` and `PATH_ITEM`, allowing multiple learners to follow the same `LEARNING_PATH` independently.
> - **Separate view tracking:** `RESOURCE_VIEW_EVENT` records views separately so analytics never conflate a resource view with meaningful progress or completion.

```mermaid
erDiagram
    USER ||--o{ LEARNING_RESOURCE : "contributes"
    USER ||--o{ ACCESSIBILITY_REVIEW : "reviews"
    USER ||--o{ LEARNING_PATH : "creates"
    USER ||--o{ ENROLLMENT : "enrolls as learner"
    USER ||--o{ BOOKMARK : "saves"
    USER ||--o{ RESOURCE_VIEW_EVENT : "generates"

    LEARNING_RESOURCE ||--o| ACCESSIBILITY_REVIEW : "has 0..1"
    LEARNING_RESOURCE ||--o{ PATH_ITEM : "referenced by"
    LEARNING_RESOURCE ||--o{ BOOKMARK : "bookmarked in"
    LEARNING_RESOURCE ||--o{ RESOURCE_VIEW_EVENT : "viewed in"

    LEARNING_PATH ||--o{ PATH_ITEM : "contains"
    LEARNING_PATH ||--o{ ENROLLMENT : "has"

    PATH_ITEM |o--o{ PATH_ITEM : "prerequisite of"

    ENROLLMENT ||--o{ PROGRESS : "tracks"
    PATH_ITEM ||--o{ PROGRESS : "measured in"

    USER {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        enum role "LEARNER, CONTRIBUTOR, REVIEWER"
        varchar preferred_language
        boolean reminder_opt_in "optional enhancement"
        timestamp created_at
        timestamp updated_at
    }

    LEARNING_RESOURCE {
        bigint id PK
        bigint contributor_id FK
        varchar title
        varchar topic
        varchar language
        enum level "BEGINNER, INTERMEDIATE, ADVANCED"
        enum format "VIDEO, AUDIO, PDF, ARTICLE, INTERACTIVE"
        int duration_minutes
        varchar url "validated external link"
        decimal file_size_mb
        boolean low_bandwidth
        json accessibility_attrs "self-reported until reviewed"
        enum status "DRAFT, SUBMITTED, CHANGES_REQUESTED, APPROVED, PUBLISHED"
        timestamp created_at
        timestamp updated_at
    }

    ACCESSIBILITY_REVIEW {
        bigint id PK
        bigint resource_id FK "UK (one review per resource)"
        bigint reviewer_id FK
        json checklist_json "captions, keyboard, alt_text, contrast, doc_format"
        enum decision "APPROVED, CHANGES_REQUESTED"
        text comments
        timestamp reviewed_at
    }

    LEARNING_PATH {
        bigint id PK
        bigint creator_id FK
        varchar title
        text description
        enum status "DRAFT, PUBLISHED"
        timestamp created_at
        timestamp updated_at
    }

    PATH_ITEM {
        bigint id PK
        bigint path_id FK "UK with sequence_no"
        bigint resource_id FK
        int sequence_no "UK with path_id"
        bigint prerequisite_item_id FK "nullable self-FK"
    }

    ENROLLMENT {
        bigint id PK
        bigint path_id FK "UK with learner_id"
        bigint learner_id FK "UK with path_id"
        timestamp enrolled_at
        enum status "ACTIVE, COMPLETED, DROPPED"
    }

    PROGRESS {
        bigint id PK
        bigint enrollment_id FK "UK with path_item_id"
        bigint path_item_id FK "UK with enrollment_id"
        enum status "NOT_STARTED, IN_PROGRESS, COMPLETED"
        timestamp completed_at "nullable"
    }

    BOOKMARK {
        bigint id PK
        bigint learner_id FK "UK with resource_id"
        bigint resource_id FK "UK with learner_id"
        timestamp created_at
    }

    RESOURCE_VIEW_EVENT {
        bigint id PK
        bigint resource_id FK
        bigint user_id FK "nullable for anonymous views"
        timestamp viewed_at
    }
```

---

## 6. Database Tables Specification

### 6.1 `USER`
Stores all platform accounts and role assignments.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique user identifier |
| `name` | `VARCHAR(120)` | `NOT NULL` | Display name |
| `email` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Login identifier |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | BCrypt-hashed password |
| `role` | `ENUM` | `NOT NULL` | `LEARNER`, `CONTRIBUTOR`, `REVIEWER` |
| `preferred_language` | `VARCHAR(16)` | `NULL` | ISO language code (e.g., `en`, `te`, `hi`) |
| `reminder_opt_in` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Optional email reminder preference |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Audit creation timestamp |
| `updated_at` | `TIMESTAMP` | `NOT NULL` | Audit update timestamp |

---

### 6.2 `LEARNING_RESOURCE`
Stores contributed learning materials and their self-reported metadata.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique resource identifier |
| `contributor_id` | `BIGINT` | `FK -> USER(id)`, `NOT NULL` | Submitting contributor |
| `title` | `VARCHAR(255)` | `NOT NULL` | Resource title |
| `topic` | `VARCHAR(120)` | `NOT NULL` | Subject / category |
| `language` | `VARCHAR(16)` | `NOT NULL` | Content language code |
| `level` | `ENUM` | `NOT NULL` | `BEGINNER`, `INTERMEDIATE`, `ADVANCED` |
| `format` | `ENUM` | `NOT NULL` | `VIDEO`, `AUDIO`, `PDF`, `ARTICLE`, `INTERACTIVE` |
| `duration_minutes` | `INT` | `NOT NULL` | Estimated duration (`> 0`) |
| `url` | `VARCHAR(1024)` | `NOT NULL` | Validated external URL (no ownership claimed) |
| `file_size_mb` | `DECIMAL(8,2)` | `NULL` | Download size in MB |
| `low_bandwidth` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Suitable for low-bandwidth devices |
| `accessibility_attrs` | `JSON` | `NOT NULL` | Self-reported accessibility flags until reviewed |
| `status` | `ENUM` | `NOT NULL DEFAULT 'DRAFT'` | `DRAFT`, `SUBMITTED`, `CHANGES_REQUESTED`, `APPROVED`, `PUBLISHED` |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Audit creation timestamp |
| `updated_at` | `TIMESTAMP` | `NOT NULL` | Audit update timestamp |

**Recommended Indexes:** Composite index on `(status, language, level, format, low_bandwidth)` for paginated discovery filtering.

---

### 6.3 `ACCESSIBILITY_REVIEW`
Stores the reviewer's verification record for a resource (`0..1` per resource).

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique review identifier |
| `resource_id` | `BIGINT` | `FK -> LEARNING_RESOURCE(id)`, `UNIQUE`, `NOT NULL` | Reviewed resource |
| `reviewer_id` | `BIGINT` | `FK -> USER(id)`, `NOT NULL` | Reviewing user (`REVIEWER` role) |
| `checklist_json` | `JSON` | `NOT NULL` | Captions/transcript, keyboard nav, alt text, contrast, document format |
| `decision` | `ENUM` | `NOT NULL` | `APPROVED`, `CHANGES_REQUESTED` |
| `comments` | `TEXT` | `NULL` | Reviewer feedback |
| `reviewed_at` | `TIMESTAMP` | `NOT NULL` | Timestamp of latest review |

---

### 6.4 `LEARNING_PATH`
Represents a curated collection of ordered learning resources.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique path identifier |
| `creator_id` | `BIGINT` | `FK -> USER(id)`, `NOT NULL` | Contributor who created the path |
| `title` | `VARCHAR(255)` | `NOT NULL` | Path title |
| `description` | `TEXT` | `NULL` | Path summary and goals |
| `status` | `ENUM` | `NOT NULL DEFAULT 'DRAFT'` | `DRAFT`, `PUBLISHED` |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Audit creation timestamp |
| `updated_at` | `TIMESTAMP` | `NOT NULL` | Audit update timestamp |

---

### 6.5 `PATH_ITEM`
Ordered steps inside a `LEARNING_PATH`, with optional self-referencing prerequisites.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique item identifier |
| `path_id` | `BIGINT` | `FK -> LEARNING_PATH(id)`, `NOT NULL` | Parent learning path |
| `resource_id` | `BIGINT` | `FK -> LEARNING_RESOURCE(id)`, `NOT NULL` | Linked learning resource |
| `sequence_no` | `INT` | `NOT NULL` | Display order (`UNIQUE(path_id, sequence_no)`) |
| `prerequisite_item_id` | `BIGINT` | `FK -> PATH_ITEM(id)`, `NULL` | Optional prerequisite item in the **same** path |

---

### 6.6 `ENROLLMENT`
Tracks a learner's enrollment in a learning path.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique enrollment identifier |
| `path_id` | `BIGINT` | `FK -> LEARNING_PATH(id)`, `NOT NULL` | Enrolled learning path |
| `learner_id` | `BIGINT` | `FK -> USER(id)`, `NOT NULL` | Enrolled learner (`UNIQUE(path_id, learner_id)` -> `409` on duplicate) |
| `enrolled_at` | `TIMESTAMP` | `NOT NULL` | Enrollment timestamp |
| `status` | `ENUM` | `NOT NULL DEFAULT 'ACTIVE'` | `ACTIVE`, `COMPLETED`, `DROPPED` |

---

### 6.7 `PROGRESS`
Tracks per-item completion for a specific enrollment.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique progress record identifier |
| `enrollment_id` | `BIGINT` | `FK -> ENROLLMENT(id)`, `NOT NULL` | Parent enrollment |
| `path_item_id` | `BIGINT` | `FK -> PATH_ITEM(id)`, `NOT NULL` | Item in the enrolled path (`UNIQUE(enrollment_id, path_item_id)`) |
| `status` | `ENUM` | `NOT NULL DEFAULT 'NOT_STARTED'` | `NOT_STARTED`, `IN_PROGRESS`, `COMPLETED` |
| `completed_at` | `TIMESTAMP` | `NULL` | Set when status transitions to `COMPLETED` |

---

### 6.8 `BOOKMARK`
Stores learner-saved resources.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique bookmark identifier |
| `learner_id` | `BIGINT` | `FK -> USER(id)`, `NOT NULL` | Learner (`UNIQUE(learner_id, resource_id)` -> `409` on duplicate) |
| `resource_id` | `BIGINT` | `FK -> LEARNING_RESOURCE(id)`, `NOT NULL` | Bookmarked resource |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Creation timestamp |

---

### 6.9 `RESOURCE_VIEW_EVENT`
Separates passive resource views from meaningful progress or completion events for analytics.

| Column | Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Unique event identifier |
| `resource_id` | `BIGINT` | `FK -> LEARNING_RESOURCE(id)`, `NOT NULL` | Viewed resource |
| `user_id` | `BIGINT` | `FK -> USER(id)`, `NULL` | Authenticated user if logged in |
| `viewed_at` | `TIMESTAMP` | `NOT NULL` | View timestamp |

---

## 7. Key Workflows & Business Rules

### 7.1 Resource Publication Workflow (Status-Driven)
A resource cannot be published until required metadata, valid external URL, and reviewer approval are complete.

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Contributor creates
    DRAFT --> SUBMITTED: Required metadata complete + URL valid
    SUBMITTED --> CHANGES_REQUESTED: Reviewer requests changes
    CHANGES_REQUESTED --> SUBMITTED: Contributor resubmits
    SUBMITTED --> APPROVED: Reviewer approves accessibility checklist
    APPROVED --> PUBLISHED: Publication eligibility met
    PUBLISHED --> [*]
```

### 7.2 Authentication & Authorization Flow

```mermaid
sequenceDiagram
    autonumber
    actor U as User
    participant R as React + Axios
    participant F as JWT Filter (Spring Security)
    participant C as Controller
    participant S as Service
    participant DB as MySQL

    U->>R: Submit login credentials
    R->>C: POST /api/auth/login
    C->>S: authenticate(email, password)
    S->>DB: Find user & verify BCrypt hash
    DB-->>S: User + Role
    S-->>C: Signed JWT (with expiry)
    C-->>R: 200 OK (JWT token)
    R->>R: Store & attach Bearer token in Axios

    U->>R: Protected action (e.g., update progress)
    R->>F: Request + Authorization: Bearer <token>
    F->>F: Validate JWT signature & expiry
    alt Missing or invalid token
        F-->>R: 401 Unauthorized
    else Valid token
        F->>C: Authenticated Principal
        C->>S: Invoke service with Principal
        S->>S: Enforce Role & Ownership checks
        alt Unauthorized / Not owner
            S-->>R: 403 Forbidden
        else Authorized
            S->>DB: Persist changes
            S-->>R: 200 OK
        end
    end
```

### 7.3 Learner Progress Update & Ownership Enforcement
`PATCH /api/enrollments/{id}/progress/{itemId}` — Progress can only be updated by the enrolled learner, and only if the item belongs to the enrolled path and its prerequisite (if any) is completed.

```mermaid
sequenceDiagram
    autonumber
    actor L as Learner
    participant API as REST Controller
    participant PS as ProgressService
    participant ER as EnrollmentRepository
    participant PR as ProgressRepository

    L->>API: PATCH progress (JWT)
    API->>PS: updateProgress(enrollmentId, itemId, status, principal)
    PS->>ER: findById(enrollmentId)
    alt Enrollment missing
        ER-->>API: 404 Not Found
    else Enrollment found
        PS->>PS: enrollment.learner == principal?
        alt Not the enrolled learner
            PS-->>API: 403 Forbidden
        else Owner verified
            PS->>PS: Item in enrolled path & prerequisite completed?
            alt Prerequisite not met
                PS-->>API: 422 Unprocessable Entity
            else Valid
                PS->>PR: Save PROGRESS (+ completed_at)
                PR-->>PS: Saved
                PS-->>API: 200 OK
            end
        end
    end
```

### 7.4 Preventing Circular Prerequisites
A learning path cannot contain itself (items reference resources, not paths) or create circular prerequisite chains.

```mermaid
flowchart TD
    A["Create or update PathItem<br/>with prerequisite_item_id"] --> B{"Prerequisite item<br/>in the same path?"}
    B -- No --> X["422 Unprocessable Entity"]
    B -- Yes --> C{"Item == its own<br/>prerequisite?"}
    C -- Yes --> X
    C -- No --> D["Walk prerequisite chain<br/>from new prerequisite (DFS)"]
    D --> E{"Reaches the item<br/>being edited?"}
    E -- Yes --> X
    E -- No --> F["Save inside @Transactional"]
    F --> G["200 / 201 OK"]
```

---

## 8. REST API Specification & Error Contract

| Method | Endpoint | Allowed Role | Purpose | Expected Status |
|---|---|---|---|---|
| `POST` | `/api/resources` | Contributor | Submit resource & self-reported accessibility | `201`, `400` |
| `GET` | `/api/resources?language=te&lowBandwidth=true&page=0` | Public / Auth | Search & filter published resources | `200`, `400` |
| `PATCH` | `/api/resources/{id}/review` | Reviewer | Approve or request changes | `200`, `403` |
| `POST` | `/api/learning-paths` | Contributor | Create ordered learning path | `201`, `400` |
| `POST` | `/api/learning-paths/{id}/enroll` | Learner | Enroll in learning path | `201`, `409` |
| `PATCH` | `/api/enrollments/{id}/progress/{itemId}` | Enrolled Learner | Update step progress | `200`, `403`, `404`, `422` |
| `POST` | `/api/resources/{id}/bookmarks` | Learner | Bookmark a resource | `201`, `409` |
| `GET` | `/api/reports/accessibility` | Reviewer | View accessibility & access analytics | `200`, `403` |

**Global Error Contract:**
- `400 Bad Request` — Bean Validation errors with field-level details.
- `401 Unauthorized` — Missing, expired, or invalid JWT.
- `403 Forbidden` — Insufficient role or failed resource/enrollment ownership check.
- `404 Not Found` — Missing record.
- `409 Conflict` — Duplicate enrollment, duplicate bookmark, or conflicting state.
- `422 Unprocessable Entity` — Semantically invalid operation (e.g., circular prerequisite, unmet prerequisite, invalid status transition).

---

## 9. Analytics & SDG Measurement Rules

Platform analytics directly track SDG 4 (Quality Education) and SDG 10 (Reduced Inequalities) indicators strictly from recorded database events, without overstating educational outcomes:

```mermaid
flowchart LR
    subgraph Events["Recorded Platform Events"]
        E1["RESOURCE_VIEW_EVENT"]
        E2["BOOKMARK created"]
        E3["ENROLLMENT (path start)"]
        E4["PROGRESS = COMPLETED"]
        E5["LEARNING_RESOURCE = PUBLISHED"]
    end

    subgraph Reports["Analytics Reports (Filterable by Date, Status, Category)"]
        R1["Published Resources by Language & Format"]
        R2["Low-Bandwidth Coverage"]
        R3["Verified Accessibility Metadata Coverage"]
        R4["Path Starts vs. Completions"]
    end

    E5 --> R1
    E5 --> R2
    E5 --> R3
    E3 --> R4
    E4 --> R4
    E1 -. "Reported separately (not progress)" .-> R1
```

---

## 10. Deployment & Engineering Practices

```mermaid
flowchart LR
    Dev["Developer<br/>Feature Branches + PRs"] --> Repo["GitHub Repository<br/>(No secrets committed)"]
    Repo --> FE["React Build<br/>Static Hosting"]
    Repo --> BE["Spring Boot JAR<br/>Env-based Config"]
    BE --> DB[("MySQL")]
    FE -- "REST + JWT" --> BE
    BE --> Docs["OpenAPI / Swagger UI"]
    Repo --> PM["Postman Collection<br/>(incl. negative/error cases)"]
    Env[".env / Environment Variables"] -.-> BE
    Env -.-> FE
```
