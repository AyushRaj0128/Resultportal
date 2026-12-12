# Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o| teachers : "has"
    users ||--o| students : "has"
    departments ||--o{ programs : "offers"
    departments ||--o{ teachers : "employs"
    departments ||--o{ courses : "owns"
    programs ||--o{ students : "enrolls"
    programs ||--o{ course_offerings : "for"
    courses ||--o{ course_offerings : "instantiated as"
    semesters ||--o{ course_offerings : "schedules"
    teachers ||--o{ course_offerings : "teaches"
    course_offerings ||--o{ enrollments : "has"
    students ||--o{ enrollments : "registers"
    course_offerings ||--o{ assessment_components : "defines"
    enrollments ||--o{ marks : "receives"
    assessment_components ||--o{ marks : "graded in"
    course_offerings ||--o{ attendance_sessions : "conducts"
    attendance_sessions ||--o{ attendance_records : "records"
    enrollments ||--o{ attendance_records : "tracks"
    enrollments ||--o| course_results : "produces"
    students ||--o{ semester_results : "earns"
    semesters ||--o{ semester_results : "summarizes"
```
