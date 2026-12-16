# DevConnect — Lab 01 (Spring Boot)

**Group:** Group A
**Submitted repository:** https://github.com/Karthikeya63056/DevConnect

Complete Developer and Project modules: DTO-based HTTP boundary, service-layer mapping,
JPA persistence and repository queries (derived methods + custom JPQL) on PostgreSQL.

---

## 1. Tech stack

| Piece | Version |
|---|---|
| Java (source/target) | 17 (`java.version` in `pom.xml`; verified running on JDK 25.0.5) |
| Spring Boot | 4.1.2 — Spring MVC, Spring Data JPA, Bean Validation |
| Hibernate ORM | 7.4.13 |
| Database | PostgreSQL 18 (JDBC driver 42.x via `org.postgresql:postgresql`) at runtime; H2 (test scope, PostgreSQL compatibility mode) for the automated test suite |
| Build | Maven Wrapper (`mvnw.cmd` / `./mvnw`) |
| Base package | `com.devconnect.DevConnect` (unchanged) |

## 2. Project structure

```
src/main/java/com/devconnect/DevConnect
├── controller/        DeveloperController, ProjectController, SkillController*, HealthController
├── dto/
│   ├── ErrorResponseDTO
│   ├── developer/     Create/Update/Patch request DTOs, DeveloperResponseDTO, DeveloperSummaryDTO
│   ├── project/       Create/Update/Patch request DTOs, ProjectMemberRequestDTO,
│   │                  ProjectResponseDTO, ProjectMemberResponseDTO
│   └── skill/         SkillResponseDTO
├── exception/         ResourceNotFoundException, DuplicateResourceException,
│                      RequestValidationException, GlobalExceptionHandler
├── model/             Developer, Skill, Project, ProjectMember, ProjectMemberRole (group model, bugs fixed)
├── repository/        DeveloperRepository, ProjectRepository, SkillRepository
└── service/
    ├── DeveloperService, ProjectService, SkillService
    └── Impl/          DeveloperServiceImpl, ProjectServiceImpl, SkillServiceImpl
src/main/resources/    application.properties, data.sql (idempotent skill seed)
src/test/              DevConnectApiTests (HTTP integration tests), application-test.properties (H2)
postman/               DevConnect-Lab01.postman_collection.json (43 requests, self-checking)
scripts/               run-local.ps1 (one-command local start), verify-api.ps1 (HTTP regression script)
sql/                   create-database.sql
```

\* `SkillController` is a small read-only addition (see §9).

## 3. Database setup

No credentials are committed. `application.properties` reads them from the environment:

| Variable | Required | Default |
|---|---|---|
| `DB_PASSWORD` | **yes** | _(empty)_ |
| `DB_USERNAME` | no | `devconnect_a` |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/devconnecta` |

**Once, as the PostgreSQL superuser** — see `sql/create-database.sql`:

```sql
CREATE ROLE devconnect_a WITH LOGIN PASSWORD '<choose-a-password>';
CREATE DATABASE devconnecta OWNER devconnect_a;
```

e.g. `psql -U postgres -f sql/create-database.sql` (edit the placeholder first), or run the two
statements in pgAdmin. Then use the same password as `DB_PASSWORD`.

**Start with one command (PowerShell, from the repo root):**

```powershell
.\scripts\run-local.ps1
```

It fills the default `DB_USERNAME` / `DB_URL`, prompts for `DB_PASSWORD` with hidden input when
`$env:DB_PASSWORD` is not already set, and runs `mvnw.cmd spring-boot:run`.

**Or start manually (PowerShell):**

```powershell
$env:DB_USERNAME = "devconnect_a"
$env:DB_PASSWORD = "<the-password-you-chose>"
.\mvnw.cmd spring-boot:run
```

Git Bash: `DB_USERNAME=devconnect_a DB_PASSWORD=<password> ./mvnw spring-boot:run`.
The API is then at `http://localhost:8080`.

Hibernate (`spring.jpa.hibernate.ddl-auto=update`) creates the tables on first start:
`developers`, `skills`, `developer_skills`, `projects`, `project_tech_stack`, `project_members`.
`data.sql` runs after Hibernate (deferred init) and inserts the skill catalogue idempotently.

