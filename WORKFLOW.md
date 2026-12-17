# OpenPath – Implementation Workflow & Current Progress

This document tracks what has been implemented in `backend/` so far, the exact request/security/exception flow in Mermaid flowchart format, and the remaining steps to complete the platform.

---

## 1. Completed So Far (Steps 1–4)

| Phase | Package / File | What Was Built |
|---|---|---|
| **Project & DB Setup** | `pom.xml`, `.env`, `application.properties`, `db/schema.sql` | Spring Boot `4.2.0` (`com.openpath`), MySQL connection via `.env`, `jjwt` (`0.12.6`), `springdoc` (`3.0.0`), and full SQL schema. |
| **Entities & Enums** | `com.openpath.entity`, `com.openpath.entity.enums` | 9 loosely coupled JPA entities (`Long` FK IDs) + 8 enums (`UserRole`, `ResourceLevel`, `ResourceFormat`, `ResourceStatus`, `ReviewDecision`, `LearningPathStatus`, `EnrollmentStatus`, `ProgressStatus`). |
| **Repositories** | `com.openpath.repository` | 9 Spring Data JPA interfaces (`UserRepository`, `LearningResourceRepository` with `JpaSpecificationExecutor`, `AccessibilityReviewRepository`, `LearningPathRepository`, `PathItemRepository`, `EnrollmentRepository`, `ProgressRepository`, `BookmarkRepository`, `ResourceViewEventRepository`). |
| **Exception Handling** | `com.openpath.exception` | `ApiErrorResponse`, `GlobalExceptionHandler` (`@RestControllerAdvice`), and 5 domain exceptions (`UnauthorizedException`, `ForbiddenOperationException`, `ResourceNotFoundException`, `ConflictException`, `BusinessRuleException`). |
| **JWT & Security** | `com.openpath.security`, `com.openpath.config` | `JwtService`, `JwtAuthenticationFilter` (stateless, zero DB hits per request), `UserPrincipal`, `CustomUserDetailsService` (login), and `SecurityConfig` (CORS, RBAC, JSON `401`/`403`). |
| **DTOs & Auth** | `com.openpath.dto.auth`, `com.openpath.service`, `com.openpath.controller` | `RegisterRequest`, `LoginRequest`, `AuthResponse`, `AuthService` (`register`, `login`), and `AuthController` (`POST /api/auth/register`, `POST /api/auth/login`). |

---

## 2. Implemented Request, Security & Exception Flowchart

