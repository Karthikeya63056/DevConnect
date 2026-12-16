<div align="center">

<img src="docs/assets/spring-boot-lab-1-hero.svg" alt="Spring Boot Lab - 1: DevConnect API" width="100%">

<h1>SPRING BOOT LAB - 1</h1>
<h3>DevConnect · Developer &amp; Project API</h3>

<p><b>Connect developers. Discover skills. Build projects.</b></p>

<p>
  <a href="https://www.java.com/"><img alt="Java 17" src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white"></a>
  <a href="https://spring.io/projects/spring-boot"><img alt="Spring Boot 4.1.2" src="https://img.shields.io/badge/Spring_Boot-4.1.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white"></a>
  <a href="https://www.postgresql.org/"><img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-18-4169E1?style=for-the-badge&logo=postgresql&logoColor=white"></a>
  <img alt="Tests: 16 passing" src="https://img.shields.io/badge/Tests-16_passing-22C55E?style=for-the-badge&logo=checkmarx&logoColor=white">
  <img alt="API checks: 79 passing" src="https://img.shields.io/badge/API_checks-79_passing-06B6D4?style=for-the-badge&logo=insomnia&logoColor=white">
</p>

<p>
  <a href="#-get-started">Get started</a> ·
  <a href="#-api-at-a-glance">API</a> ·
  <a href="#-architecture">Architecture</a> ·
  <a href="#-verification">Verification</a>
</p>

</div>

---

## ✦ The idea

DevConnect is a REST API for a developer community. It brings developer profiles, skill discovery,
collaborative projects and project memberships together behind a clear Spring Boot service.

This **Group A Spring Boot Lab - 1** implementation keeps the supplied package and entity model,
and builds the API with request/response DTOs, transactional services, Spring Data JPA and PostgreSQL.

<div align="center">
<img src="docs/assets/devconnect-architecture.svg" alt="DevConnect architecture: HTTP client through controllers, DTOs, services and repositories to PostgreSQL" width="100%">
</div>

## ✧ What you can do

| Explore developers | Build projects | Work with relationships |
|:--|:--|:--|
| Create, retrieve and update developer profiles | Create, retrieve and update projects | Assign a project owner and member roles |
| Search developers by skill | Search projects by tech-stack skill | Find projects a developer owns or belongs to |
| Associate profiles with catalogue skills | Replace project tech stacks | Change a member role while preserving membership history |

### A few details that make the API feel complete

- **Purpose-built DTOs** keep persistence entities behind the service boundary.
- **PUT replaces; PATCH updates supplied fields.** Optional values can be cleared with explicit `null`; use `[]` to clear a collection.
- **Useful relationship summaries** expose an owner or member without serializing an entity graph.
- **Predictable responses** include `Location` headers after creation, deterministic list ordering and consistent error bodies.
- **Ready-to-discover skills** are seeded idempotently and available through a read-only catalogue.

## ⚡ Get started

### Requirements

- Java 17 or newer
- PostgreSQL running locally
- PowerShell on Windows (the Maven Wrapper is included)

### 1. Create the database once

Create a PostgreSQL role and database using your own password. For example, connect as your
PostgreSQL administrator and run:

```sql
CREATE ROLE devconnect_a WITH LOGIN PASSWORD 'choose-a-password';
CREATE DATABASE devconnecta OWNER devconnect_a;
```

### 2. Start DevConnect

From the repository root:

```powershell
.\scripts\run-local.ps1
```

The script uses the defaults `devconnect_a` and `jdbc:postgresql://localhost:5432/devconnecta`.
It prompts for the role password if `DB_PASSWORD` is not already set in your environment.
The API starts at **http://localhost:8080**. Keep this terminal open; press `Ctrl+C` to stop it.

To set the password for the current PowerShell session instead:

```powershell
$env:DB_PASSWORD = "your-database-role-password"
.\scripts\run-local.ps1
```

On startup, Hibernate updates the schema and the application seeds the skill catalogue.

### 3. Make a request

Use a second terminal while the server is running:

```powershell
Invoke-RestMethod http://localhost:8080/health
Invoke-RestMethod http://localhost:8080/api/v1/skills
Invoke-RestMethod http://localhost:8080/api/v1/developers
```

Create a developer:

```powershell
$body = @{
  name = "Riya Shah"
  email = "riya.shah@example.com"
  phoneNumber = "+919811223344"
  bio = "Building thoughtful software with Java."
  yearsOfExperience = 2.5
  skillIds = @(1, 5)
} | ConvertTo-Json

$developer = Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8080/api/v1/developers `
  -ContentType "application/json" `
  -Body $body

$developer
```