## 4. Seeded skill catalogue

Skills are not a graded module, so they are seeded instead of exposed for writes.
Discover IDs at runtime with `GET /api/v1/skills`. On a **fresh database** the IDs are:

| ID | Skill | Category |
|---|---|---|
| 1 | Java | LANGUAGE |
| 2 | Python | LANGUAGE |
| 3 | TypeScript | LANGUAGE |
| 4 | PostgreSQL | DATABASE |
| 5 | Spring Boot | FRAMEWORK |
| 6 | React | FRAMEWORK |
| 7 | Node.js | RUNTIME |
| 8 | Docker | TOOL |
| 9 | Kubernetes | TOOL |
| 10 | GraphQL | PROTOCOL |

Restarting the app does not duplicate them (`INSERT … WHERE NOT EXISTS`).

## 5. Endpoints

All list endpoints are ordered deterministically by id (developers by `id`, projects by `projectId`),
and all search terms are trimmed and matched case-insensitively. Unknown or malformed request
properties, wrong parameter types and missing/blank `skill` parameters return **400**.

### Developer — base `/api/v1/developers`

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| GET | `/` | – | 200 `DeveloperResponseDTO[]` ordered by `id` (`[]` if none) | – |
| GET | `/{id}` | – | 200 `DeveloperResponseDTO` | 404 unknown id |
| GET | `/search?skill={name}` | – | 200 `DeveloperResponseDTO[]` ordered by `id` (case-insensitive, trimmed, `[]` if no match) | 400 missing/blank `skill` |
| POST | `/` | `CreateDeveloperRequestDTO` | 201 `DeveloperResponseDTO` + `Location: /api/v1/developers/{id}` | 400 invalid body, 404 unknown skillId, 409 duplicate email (case-insensitive) or phone |
| PUT | `/{id}` | `UpdateDeveloperRequestDTO` | 200 `DeveloperResponseDTO` | 400, 404 id/skillId, 409 duplicate email or phone |
| PATCH | `/{id}` | `PatchDeveloperRequestDTO` | 200 `DeveloperResponseDTO` | 400, 404 id/skillId, 409 duplicate email or phone |

### Project — base `/api/v1/projects`

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| GET | `/` | – | 200 `ProjectResponseDTO[]` ordered by `projectId` (`[]` if none) | – |
| GET | `/{id}` | – | 200 `ProjectResponseDTO` | 404 unknown id |
| GET | `/search?skill={name}` | – | 200 `ProjectResponseDTO[]` ordered by `projectId` (case-insensitive, trimmed, `[]` if no match) | 400 missing/blank `skill` |
| GET | `/developers/{id}` | – | 200 `ProjectResponseDTO[]` ordered by `projectId` — projects the developer **owns or is a member of**, deduplicated; `[]` if none | 404 unknown developer id |
| POST | `/` | `CreateProjectRequestDTO` | 201 `ProjectResponseDTO` + `Location: /api/v1/projects/{projectId}` | 400 invalid body, 404 unknown ownerId / skillId / member developerId, 409 duplicate member in list |
| PUT | `/{id}` | `UpdateProjectRequestDTO` | 200 `ProjectResponseDTO` | 400, 404 id / ownerId / skillId / member developerId, 409 duplicate member in list |
| PATCH | `/{id}` | `PatchProjectRequestDTO` | 200 `ProjectResponseDTO` | 400, 404 id / ownerId / skillId / member developerId, 409 duplicate member in list |

### Supporting endpoints

| Method | Path | Returns |
|---|---|---|
| GET | `/api/v1/skills` | 200 `SkillResponseDTO[]` — read-only catalogue for discovering `skillIds` |
| GET | `/api/v1/skills/{id}` | 200 `SkillResponseDTO` / 404 |
| GET | `/health`, `/api/v1/status` | unchanged from starter |

## 6. DTO contracts

### Request DTOs (Developer)

Text values are trimmed. Required strings (`name`, `email`, `phoneNumber`, `bio`) must be non-blank;
optional URLs treat blank as "no value" (stored as `null`). `email` is stored lowercase and compared
case-insensitively.

