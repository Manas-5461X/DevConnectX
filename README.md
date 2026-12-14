# DevConnect

DevConnect is a RESTful backend service built with Spring Boot and PostgreSQL for connecting developers and software projects. It provides developer profile management, normalized skill indexing, project creation with role-based team memberships, and skill-based discovery across both developers and projects.

This project uses the Group C starter.

## Features

- **Developer Profiles**: Create, retrieve, list, and update developer profiles with unique email and phone number enforcement.
- **Project Collaboration**: Manage projects owned by developers and assign team members with explicit roles (`ADMIN`, `MENTOR`, `MEMBER`).
- **Normalized Skill Catalog**: Automatically resolves and deduplicates skills case-insensitively across developer skill sets and project tech stacks via a shared `skills` catalog.
- **Discovery & Queries**:
  - Case-insensitive skill search for developers and projects.
  - Lookup of all projects associated with a developer (both owned projects and joined memberships, without duplicates).
- **Clean DTO API Boundaries**: Separate request and response DTOs keep generated identifiers, timestamps, and internal JPA associations decoupled from HTTP payloads.
- **Explicit `PUT` vs. `PATCH` Semantics**: Supports full resource replacement (`PUT`) and granular partial updates (`PATCH`) with deterministic handling of omitted fields versus explicit `null` values.
- **Health & Service Status**: Built-in `/health` and `/api/v1/status` endpoints for runtime checks.

## Tech Stack

- **Java**: 17
- **Framework**: Spring Boot 4.1.2 (Spring Web MVC, Spring Data JPA)
- **Database**: PostgreSQL
- **ORM**: Hibernate / Jakarta Persistence
- **Build Tool**: Apache Maven (with Maven Wrapper `mvnw` / `mvnw.cmd`)
- **Testing**: JUnit 5, Spring Boot `@WebMvcTest`, Mockito

## Architecture & Package Structure

```text
src/main/java/com/devconnect/DevConnect/
├── controller/       # REST controllers (HTTP routing, status codes, DTO binding)
├── dto/
│   ├── developer/    # Request, summary, and response DTOs for developers
│   └── project/      # Request, member, and response DTOs for projects
├── model/            # JPA entities (Developer, Project, ProjectMember, Skill, ProjectMemberRole)
├── repository/       # Spring Data JPA repositories with derived & JPQL queries
└── service/          # Service interfaces and transactional implementations + DTO mapping
```

### Domain Model Overview

- **`Developer`** (`developers`): Stores profile metadata, contact uniqueness (`email`, `phoneNumber`), server-managed timestamps (`createdAt`, `updatedAt`), `@ManyToMany` `skills`, `@OneToMany` `ownedProjects`, and `@OneToMany` `joinedProjects`.
- **`Project`** (`projects`): Stores project title, description, GitHub URL, server-managed `projectCreatedAt`, `@ManyToOne` `projectOwner`, `@ManyToMany` `techStack`, and `@OneToMany` `members`.
- **`ProjectMember`** (`project_members`): Join entity linking a `Developer` and `Project` with a `ProjectMemberRole` (`ADMIN`, `MENTOR`, `MEMBER`), `joinedAt` timestamp, and a unique `(developer_id, project_id)` constraint.
- **`Skill`** (`skills`): Shared catalog entity with unique `name` and optional `category`.

## Getting Started

### Prerequisites

- Java 17 or newer
- PostgreSQL running locally (default port `5432`)

### Database Setup

Create a PostgreSQL user and database (or point to an existing local instance):

```sql
CREATE USER devconnect_c WITH PASSWORD 'your_password';
CREATE DATABASE devconnectc OWNER devconnect_c;
```

### Configuration

The application reads database credentials from environment variables or a gitignored local properties file.

**Option 1: Environment variables**

- `DB_URL` — JDBC URL (defaults to `jdbc:postgresql://localhost:5432/devconnectc`)
- `DB_USERNAME` — PostgreSQL username (defaults to `devconnect_c`)
- `DB_PASSWORD` — PostgreSQL password

