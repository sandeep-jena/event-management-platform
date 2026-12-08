# Event Management & Registration Platform

## Permanent project requirements

- This is a 3-day fresher-level assignment. Prioritize working core requirements, simple readable code, and explainable decisions.
- Stack: Java 25, Spring Boot + Maven, Spring Data JPA, Spring Security, PostgreSQL 17, React with JavaScript + Vite, Tailwind CSS, VS Code, Git/GitHub.
- Use a simple Controller -> Service -> Repository -> Entity/DTO structure.
- Do not introduce microservices, Redux, Docker, Kubernetes, or unnecessary abstractions.
- Never store plaintext passwords or commit secrets. Use environment/config variables for credentials.
- Do not commit or push Git changes unless explicitly requested.
- Organization data must be isolated by organization ownership and enforced on the backend.
- Keep the UI responsive and include validation plus sensible loading, empty, and error states.
- Do not implement bonus features until core requirements work.

## Working rules

- Read only files relevant to the current task.
- Do not scan or modify `.git`, `node_modules`, `target`, `dist`, or other generated folders.
- Make changes directly in the workspace and verify relevant builds/tests after changes.
- Do not print complete source files in chat after editing.
- Stop when the requested phase is complete.

## Local database

- Database: `event_management_db`
- Host: `localhost`
- Port: `5432`
- PostgreSQL password must come from environment/configuration and must never be hardcoded or committed.
