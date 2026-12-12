# Assumptions & Design Decisions

1. **Database Compatibility (MySQL 8 + H2)**:
   - Flyway migrations (`V1__init_schema.sql`, `V2__seed_grading_scheme.sql`) use standard SQL types (`VARCHAR`, `TEXT`) compatible with both MySQL 8 (production/Docker) and H2 in `MODE=MySQL` (local `dev`/`demo`/`test` runs when Docker/MySQL is not installed).
   - `spring.jpa.hibernate.ddl-auto=validate` is enforced across all profiles.
2. **Demo Data Seeding**:
   - `DemoDataRunner` runs only under the `demo` profile (never in `prod`) and seeds 3 teachers, 1 department, 1 program, 1 OPEN semester, 5 courses/offerings with assessment components, 30 students, sample marks for 20 students, and 10 attendance sessions per course.
   - Demo student accounts have `mustChangePassword=false` for immediate demo login, while newly created/imported students via API have `mustChangePassword=true` per FR-16.
3. **Frontend Library Choice**:
   - React 19 + Vite + React Router + Axios with a clean custom CSS design system was chosen instead of a heavy component library to keep build times fast and bundle sizes minimal.
4. **Course Result Superseding**:
   - `course_results.superseded` column is included in the schema and entity to support future backlog replacement logic (Section 8.3).
5. **Testing Without Docker**:
   - Integration tests use Spring Boot Test + MockMvc + H2 (`MODE=MySQL`) with Flyway migrations enabled so `mvn verify` runs cleanly even on machines without Docker.