| Field | Create | Update (PUT) | Patch (PATCH) | Notes |
|---|---|---|---|---|
| `name` | required, 2–100 | required | optional | |
| `email` | required, valid email | required | optional | unique across developers (case-insensitive) |
| `phoneNumber` | required, E.164 (`+919876543210`) | required | optional | unique across developers |
| `bio` | required, ≤2000 | required | optional | |
| `githubUrl` | optional URL | optional URL | optional URL | nullable column |
| `linkedInUrl` | optional URL | optional URL | optional URL | nullable column |
| `yearsOfExperience` | optional, 0–60 | optional, 0–60 | optional, 0–60 | nullable column |
| `skillIds` | optional `Long[]` | optional `Long[]`, replaces set | optional `Long[]`, replaces set | unknown ID → 404; null entry, non-positive ID or duplicate ID → 400 |

### Request DTOs (Project)

| Field | Create | Update (PUT) | Patch (PATCH) | Notes |
|---|---|---|---|---|
| `projectTitle` | required, ≤150 | required | optional | |
| `description` | required, ≤2000 | required | optional | |
| `githubUrl` | optional URL | optional URL | optional URL | nullable column |
| `ownerId` | required | required | optional | resolved via `DeveloperRepository`; unknown → 404 |
| `skillIds` | optional `Long[]` | optional `Long[]`, replaces stack | optional `Long[]`, replaces stack | resolved via `SkillRepository`; unknown → 404; malformed/duplicate → 400 |
| `members` | optional array; omitted = `[]` | optional array; omitted = `[]` (clears memberships) | optional; when present replaces the whole list | each entry `{ developerId, role }`; `role` defaults to `CONTRIBUTOR` when omitted; unknown developerId → 404; duplicate developerId in the list → 409; null entry / missing developerId / null or invalid role → 400 |

`projectId`, `createdAt`, `id`, `updatedAt` and any other unknown property are never accepted from
clients: Jackson is configured with `fail-on-unknown-properties=true`, so sending one returns **400**.

### Response DTOs

**`DeveloperResponseDTO`** (used for both single and list endpoints)

| Field | Type | Description |
|---|---|---|
| `id` | number | server-generated |
| `name`, `email`, `phoneNumber`, `bio` | string | profile fields |
| `yearsOfExperience` | number \| null | |
| `githubUrl`, `linkedinUrl` | string \| null | |
| `skills` | `SkillResponseDTO[]` | bounded summaries sorted by name; no inverse entity graph |
| `activeProjectCount` | number | computed: projects owned by this developer |
| `createdAt`, `updatedAt` | ISO-8601 string | server-managed, microsecond precision (matches what the database stores) |

**`ProjectResponseDTO`** (used for both single and list endpoints)

| Field | Type | Description |
|---|---|---|
| `projectId` | number | server-generated |
| `projectTitle`, `description` | string | |
| `githubUrl` | string \| null | |
| `owner` | `{ id, name }` | bounded `DeveloperSummaryDTO` — no email/phone/skills |
| `techStack` | `SkillResponseDTO[]` | bounded summaries sorted by name |
| `members` | `ProjectMemberResponseDTO[]` | bounded summaries `{ developerId, name, role, joinedAt }` sorted by `developerId`; never an entity graph |
| `memberCount` | number | convenience equal to `members.length` |
| `createdAt` | ISO-8601 string | server-managed, microsecond precision |

**`SkillResponseDTO`:** `{ id, name, category }`.

**`ErrorResponseDTO`** (produced by `GlobalExceptionHandler`):
`{ status, error, message, path, timestamp, errors? }` — `errors` (map field → message) only on 400 Bean Validation errors.

### PUT vs PATCH semantics

* **PUT** is a full replacement. Required fields must be sent. Nullable fields (`githubUrl`,
  `linkedInUrl`, `yearsOfExperience` on developer; `githubUrl` on project) are written as sent, so
  omitting one **clears** it. `skillIds` and `members` replace the whole collection; omitting them
  **clears** them. An explicit `null` for `members` is rejected (400); send `[]` to clear.