**Option 2: Local properties file**

Create `src/main/resources/application-local.properties` (or `./application-local.properties` at the repository root; both are ignored by `.gitignore`):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/devconnectc
spring.datasource.username=devconnect_c
spring.datasource.password=your_password
```

### Running the Application

```bash
# macOS / Linux
./mvnw spring-boot:run

# Windows (PowerShell / CMD)
.\mvnw.cmd spring-boot:run
```

The server listens on `http://localhost:8080` by default (`server.port=8080`). Hibernate (`spring.jpa.hibernate.ddl-auto=update`) will automatically create and update the required tables on startup.

### Running Tests

Run the controller and service test suite:

```bash
.\mvnw.cmd test "-Dtest=DeveloperControllerTest,ProjectControllerTest,DeveloperServiceImplTest,ProjectServiceImplTest"
```

Run the full test suite (requires configured PostgreSQL credentials for `DevConnectApplicationTests`):

```bash
.\mvnw.cmd test
```

### Verification results

All 18 Maven tests passed. Against an isolated PostgreSQL database, all 22 HTTP requests in the collection returned their expected statuses across the 13 required endpoints.

- Created, listed, retrieved, and updated developers and projects with PUT and PATCH. PATCH preserved omitted fields and cleared explicitly nullable fields.
- Checked matching and nonmatching skill searches, project lookups by owner and member, missing IDs (404), and duplicate records (409).
- Restarted the application and retrieved both developers, the updated project, and the member’s project list. Their responses matched the values recorded before restart.

To repeat the HTTP checks, import the [Postman collection](DevConnect.postman_collection.json), set `baseUrl`, and run Developers followed by Projects. Use a fresh lab database for each full run because the duplicate checks use fixed sample emails, phone numbers, and project URLs. The three create requests save the generated IDs for subsequent requests.

## API Reference

### Health & Status

| Method | Endpoint | Description | Response |
|---|---|---|---|
| `GET` | `/health` | Basic liveness check | `200 OK` plain text |
| `GET` | `/api/v1/status` | Service metadata and timestamp | `200 OK` JSON |

---

### Developers (`/api/v1/developers`)

| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a new developer profile | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | List all developer profiles | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Retrieve a developer by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Search developers by skill (case-insensitive) | `200 OK` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of a developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of a developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

#### Developer Request Fields

- **Required (`POST` and `PUT`)**:
  - `name` (`String`, max 100 chars, non-blank)
  - `phoneNumber` (`String`, unique, max 255 chars, non-blank)
  - `email` (`String`, unique case-insensitively, max 255 chars, non-blank)
  - `bio` (`String`, max 1000 chars, non-blank)
- **Optional**:
  - `city` (`String`)
  - `skills` (`List<String>` — case-insensitively deduplicated and resolved against `skills`)
  - `yearsOfExperience` (`Double`, must be `>= 0` if provided)
  - `githubUrl` (`String`)
  - `linkedInUrl` (`String`)

#### Example Create Request (`POST /api/v1/developers`)

```json
{
  "name": "Ada Lovelace",
  "phoneNumber": "9990001111",
  "email": "ada@devconnect.io",
  "bio": "Backend engineer focused on distributed Java systems.",
  "city": "Bengaluru",
  "skills": ["Java", "Spring Boot", "PostgreSQL"],
  "yearsOfExperience": 4.5,
  "githubUrl": "https://github.com/ada",
  "linkedInUrl": "https://linkedin.com/in/ada"
}
```

#### Example Developer Response (`DeveloperResponse`)