```mermaid
flowchart TD
    Req(["Incoming HTTP Request"]) --> Cors["SecurityConfig: CORS & Stateless Filter Chain"]
    Cors --> JwtFilter["JwtAuthenticationFilter.doFilterInternal()"]

    %% JWT Filter Flow
    JwtFilter --> HasBearer{"Header starts with<br/>'Bearer '?"}
    HasBearer -- "No" --> AuthZ["SecurityConfig: Route & Role Check"]
    HasBearer -- "Yes" --> ParseJwt["JwtService.parseClaims(jwt)"]
    ParseJwt -- "Throws JwtException / IllegalArgumentException" --> ClearCtx["SecurityContextHolder.clearContext()"]
    ClearCtx --> AuthZ
    ParseJwt -- "Valid Claims (userId, email, role)" --> BuildPrincipal["Build UserPrincipal (no DB hit)<br/>Set SecurityContext Authentication"]
    BuildPrincipal --> AuthZ

    %% Authorization Gate
    AuthZ -- "Public Route (/api/auth/**, GET /api/resources/**, Swagger)" --> Ctrl
    AuthZ -- "Missing/Invalid Auth" --> EntryPt["AuthenticationEntryPoint -> ApiErrorResponse"]
    EntryPt --> R401(["401 Unauthorized"])
    AuthZ -- "Wrong Role (e.g. LEARNER on POST /api/resources)" --> Denied["AccessDeniedHandler -> ApiErrorResponse"]
    Denied --> R403A(["403 Forbidden"])

    %% Controller & Validation Flow
    AuthZ -- "Authorized" --> Ctrl["REST Controller (@Valid DTO)"]
    Ctrl -- "Throws MethodArgumentNotValidException" --> GEH_400["GlobalExceptionHandler.handleValidation()"]
    Ctrl -- "Throws ConstraintViolationException / HttpMessageNotReadableException" --> GEH_400B["GlobalExceptionHandler.handleConstraintViolation / handleUnreadableBody()"]
    GEH_400 --> R400(["400 Bad Request + fieldErrors"])
    GEH_400B --> R400

    %% Service & Domain Exceptions Flow
    Ctrl --> Svc["Service Layer (@Transactional) + Repositories"]
    Svc -- "Bad login credentials -> Throws UnauthorizedException" --> GEH_401["GlobalExceptionHandler.handleUnauthorized()"] --> R401
    Svc -- "Ownership check fails -> Throws ForbiddenOperationException" --> GEH_403["GlobalExceptionHandler.handleForbidden()"] --> R403B(["403 Forbidden"])
    Svc -- "Record missing -> Throws ResourceNotFoundException" --> GEH_404["GlobalExceptionHandler.handleNotFound()"] --> R404(["404 Not Found"])
    Svc -- "Duplicate email / enroll / bookmark -> Throws ConflictException" --> GEH_409["GlobalExceptionHandler.handleConflict()"] --> R409(["409 Conflict"])
    Svc -- "Cycle / unmet prereq / bad status -> Throws BusinessRuleException" --> GEH_422["GlobalExceptionHandler.handleBusinessRule()"] --> R422(["422 Unprocessable Entity"])
    Svc -- "Unexpected error -> Exception" --> GEH_500["GlobalExceptionHandler.handleGeneric()"] --> R500(["500 Internal Server Error"])

    Svc -- "Success" --> DB[("MySQL (openpath)")]
    DB --> OK(["200 OK / 201 Created"])
```

---

## 2.1 JWT Authentication & Authorization Flowchart

Detailed end-to-end JWT flow across `controller/`, `dto/auth/`, `service/`, `repository/`, `security/`, `config/`, and `exception/`.