* **PATCH** is presence-aware: the request DTO records which setters Jackson called, so an omitted
  field (left unchanged) is distinguished from an explicit JSON `null`:
  * explicit `null` **clears** the optional nullable fields — developer `githubUrl`, `linkedInUrl`,
    `yearsOfExperience`; project `githubUrl`;
  * explicit `null` or blank for required fields (`name`, `email`, `phoneNumber`, `bio`,
    `projectTitle`, `description`, `ownerId`) returns **400**;
  * explicit `null` for `skillIds` / `members` returns **400**; send `[]` to clear the collection;
  * `skillIds` / `members` present replace the whole collection; omitted leaves it unchanged.
* A rejected request is atomic: every supplied field is validated and resolved before the managed
  entity is mutated, so e.g. `PATCH {"githubUrl":null,"name":null}` returns 400 and leaves
  `githubUrl` untouched.
* Membership reconciliation (PUT/PATCH with `members`): rows for developers no longer listed are
  removed (orphan removal); developers who remain keep their row, so a role change preserves the
  membership id and original `joinedAt`; new developers get a fresh row.
* `id`, `createdAt`, `updatedAt`, `projectId` are never writable; `createdAt` is preserved on every
  update and `updatedAt` is refreshed by `@PreUpdate`.

### Duplicate / conflict rules

* Developer `email` (case-insensitive) and `phoneNumber` are unique (existing constraints). Create,
  PUT and PATCH return **409** when another developer already uses the email or phone. Updating a
  developer with their own values is not a conflict.
* A `members` list containing the same `developerId` twice returns **409** (consistent with the
  `developer_project_uc` unique constraint). `DataIntegrityViolationException` is mapped to 409 as
  a backstop for concurrent races.
* The model has no uniqueness rule for projects (no unique constraint, no title rule in the
  starter), so no project-level title conflict is invented; project errors are 400 (validation),
  404 (unknown project, owner, skill or member developer) and 409 (duplicate member).

## 7. Repository methods

| Repository | Method | Kind | Used by |
|---|---|---|---|
| `DeveloperRepository` | `findById`, `findAll(Sort)`, `save`, `saveAndFlush`, `existsById` | `JpaRepository` | service CRUD (list ordered by `developerId`) |
| | `existsByEmailIgnoreCaseOrPhoneNumber(email, phone)` | derived | create duplicate check (email compared case-insensitively) |
| | `findByEmail(email)` | derived | retained from starter |
| | `countOtherDevelopersWithEmailOrPhone(email, phone, developerId)` | JPQL | update/PATCH duplicate check excluding self (explicit brackets so `AND` does not bind tighter than `OR`) |
| | `getDeveloperBySkill(skillName)` | JPQL, `DISTINCT`, `LOWER(s.name) = LOWER(:skillName)`, `ORDER BY d.developerId` | `GET /developers/search` |
| `ProjectRepository` | `findById`, `findAll(Sort)`, `save`, `saveAndFlush` | `JpaRepository` | service CRUD (list ordered by `projectId`) |
| | `getProjectsBySkill(skillName)` | JPQL, `DISTINCT`, `ORDER BY p.projectId` | `GET /projects/search` |
| | `getProjectsByDeveloperId(developerId)` | JPQL, `LEFT JOIN p.members`, `DISTINCT`, owner **or** member, ordered by `projectId` | `GET /projects/developers/{id}` |
| `SkillRepository` | `findAllById`, `findAll`, `findById` | `JpaRepository` | skill resolution / catalogue |
| | `findByNameIgnoreCase(name)` | derived | available lookup |

## 8. Fixes made to the starter (and why)

