# DevConnect API — Lab 01 (Group A)

- **Group**: Group A
- **Starter Repository**: `https://github.com/ayushsharmasst/DevConnect-2`
- **Submitted Repository**: `https://github.com/TheVicky1/SpringBoot`

---

## Setup & Database Instructions

1. **Prerequisites**: Java 17+, Maven Wrapper (`.\mvnw.cmd` / `./mvnw`), and PostgreSQL running on `localhost:5432`.
2. **Create PostgreSQL database and user**:
   ```sql
   CREATE DATABASE devconnecta;
   CREATE USER devconnect_a WITH PASSWORD 'your_local_password';
   GRANT ALL PRIVILEGES ON DATABASE devconnecta TO devconnect_a;
   ```
3. **Configure environment variables** (do not commit passwords to `application.properties`):
   - PowerShell:
     ```powershell
     $env:DB_URL="jdbc:postgresql://localhost:5432/devconnecta"
     $env:DB_USERNAME="devconnect_a"
     $env:DB_PASSWORD="your_local_password"
     ```
4. **Run the application**:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   The server starts on `http://localhost:8080`. Hibernate (`spring.jpa.hibernate.ddl-auto=update`) automatically creates/updates the tables (`developers`, `projects`, `skills`, `developer_skills`, `project_tech_stack`, `project_members`).

---

## API Endpoints

### Health Check
- `GET /health` — Returns plain-text liveness message.
- `GET /api/v1/status` — Returns JSON application status, name, version, and timestamp.

### Developer Module (`/api/v1/developers`)
| Method | Endpoint | Description | Success Status | Error Statuses |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/developers` | Create a developer | `201 Created` | `400`, `404` (unknown skillId), `409` (duplicate email/phone) |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` | `404` (empty list) |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200 OK` | `404` (not found) |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200 OK` | `400`, `404` (developer/skill not found), `409` (duplicate email/phone) |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200 OK` | `400`, `404` (developer/skill not found), `409` (duplicate email/phone) |
| `GET` | `/api/v1/developers/search?skill={skill}` | Search developers by skill name (case-insensitive) | `200 OK` | `404` (no matches) |

### Project Module (`/api/v1/projects`)
| Method | Endpoint | Description | Success Status | Error Statuses |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/projects` | Create a project | `201 Created` | `400`, `404` (unknown ownerId/skillId), `409` (duplicate title for owner) |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` | `404` (empty list) |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200 OK` | `404` (not found) |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200 OK` | `400`, `404` (project/owner/skill not found), `409` (duplicate title for owner) |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200 OK` | `400`, `404` (project/owner/skill not found), `409` (duplicate title for owner) |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by tech stack skill name (case-insensitive) | `200 OK` | `404` (no matches) |
| `GET` | `/api/v1/projects/developers/{id}` | Get projects owned by or involving a developer | `200 OK` | `404` (unknown developer or no projects) |

---

## DTO Contracts & PUT vs PATCH Semantics

### Developer DTOs
- **`CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO`**:
  - `name` (String, required), `email` (String, required, unique), `phoneNumber` (String, E.164 format, required, unique), `bio` (String, required), `githubUrl` (String, optional URL), `linkedInUrl` (String, optional URL), `yearsOfExperience` (Double, required, `0..60`), `skillIds` (`List<Long>`, optional).
  - On `PUT`, all updatable fields are replaced (`skillIds` omitted/null clears skills; `githubUrl`/`linkedInUrl` omitted/null clears them). Server-managed `developerId`, `createdAt`, and `updatedAt` are preserved.
- **`PatchDeveloperRequestDTO`**:
  - All fields are optional. Both omitted fields and explicit `null` values in JSON are treated as `null` and leave the existing entity field unchanged. If `skillIds` is provided (including `[]`), the developer's skills are replaced with the resolved `Skill` records.
- **`DeveloperResponseDTO`**:
  - `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `activeProjectCount` (`int`), `createdAt`, `updatedAt`.

### Project DTOs
- **`CreateProjectRequestDTO` / `UpdateProjectRequestDTO`**:
  - `projectTitle` (String, required), `description` (String, required), `ownerId` (Long, required), `githubUrl` (String, optional URL), `techStackSkillIds` (`List<Long>`, optional).
  - On `PUT`, all updatable fields are replaced while preserving `projectId`, `createdAt`, and existing `members`.
- **`PatchProjectRequestDTO`**:
  - All fields are optional. Both omitted fields and explicit `null` values in JSON are treated as `null` and leave the existing entity field unchanged. If `techStackSkillIds` is provided (including `[]`), the project's tech stack is replaced with the resolved `Skill` records.
- **`ProjectResponseDTO`**:
  - `projectId`, `projectTitle`, `description`, `githubUrl`, `techStack` (`List<String>`), `owner` (`ProjectOwnerSummaryDTO`: `developerId`, `name`, `email`), `members` (`List<ProjectMemberSummaryDTO>`: `developerId`, `name`, `role`, `joinedAt`), `createdAt`.

---

## Postman Collection & Verification

- Import `postman/DevConnect-Lab01.postman_collection.json` into Postman to run the full request checklist for both modules (create, get, list, PUT, PATCH, skill search matching/non-matching, projects by developer ID, 404 unknown ID, and 409 conflict cases).
- Build check performed: `.\mvnw.cmd test-compile` passed.