```mermaid
flowchart TD
    %% Registration Flow
    subgraph RegisterFlow["1. Registration Flow (POST /api/auth/register)"]
        R_Req(["Client sends RegisterRequest<br/>(com.openpath.dto.auth)"]) --> R_Ctrl["AuthController.register()<br/>(com.openpath.controller)"]
        R_Ctrl -- "@Valid fails -> MethodArgumentNotValidException" --> R_400["GlobalExceptionHandler.handleValidation()<br/>(com.openpath.exception) -> 400"]
        R_Ctrl --> R_Svc["AuthService.register()<br/>(com.openpath.service)"]
        R_Svc --> R_Exists{"UserRepository.existsByEmail()<br/>(com.openpath.repository)"}
        R_Exists -- "true" --> R_Conf["Throws ConflictException<br/>(com.openpath.exception/ConflictException.java)"]
        R_Conf --> R_409["GlobalExceptionHandler.handleConflict()<br/>(com.openpath.exception) -> 409"]
        R_Exists -- "false" --> R_Save["BCryptPasswordEncoder (SecurityConfig)<br/>+ UserRepository.save() -> MySQL"]
        R_Save --> R_JWT["JwtService.generateToken(UserPrincipal)<br/>(com.openpath.security)"]
        R_JWT --> R_201(["201 Created: AuthResponse<br/>(com.openpath.dto.auth)"])
    end

    %% Login Flow
    subgraph LoginFlow["2. Login Flow (POST /api/auth/login)"]
        L_Req(["Client sends LoginRequest<br/>(com.openpath.dto.auth)"]) --> L_Ctrl["AuthController.login()<br/>(com.openpath.controller)"]
        L_Ctrl -- "@Valid fails -> MethodArgumentNotValidException" --> L_400["GlobalExceptionHandler.handleValidation()<br/>(com.openpath.exception) -> 400"]
        L_Ctrl --> L_Svc["AuthService.login()<br/>(com.openpath.service)"]
        L_Svc --> L_AuthMgr["AuthenticationManager.authenticate()<br/>(com.openpath.config/SecurityConfig.java)"]
        L_AuthMgr --> L_UDS["CustomUserDetailsService.loadUserByUsername()<br/>(com.openpath.security) -> UserRepository.findByEmail()"]
        L_UDS -- "Not found -> UsernameNotFoundException<br/>or bad password -> BadCredentialsException" --> L_Catch["Caught as AuthenticationException in AuthService<br/>Throws UnauthorizedException (com.openpath.exception)"]
        L_Catch --> L_401["GlobalExceptionHandler.handleUnauthorized()<br/>(com.openpath.exception) -> 401"]
        L_UDS -- "Valid credentials" --> L_JWT["JwtService.generateToken(UserPrincipal)<br/>(com.openpath.security)"]
        L_JWT --> L_200(["200 OK: AuthResponse<br/>(com.openpath.dto.auth)"])
    end

    %% Protected Request Flow
    subgraph ProtectedFlow["3. Stateless JWT Request Verification (Any Protected /api/** Route)"]
        P_Req(["Request + Authorization: Bearer &lt;jwt&gt;"]) --> P_Filter["JwtAuthenticationFilter.doFilterInternal()<br/>(com.openpath.security)"]
        P_Filter --> P_Header{"Starts with 'Bearer '?"}
        P_Header -- "No" --> P_Sec["SecurityConfig.securityFilterChain()<br/>(com.openpath.config)"]
        P_Header -- "Yes" --> P_Parse["JwtService.parseClaims(jwt)<br/>(com.openpath.security)"]
        P_Parse -- "Throws JwtException / IllegalArgumentException" --> P_Clear["SecurityContextHolder.clearContext()"]
        P_Clear --> P_Sec
        P_Parse -- "Valid signature & expiry" --> P_Prin["Build UserPrincipal(userId, email, role)<br/>No DB hit -> Set SecurityContextHolder"]
        P_Prin --> P_Sec
        P_Sec -- "Unauthenticated -> AuthenticationEntryPoint" --> P_401["ApiErrorResponse<br/>(com.openpath.exception) -> 401"]
        P_Sec -- "Wrong Role -> AccessDeniedHandler" --> P_403["ApiErrorResponse<br/>(com.openpath.exception) -> 403"]
        P_Sec -- "Authorized" --> P_Next(["Proceed to Target Controller"])
    end
```

---

## 3. Remaining Steps (Roadmap)

1. ~~**Step 4 — DTOs & Authentication**~~ *(Done)*
2. **Step 5 — Resource Catalogue & Discovery (`ResourceService`, `ResourceController`)**
   - `POST /api/resources` (Contributor submits metadata + URL validation).
   - `GET /api/resources` (Public paginated discovery with `JpaSpecificationExecutor` filters + `RESOURCE_VIEW_EVENT` logging).
3. **Step 6 — Accessibility Review & Publication (`AccessibilityReviewService`)**
   - `PATCH /api/resources/{id}/review` (Reviewer approves or requests changes; enforces status transitions).
4. **Step 7 — Learning Paths & Cycle Detection (`LearningPathService`, `LearningPathController`)**
   - `POST /api/learning-paths` and `PathItem` ordering with DFS circular-prerequisite prevention (`BusinessRuleException` → `422`).
5. **Step 8 — Enrollments, Progress & Bookmarks (`EnrollmentService`, `ProgressService`, `BookmarkService`)**
   - `POST /api/learning-paths/{id}/enroll` (`409` on duplicate).
   - `PATCH /api/enrollments/{id}/progress/{itemId}` (ownership check → `403`, prerequisite check → `422`).
   - `POST /api/resources/{id}/bookmarks` (`409` on duplicate).
6. **Step 9 — Analytics & Backend Adapters (`AnalyticsService`, `ReportController`, `com.openpath.adapter`)**
   - `GET /api/reports/accessibility` (language/low-bandwidth/verified coverage, starts vs. completions, separate view counts) + mockable email/storage adapters.
7. **Step 10 — Testing & React Frontend (`frontend/`, Postman, Swagger)**
   - Initialize the React app in `frontend/`, wire Axios + JWT interceptor to the REST APIs, and verify all positive + error scenarios in Postman/JUnit.