Fresh-database skill IDs: **1 Java · 2 Python · 3 TypeScript · 4 PostgreSQL · 5 Spring Boot ·
6 React · 7 Node.js · 8 Docker · 9 Kubernetes · 10 GraphQL**. Use `GET /api/v1/skills` to
discover IDs in your own database.

## ◈ API at a glance

Base URL: `http://localhost:8080`

| Capability | Developer | Project |
|:--|:--|:--|
| Create | `POST /api/v1/developers` | `POST /api/v1/projects` |
| List | `GET /api/v1/developers` | `GET /api/v1/projects` |
| Retrieve | `GET /api/v1/developers/{id}` | `GET /api/v1/projects/{id}` |
| Full replacement | `PUT /api/v1/developers/{id}` | `PUT /api/v1/projects/{id}` |
| Partial update | `PATCH /api/v1/developers/{id}` | `PATCH /api/v1/projects/{id}` |
| Search by skill | `GET /api/v1/developers/search?skill=Java` | `GET /api/v1/projects/search?skill=Java` |
| Projects by developer | — | `GET /api/v1/projects/developers/{id}` |

Supporting endpoints: `GET /api/v1/skills`, `GET /api/v1/skills/{id}`, `GET /health` and
`GET /api/v1/status`.

### Relationships, without the spaghetti

Create or update a project with references by ID:

```json
{
  "projectTitle": "Skill Exchange",
  "description": "A place for developers to learn together.",
  "ownerId": 1,
  "skillIds": [1, 5],
  "members": [
    { "developerId": 2, "role": "CONTRIBUTOR" }
  ]
}
```

Project responses contain bounded summaries:

```json
{
  "owner": { "id": 1, "name": "Riya Shah" },
  "members": [
    {
      "developerId": 2,
      "name": "Dev Patel",
      "role": "CONTRIBUTOR",
      "joinedAt": "2026-12-16T10:15:30.123456"
    }
  ],
  "memberCount": 1
}
```

Member roles: `OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`. A role change keeps the existing
membership row and its `joinedAt`; removing a member removes that relationship.

### Request and response field reference

#### Developer requests

The same editable fields are used by create and PUT; PATCH accepts any subset.

| Field | Type | Create / PUT | PATCH | Description |
|:--|:--|:--|:--|:--|
| `name` | string | Required, 2–100 characters | Optional; `null` or blank returns 400 | Display name |
| `email` | string | Required, valid email | Optional; `null` or blank returns 400 | Trimmed and stored lowercase; unique, case-insensitively |
| `phoneNumber` | string | Required, E.164 format | Optional; `null` or blank returns 400 | Unique developer phone number |
| `bio` | string | Required, up to 2,000 characters | Optional; `null` or blank returns 400 | Developer biography |
| `githubUrl` | URL string or `null` | Optional | Optional; explicit `null` clears it | GitHub profile URL |
| `linkedInUrl` | URL string or `null` | Optional | Optional; explicit `null` clears it | LinkedIn profile URL |
| `yearsOfExperience` | number or `null` | Optional, 0–60 | Optional, 0–60; explicit `null` clears it | Years of experience |
| `skillIds` | array of skill IDs | Optional | Optional; replaces all skills when present | IDs from `GET /api/v1/skills`; use `[]` to clear |

#### Project requests

| Field | Type | Create / PUT | PATCH | Description |
|:--|:--|:--|:--|:--|
| `projectTitle` | string | Required, up to 150 characters | Optional; `null` or blank returns 400 | Project title |
| `description` | string | Required, up to 2,000 characters | Optional; `null` or blank returns 400 | Project description |
| `githubUrl` | URL string or `null` | Optional | Optional; explicit `null` clears it | Project repository URL |
| `ownerId` | number | Required | Optional; `null` returns 400 | Existing developer ID; unknown ID returns 404 |
| `skillIds` | array of skill IDs | Optional | Optional; replaces tech stack when present | IDs from `GET /api/v1/skills`; use `[]` to clear |
| `members` | array of member objects | Optional; omitted means empty | Optional; replaces memberships when present | Each entry has `developerId` and `role`; use `[]` to clear |

Each `members[]` entry uses `developerId` (existing developer ID) and `role`
(`OWNER`, `ADMIN`, `MENTOR` or `CONTRIBUTOR`; omitted role defaults to `CONTRIBUTOR`).
An unknown developer ID returns 404; repeating a developer in one member list returns 409.
Generated IDs and timestamps are response-only fields.

#### Response fields

