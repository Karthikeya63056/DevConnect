# DevConnect — Lab 01 (Spring Boot)

**Group:** Group A
**Starter repository:** https://github.com/ayushsharmasst/DevConnect-2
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
| Database | PostgreSQL 18 (JDBC driver 42.x via `org.postgresql:postgresql`) |
| Build | Maven Wrapper (`mvnw.cmd` / `./mvnw`) |
| Base package | `com.devconnect.DevConnect` (unchanged) |

## 2. Project structure

```
src/main/java/com/devconnect/DevConnect
├── controller/        DeveloperController, ProjectController, SkillController*, HealthController
├── dto/
│   ├── ErrorResponseDTO
│   ├── developer/     Create/Update/Patch request DTOs, DeveloperResponseDTO, DeveloperSummaryDTO
│   ├── project/       Create/Update/Patch request DTOs, ProjectResponseDTO
│   └── skill/         SkillResponseDTO
├── exception/         ResourceNotFoundException, DuplicateResourceException, GlobalExceptionHandler
├── model/             Developer, Skill, Project, ProjectMember, ProjectMemberRole (group model, bugs fixed)
├── repository/        DeveloperRepository, ProjectRepository, SkillRepository
└── service/
    ├── DeveloperService, ProjectService, SkillService
    └── Impl/          DeveloperServiceImpl, ProjectServiceImpl, SkillServiceImpl
src/main/resources/    application.properties, data.sql (idempotent skill seed)
postman/               DevConnect-Lab01.postman_collection.json (33 requests, self-checking)
scripts/               verify-api.ps1 (HTTP regression script used for the checks below)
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

**Start the application (PowerShell):**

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

### Developer — base `/api/v1/developers`

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| GET | `/` | – | 200 `DeveloperResponseDTO[]` (`[]` if none) | – |
| GET | `/{id}` | – | 200 `DeveloperResponseDTO` | 404 unknown id |
| GET | `/search?skill={name}` | – | 200 `DeveloperResponseDTO[]` (case-insensitive, `[]` if no match) | – |
| POST | `/` | `CreateDeveloperRequestDTO` | 201 `DeveloperResponseDTO` | 400 invalid body, 404 unknown skillId, 409 duplicate email or phone |
| PUT | `/{id}` | `UpdateDeveloperRequestDTO` | 200 `DeveloperResponseDTO` | 400, 404 id/skillId, 409 duplicate email or phone |
| PATCH | `/{id}` | `PatchDeveloperRequestDTO` | 200 `DeveloperResponseDTO` | 400, 404 id/skillId, 409 duplicate email or phone |

### Project — base `/api/v1/projects`

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| GET | `/` | – | 200 `ProjectResponseDTO[]` (`[]` if none) | – |
| GET | `/{id}` | – | 200 `ProjectResponseDTO` | 404 unknown id |
| GET | `/search?skill={name}` | – | 200 `ProjectResponseDTO[]` (case-insensitive, `[]` if no match) | – |
| GET | `/developers/{id}` | – | 200 `ProjectResponseDTO[]` — projects the developer **owns or is a member of**, deduplicated; `[]` if none | 404 unknown developer id |
| POST | `/` | `CreateProjectRequestDTO` | 201 `ProjectResponseDTO` | 400 invalid body, 404 unknown ownerId or skillId |
| PUT | `/{id}` | `UpdateProjectRequestDTO` | 200 `ProjectResponseDTO` | 400, 404 id / ownerId / skillId |
| PATCH | `/{id}` | `PatchProjectRequestDTO` | 200 `ProjectResponseDTO` | 400, 404 id / ownerId / skillId |

### Supporting endpoints

| Method | Path | Returns |
|---|---|---|
| GET | `/api/v1/skills` | 200 `SkillResponseDTO[]` — read-only catalogue for discovering `skillIds` |
| GET | `/api/v1/skills/{id}` | 200 `SkillResponseDTO` / 404 |
| GET | `/health`, `/api/v1/status` | unchanged from starter |

## 6. DTO contracts

### Request DTOs (Developer)

| Field | Create | Update (PUT) | Patch (PATCH) | Notes |
|---|---|---|---|---|
| `name` | required, 2–100 | required | optional | |
| `email` | required, valid email | required | optional | unique across developers |
| `phoneNumber` | required, E.164 (`+919876543210`) | required | optional | unique across developers |
| `bio` | required, ≤2000 | required | optional | |
| `githubUrl` | optional URL | optional URL | optional URL | nullable column |
| `linkedInUrl` | optional URL | optional URL | optional URL | nullable column |
| `yearsOfExperience` | required, 0–60 | required, 0–60 | optional, 0–60 | nullable column |
| `skillIds` | optional `Long[]` | optional `Long[]`, replaces set | optional `Long[]`, replaces set | unknown ID → 404; duplicates collapsed |

### Request DTOs (Project)

| Field | Create | Update (PUT) | Patch (PATCH) | Notes |
|---|---|---|---|---|
| `projectTitle` | required, ≤150 | required | optional | |
| `description` | required, ≤2000 | required | optional | |
| `githubUrl` | optional URL | optional URL | optional URL | nullable column |
| `ownerId` | required | required | optional | resolved via `DeveloperRepository`; unknown → 404 |
| `skillIds` | optional `Long[]` | optional `Long[]`, replaces stack | optional `Long[]`, replaces stack | resolved via `SkillRepository`; unknown → 404 |

`projectId` / `createdAt` are never accepted from clients.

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
| `createdAt`, `updatedAt` | ISO-8601 string | server-managed |

**`ProjectResponseDTO`** (used for both single and list endpoints)

| Field | Type | Description |
|---|---|---|
| `projectId` | number | server-generated |
| `projectTitle`, `description` | string | |
| `githubUrl` | string \| null | |
| `owner` | `{ id, name }` | bounded `DeveloperSummaryDTO` — no email/phone/skills |
| `techStack` | `SkillResponseDTO[]` | bounded summaries sorted by name |
| `memberCount` | number | number of `ProjectMember` rows; members themselves are not exposed |
| `createdAt` | ISO-8601 string | server-managed |

**`SkillResponseDTO`:** `{ id, name, category }`.

**`ErrorResponseDTO`** (produced by `GlobalExceptionHandler`):
`{ status, error, message, path, timestamp, errors? }` — `errors` (map field → message) only on 400 validation errors.

### PUT vs PATCH semantics

* **PUT** is a full replacement. Required fields must be sent. Nullable fields (`githubUrl`,
  `linkedInUrl`, `yearsOfExperience`, `bio`-equivalent) are written as sent, so omitting one
  **clears** it. `skillIds` replaces the whole set; omitting it (`null` or `[]`) **clears** it.
* **PATCH** is a partial update. Omitted fields are left unchanged. `skillIds` present replaces the
  whole set; `[]` clears it; omitted leaves it unchanged.
* **Explicit `null` in PATCH** is treated **the same as omitted** — the field stays unchanged.
  This is because the PATCH DTO uses plain nullable fields and the service cannot distinguish an
  absent property from JSON `null`. Consequence: **PATCH cannot clear a value**; use PUT for that.
  (Verified: `PATCH {"bio":"…","name":null}` updates `bio` and leaves `name` untouched.)
* `id`, `createdAt`, `updatedAt` are never writable; `createdAt` is preserved on every update and
  `updatedAt` is refreshed by `@PreUpdate`.

### Duplicate / conflict rules

* Developer `email` and `phoneNumber` are unique (existing constraints). Create and update/PATCH
  return **409** when another developer already uses the email or phone.
* The model has no uniqueness rule for projects (no unique constraint, no title rule in the
  starter), so no project-level conflict is invented; project errors are 400 (validation) and
  404 (unknown project, owner or skill).

## 7. Repository methods

| Repository | Method | Kind | Used by |
|---|---|---|---|
| `DeveloperRepository` | `findById`, `findAll`, `save`, `saveAndFlush`, `existsById` | `JpaRepository` | service CRUD |
| | `existsByEmailOrPhoneNumber(email, phone)` | derived | create duplicate check |
| | `findByEmail(email)` | derived | retained from starter |
| | `countOtherDevelopersWithEmailOrPhone(email, phone, developerId)` | JPQL | update/PATCH duplicate check excluding self (explicit brackets so `AND` does not bind tighter than `OR`) |
| | `getDeveloperBySkill(skillName)` | JPQL, `DISTINCT`, `LOWER(s.name) = LOWER(:skillName)` | `GET /developers/search` |
| `ProjectRepository` | `findById`, `findAll`, `save`, `saveAndFlush` | `JpaRepository` | service CRUD |
| | `getProjectsBySkill(skillName)` | JPQL, `DISTINCT` | `GET /projects/search` |
| | `getProjectsByDeveloperId(developerId)` | JPQL, `LEFT JOIN p.members`, `DISTINCT`, owner **or** member, ordered | `GET /projects/developers/{id}` |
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

## 9. Notes on scope

* `GET /api/v1/skills` and `GET /api/v1/skills/{id}` are a read-only addition outside the two
  required modules; without them a client has no way to learn valid `skillIds` because the starter
  has no skill endpoint or seed. No skill write endpoints were added.
* `GET /api/v1/projects/developers/{id}` returns projects where the developer is **owner or a
  member** (`ProjectMember`), deduplicated with `DISTINCT`. A developer ID that does not exist is
  404; an existing developer with no projects is `200 []`.
* `GlobalExceptionHandler` is minimal (404 / 409 / validation 400 / malformed body 400). The lab
  does not require global exception handling beyond returning correct statuses.

## 10. Verification performed

Environment: PostgreSQL 18.3 (local), JDK 25.0.5, Maven 3.10.0, Spring Boot 4.1.2, fresh
`devconnecta` database.

| Check | Command / method | Result |
|---|---|---|
| Compile | `.\mvnw.cmd clean compile` | BUILD SUCCESS |
| Starter context test | `.\mvnw.cmd test` (with DB env vars) | Tests run: 1, Failures: 0 |
| API matrix on fresh DB | `scripts/verify-api.ps1` (63 assertions covering every endpoint, status code, DTO shape, untouched PATCH fields, PUT replacement, duplicates, unknown IDs, searches) | 63 passed, 0 failed |
| Database inspection | `psql` queries on `developers`, `developer_skills`, `projects`, `project_tech_stack`, `skills` | rows match API results; 10 skills; 0 bogus duplicates |
| Restart persistence | stopped the app, started it again, re-read developers, projects, skills | 2 developers, 2 projects, 10 skills unchanged (seed idempotent); `createdAt` values from the first run retained |
| JSON shape | inspected raw responses | no recursive entity fields (`projectsOwned`, `projectsEnrolled`, `members`, `developers` never appear); skills/owner appear only as bounded summaries |

Postman collection: `postman/DevConnect-Lab01.postman_collection.json` — 33 requests in 3 folders
(Skills, Developer, Project), each with a test script asserting the expected status code and key
payload facts, and capturing `developerId` / `projectId` as collection variables. It assumes a
**fresh** database (seed skill IDs 1–10 and Meera = developer 2); if your database already has data,
read the IDs from `GET /api/v1/skills` and adjust the numbered IDs in the collection bodies.

## 11. Incomplete work / known limitations

* No `DELETE` endpoints, no pagination/sorting/filtering, no authentication — none are required by
  the lab.
* No write endpoints for `Skill` or `ProjectMember`; `memberCount` is always derived from existing
  rows (0 for projects created through the API).
* PATCH cannot clear a field to `null` (documented in §6); PUT is the way to clear nullable fields.
* List endpoints map lazy associations inside the transaction, producing N+1 `SELECT`s per
  developer/project. Correct at this scale; not optimised with fetch joins/entity graphs.
* The starter's explicit `spring.jpa.database-platform=…PostgreSQLDialect` is kept; Hibernate 7
  logs a harmless deprecation warning for it at startup.
* The only automated test is the starter's `contextLoads`; behavioural verification is the
  Postman collection and `scripts/verify-api.ps1` (which requires the app running and a fresh DB).