```json
{
  "id": 1,
  "name": "Ada Lovelace",
  "phoneNumber": "9990001111",
  "email": "ada@devconnect.io",
  "bio": "Backend engineer focused on distributed Java systems.",
  "city": "Bengaluru",
  "skills": ["Java", "Spring Boot", "PostgreSQL"],
  "yearsOfExperience": 4.5,
  "githubUrl": "https://github.com/ada",
  "linkedInUrl": "https://linkedin.com/in/ada",
  "createdAt": "2026-12-14T23:10:00",
  "updatedAt": null,
  "ownedProjectIds": [1],
  "joinedProjectIds": []
}
```

---

### Projects (`/api/v1/projects`)

| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a new project | `201 Created`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{projectId}` | Retrieve a project by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by tech stack skill (case-insensitive) | `200 OK` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects owned by or joined by a developer | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{projectId}` | Full replacement of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

#### Project Request Fields

- **Required (`POST` and `PUT`)**:
  - `projectTitle` (`String`, non-blank; unique per owner case-insensitively)
  - `projectDescription` (`String`, non-blank)
  - `projectOwnerId` (`Long`, must reference an existing `Developer`)
- **Optional**:
  - `techStack` (`List<String>` — case-insensitively deduplicated and resolved against `skills`)
  - `gitHubUrl` (`String`, unique case-insensitively across projects when non-blank)
  - `members` (`List<{ developerId, role }>` — each `developerId` must exist and be unique within the project; `role` accepts `ADMIN`, `MENTOR`, or `MEMBER` and defaults to `MEMBER`)

#### Example Create Request (`POST /api/v1/projects`)

```json
{
  "projectTitle": "DevConnect API",
  "projectDescription": "Developer collaboration platform built with Spring Boot.",
  "projectOwnerId": 1,
  "techStack": ["Java", "Spring Boot", "PostgreSQL"],
  "gitHubUrl": "https://github.com/devconnect/api",
  "members": [
    {
      "developerId": 2,
      "role": "MENTOR"
    }
  ]
}
```

#### Example Project Response (`ProjectResponse`)

```json
{
  "projectId": 1,
  "projectTitle": "DevConnect API",
  "projectDescription": "Developer collaboration platform built with Spring Boot.",
  "projectOwner": {
    "id": 1,
    "name": "Ada Lovelace",
    "email": "ada@devconnect.io"
  },
  "techStack": ["Java", "Spring Boot", "PostgreSQL"],
  "gitHubUrl": "https://github.com/devconnect/api",
  "members": [
    {
      "developerId": 2,
      "developerName": "Grace Hopper",
      "role": "MENTOR",
      "joinedAt": "2026-12-14T23:12:00"
    }
  ],
  "projectCreatedAt": "2026-12-14T23:12:00"
}
```

---

### Update Behavior (`PUT` vs. `PATCH`)

- **`PUT` (Full Replacement)**:
  - Requires all mandatory fields.
  - Optional fields omitted or sent as `null` are cleared (`null` for scalar fields, empty list `[]` for `skills`, `techStack`, and `members`).
  - Server-managed fields (`id`, `createdAt`, `projectId`, `projectCreatedAt`) are preserved.
- **`PATCH` (Partial Update)**:
  - Omitted JSON fields leave existing database values untouched.
  - Explicit `null` on optional nullable fields (`city`, `githubUrl`, `linkedInUrl`, `yearsOfExperience`, `skills`, `gitHubUrl`, `techStack`, `members`) clears the value (`null` for scalars, `[]` for lists).
  - Explicit `null` (or blank strings) on required non-nullable fields (`name`, `phoneNumber`, `email`, `bio`, `projectTitle`, `projectDescription`, `projectOwnerId`) returns `400 Bad Request`.

### Error Status Conventions

| Status | Meaning |
|---|---|
| `400 Bad Request` | Missing/blank required fields, negative `yearsOfExperience`, or explicit `null` on a non-nullable field in `PATCH` |
| `404 Not Found` | Developer, project, project owner, or member developer ID does not exist |
| `409 Conflict` | Duplicate `email` / `phoneNumber`, duplicate `projectTitle` for the same owner, duplicate `gitHubUrl`, or duplicate `developerId` in project `members` |