| Starter problem | Fix |
|---|---|
| `DeveloperController.getDeveloperById` returned `Optional<Developer>` while the service returned `DeveloperResponseDTO` (compile error) | controller returns `DeveloperResponseDTO` |
| `DeveloperServiceImpl.getDeveloperById` assigned `orElseThrow(...)` to `Optional<Developer>` (compile error) | returns the entity via `findById(...).orElseThrow(ResourceNotFoundException)` |
| `getDeveloperBySkill` JPQL compared the `Skill` entity (`LOWER(s)`) to a string | compares `LOWER(s.name)`, adds `DISTINCT` |
| Unused native query returning `COUNT(*)` as `Optional<Developer>` | removed |
| `ProjectMember.developer/project` mapped as `@ManyToMany` on single-valued fields (invalid mapping, fails at startup) | `@ManyToOne(fetch = LAZY, optional = false)` — same columns and unique constraint |
| `Developer.getActiveProjectCount()` NPE on a new developer (`projectsOwned` null) | collections initialised; null-safe count |
| `DeveloperResponseDTO.from` touched lazy collections outside a transaction | service methods are `@Transactional`; `spring.jpa.open-in-view=false` so mapping is proven to happen inside the service transaction |
| `Project.setTechStack` / `Developer.addSkills` appended instead of replacing (duplicates on every update) | replacement semantics (`clear()` + `addAll`, new `setSkills`) |
| Controllers returned entities and accepted `Map<String,Object>` PATCH bodies | all endpoints take request DTOs and return response DTOs |
| `ErrorResponseDTO` had no getters (serialised as `{}`) | getters added |
| `application.properties` contained a plaintext DB password | replaced by `${DB_PASSWORD:}` / `${DB_USERNAME:…}` / `${DB_URL:…}` |
| `createDeveloper` returned `null` for conflicts and never saved `yearsOfExperience` or skills | throws `DuplicateResourceException` (409); saves all fields and resolves `skillIds` |
| Empty list endpoints answered 404 | consistent `200 []`; 404 only for a missing addressed resource |
| No exception handling, so `ResourceNotFoundException` became 500 | `GlobalExceptionHandler` maps 404 / 409 / 400 |
| Stray imports (`jdk.javadoc.doclet.Reporter`, `javax.swing.text.html.Option`, `ResponseEntity` in service interface) | removed |
| `yearsOfExperience` was `@NotNull` on create/PUT even though the column is nullable | optional on all three request DTOs; the 0–60 range still applies when a value is supplied |
| Timestamps had nanosecond precision in responses but the database stores microseconds, so a 201 response differed from a later GET | `@PrePersist`/`@PreUpdate` truncate to microseconds (`ChronoUnit.MICROS`) |
| PATCH could not distinguish an omitted field from an explicit `null`; unknown JSON fields were silently ignored | PATCH DTOs record supplied fields; explicit `null` clears optional fields and is rejected for required ones; `fail-on-unknown-properties=true` returns 400 |
| `skillIds` silently dropped null entries and collapsed duplicates | null, non-positive and duplicate IDs are rejected with 400 |
| `Project.members` had no orphan removal and no write path through the API | `orphanRemoval=true`; `members` accepted on create/PUT/PATCH with in-place role reconciliation |
| No automated tests beyond the context load | 15 H2-backed HTTP integration tests plus the context test |

## 9. Notes on scope

* `GET /api/v1/skills` and `GET /api/v1/skills/{id}` are a read-only addition outside the two
  required modules; without them a client has no way to learn valid `skillIds` because the starter
  has no skill endpoint or seed. No skill write endpoints were added.
* `GET /api/v1/projects/developers/{id}` returns projects where the developer is **owner or a
  member** (`ProjectMember`), deduplicated with `DISTINCT`. A developer ID that does not exist is
  404; an existing developer with no projects is `200 []`.
* Project memberships are managed through `members` on the project endpoints (there are no separate
  `/members` endpoints). Members are returned as bounded `ProjectMemberResponseDTO` summaries, never
  as entities. `ProjectMemberRole` values are `OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`; a role is a
  label stored on the membership row and is not required to match the project's `owner`.
* `POST /api/v1/developers` and `POST /api/v1/projects` return a `Location` header pointing at the
  created resource URI.
* `GlobalExceptionHandler` maps 404 (`ResourceNotFoundException`), 409 (`DuplicateResourceException`
  and `DataIntegrityViolationException` as a backstop) and 400 (Bean Validation field errors,
  `RequestValidationException`, malformed/missing/unknown-field JSON, wrong path or query parameter
  types, missing request parameters). The lab does not require global exception handling beyond
  returning correct statuses.

