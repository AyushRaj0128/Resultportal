# Student Management & Result Portal

A full-stack **Spring Boot 3 + React (Vite)** application for managing students, courses, marks, attendance, automated grading (SGPA/CGPA/ranking), and downloadable PDF/Excel/CSV reports.

## Architecture

```
React SPA (Vite) ──HTTP/JSON (JWT)──▶ Spring Boot REST API ──JPA/Flyway──▶ MySQL 8 / H2
                                           ├─ Security (JWT, BCrypt, @PreAuthorize, 5-attempt lockout)
                                           ├─ Grading Engine (BigDecimal HALF_UP, SGPA/CGPA, Ranks)
                                           ├─ Reports (OpenPDF, Apache POI XLSX, OpenCSV)
                                           └─ Audit Logging
```

## Quick Start (Docker Compose)

```bash
cp .env.example .env
docker compose up --build
```
- Frontend: `http://localhost:3000`
- Backend API & Swagger UI: `http://localhost:8080/swagger-ui.html`

## Local Development (Without Docker)

### Backend
```bash
mvn spring-boot:run
```
Runs with the `demo` profile (H2 MySQL-mode in-memory DB + Flyway + demo seed data) on `http://localhost:8080`.

### Frontend
```bash
cd frontend
npm install
npm run dev
```
Opens on `http://localhost:5173` with `/api` proxied to `http://localhost:8080`.

## Demo Credentials (`demo` profile only)

| Role | Email | Password |
| --- | --- | --- |
| Admin | `admin@demo.edu` | `Admin@123` |
| Teacher | `teacher1@demo.edu` | `Teacher@123` |
| Student | `student1@demo.edu` | `Student@123` |

## Running Tests

```bash
mvn clean verify
```
Frontend build check:
```bash
cd frontend && npm run build
```

## Documentation
- Swagger UI: `/swagger-ui.html`
- ER Diagram: `docs/ER_DIAGRAM.md`
- Assumptions: `docs/ASSUMPTIONS.md`