| Response | Fields | Description |
|:--|:--|:--|
| `DeveloperResponseDTO` | `id`, `name`, `email`, `phoneNumber`, `bio` | Generated ID and developer profile |
|  | `yearsOfExperience`, `githubUrl`, `linkedinUrl` | Optional profile values; may be `null` |
|  | `skills[]` | Skill summaries: `{ id, name, category }` |
|  | `activeProjectCount` | Number of projects owned by this developer |
|  | `createdAt`, `updatedAt` | Server-managed timestamps |
| `ProjectResponseDTO` | `projectId`, `projectTitle`, `description`, `githubUrl` | Generated ID, project details and optional repository URL |
|  | `owner` | Bounded developer summary: `{ id, name }` |
|  | `techStack[]` | Skill summaries: `{ id, name, category }` |
|  | `members[]` | Member summaries: `{ developerId, name, role, joinedAt }` |
|  | `memberCount` | Number of membership summaries returned |
|  | `createdAt` | Server-managed creation timestamp |
| `SkillResponseDTO` | `id`, `name`, `category` | Read-only skill catalogue entry |

Successful create calls return `201 Created`, the response DTO and a `Location` header.
Successful reads and updates return `200 OK`. Validation errors return `400`, missing resources
return `404`, and applicable duplicate conflicts return `409`.

### PUT and PATCH, in one glance

| Request behavior | PUT | PATCH |
|:--|:--|:--|
| Required fields | Send the complete representation | Send only fields to change |
| Omitted optional scalar | Cleared | Left unchanged |
| Explicit `null` for optional scalar | Cleared | Cleared |
| Collection | Replaced; omitted clears it | Replaced when supplied; omitted leaves it |
| Clear a collection | Omit it or send `[]` | Send `[]` |
| Unknown JSON property | `400 Bad Request` | `400 Bad Request` |

## ◉ Architecture

```mermaid
flowchart LR
    C[API Client] -->|JSON request| CTRL[Controllers]
    CTRL -->|Request DTO| SVC[Transactional Services]
    SVC -->|Resolve and map| REPO[Spring Data Repositories]
    REPO --> DB[(PostgreSQL)]
    DB --> REPO
    REPO --> SVC
    SVC -->|Response DTO| CTRL
    CTRL -->|JSON response| C
    SK[Seeded Skill Catalogue] -.-> SVC
```

| Layer | Responsibility |
|:--|:--|
| Controllers | HTTP routes, request validation and response status/headers |
| DTOs | Explicit API contracts for create, PUT, PATCH and response payloads |
| Services | Transactions, relationship resolution, business rules and entity-to-DTO mapping |
| Repositories | CRUD, derived lookups and focused JPQL queries |
| PostgreSQL | Durable relational data and developer/project/skill relationships |

## ⌘ Try the full project

### Automated tests

The integration suite uses an in-memory H2 database; PostgreSQL does not need to be running:

```powershell
.\mvnw.cmd test
```

### HTTP verification script

With the app running against a fresh database:

```powershell
.\scripts\verify-api.ps1
```

The script exercises the live API, including create/update flows, validation, relationships and
error responses.

### Postman

Import [`postman/DevConnect-Lab01.postman_collection.json`](postman/DevConnect-Lab01.postman_collection.json)
into Postman and run the Skills, Developer and Project folders against `http://localhost:8080`.
The collection expects a fresh database so its sample IDs remain predictable.

## ✓ Verification

| Check | Result |
|:--|:--|
| Maven compile | `BUILD SUCCESS` |
| Automated H2 suite | **16 tests passed** |
| PostgreSQL HTTP verification | **79 checks passed** |
| Newman collection run | **43 requests · 84 assertions passed** |
| Restart persistence check | Developers, projects and skills remained available after restart |

### Lab 01 scope status

**All required Developer and Project operations are implemented end to end and verified:** create,
list, retrieve, PUT, PATCH, skill search and projects by developer ID. The DTO boundaries,
relationship resolution, JPA queries, persistence checks, API request collection and setup guide are
included in this repository for review.

## ⛓ Project map

```text
src/main/java/com/devconnect/DevConnect/
├── controller/    HTTP endpoints
├── dto/           Request and response contracts
├── exception/     API error mapping
├── model/         Developer, Project, Skill and membership entities
├── repository/    Spring Data JPA repositories
└── service/       Transactional business logic and DTO mapping

src/test/          H2-backed HTTP integration tests
postman/           Postman collection
scripts/           One-command local runner and API verifier
sql/               PostgreSQL database setup
```

<div align="center">

<sub>Built for Spring Boot Lab - 1 · Group A · <a href="https://github.com/Karthikeya63056/DevConnect">Karthikeya63056/DevConnect</a></sub>

</div>