## 10. Verification performed

Environment: PostgreSQL 18.3 (local), JDK 25.0.5, Maven 3.10.0, Spring Boot 4.1.2. The automated
test suite runs on in-memory H2 (profile `test`) and needs no database; the HTTP checks below ran
against a fresh `devconnecta` database on PostgreSQL.

| Check | Command / method | Result |
|---|---|---|
| Compile | `.\mvnw.cmd clean compile` | BUILD SUCCESS |
| Automated tests | `.\mvnw.cmd test` (no DB env vars; H2 test profile) | Tests run: 16 (15 `DevConnectApiTests` + 1 context), Failures: 0, Errors: 0 |
| API matrix on fresh PostgreSQL | `scripts/verify-api.ps1` (79 assertions covering every endpoint, status code, `Location` headers, DTO shape, unknown-field and explicit-null handling, untouched PATCH fields, PUT replacement, membership reconciliation, duplicates, unknown IDs, searches) | 79 passed, 0 failed |
| Postman collection | `npx newman run postman/DevConnect-Lab01.postman_collection.json` against a fresh database | 43 requests, 84 assertions, 0 failed |
| Database inspection | `psql` counts on `developers`, `projects`, `skills`, `project_members`, `developer_skills`, `project_tech_stack` | 2 developers, 2 projects, 10 skills, 0 memberships after the final `PATCH {"members":[]}`, join tables consistent with the API |
| Restart persistence | stopped the app, started it again, re-fetched developers, projects, skills | identical responses: 2 developers, 2 projects, 10 skills unchanged (seed idempotent), `createdAt` values retained |
| JSON shape | inspected raw responses | no recursive entity fields (`projectsOwned`, `projectsEnrolled`, `developers`, entity associations never appear); skills/owner/members appear only as bounded summaries |

Postman collection: `postman/DevConnect-Lab01.postman_collection.json` — 43 requests in 3 folders
(Skills, Developer, Project), each with a test script asserting the expected status code and key
payload facts, and capturing `developerId` / `projectId` as collection variables. It assumes a
**fresh** database (seed skill IDs 1–10 and Meera = developer 2); if your database already has data,
read the IDs from `GET /api/v1/skills` and adjust the numbered IDs in the collection bodies.

Automated suite: `src/test/java/com/devconnect/DevConnect/DevConnectApiTests.java` starts the real
application on a random port and drives it over HTTP with `java.net.http.HttpClient` against H2 in
PostgreSQL compatibility mode (`src/test/resources/application-test.properties`). Behavioural
changes should be covered there; `scripts/verify-api.ps1` and the Postman collection remain the
end-to-end checks against PostgreSQL.

## 11. Incomplete work / known limitations

* No `DELETE` endpoints, no pagination/sorting/filtering (lists are always ordered by id), no
  authentication — none are required by the lab.
* `Skill` is read-only (seeded catalogue); there are no separate `/members` endpoints — memberships
  are replaced as a whole list through `members` on project create/PUT/PATCH.
* Memberships are explicit: creating a project does not automatically add the owner to `members`,
  and `role` is stored as sent (it is not validated against the project's `owner`).
* List endpoints map lazy associations inside the transaction, producing N+1 `SELECT`s per
  developer/project. Correct at this scale; not optimised with fetch joins/entity graphs.
* The starter's explicit `spring.jpa.database-platform=…PostgreSQLDialect` is kept; Hibernate 7
  logs a harmless deprecation warning for it at startup.
* The automated suite runs on in-memory H2 in PostgreSQL compatibility mode; the PostgreSQL
  dialects/features actually used are plain JPA DDL plus the same identifier/constraint rules, and
  the HTTP verification script is run against PostgreSQL. `TEST_DATABASE_*` can point the tests at
  a disposable PostgreSQL database, though that path is not part of the recorded results below.
* `scripts/verify-api.ps1` and the Postman collection require the app running against a **fresh**
  database (fixed skill IDs and assumption that the first two developers are Aarav and Meera).
