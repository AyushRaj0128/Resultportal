CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
  failed_attempts INT NOT NULL DEFAULT 0,
  locked_until DATETIME NULL,
  deleted_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE departments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE programs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  department_id BIGINT NOT NULL,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL,
  total_semesters INT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE teachers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  department_id BIGINT NOT NULL,
  employee_id VARCHAR(30) NOT NULL UNIQUE,
  first_name VARCHAR(60) NOT NULL,
  last_name VARCHAR(60) NOT NULL,
  phone VARCHAR(20),
  designation VARCHAR(60),
  deleted_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE students (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  program_id BIGINT NOT NULL,
  roll_number VARCHAR(30) NOT NULL UNIQUE,
  first_name VARCHAR(60) NOT NULL,
  last_name VARCHAR(60) NOT NULL,
  date_of_birth DATE NOT NULL,
  gender VARCHAR(10) NOT NULL,
  phone VARCHAR(20),
  address VARCHAR(255),
  guardian_name VARCHAR(120),
  guardian_phone VARCHAR(20),
  admission_year INT NOT NULL,
  current_semester INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  photo_path VARCHAR(255),
  deleted_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (program_id) REFERENCES programs(id)
);

CREATE INDEX idx_students_program_sem ON students(program_id, current_semester);
CREATE INDEX idx_students_name ON students(last_name, first_name);

CREATE TABLE semesters (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  academic_year VARCHAR(9) NOT NULL,
  term_number INT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (academic_year, term_number)
);

CREATE TABLE courses (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  department_id BIGINT NOT NULL,
  code VARCHAR(20) NOT NULL UNIQUE,
  title VARCHAR(150) NOT NULL,
  credits DECIMAL(3,1) NOT NULL,
  deleted_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE course_offerings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  course_id BIGINT NOT NULL,
  semester_id BIGINT NOT NULL,
  teacher_id BIGINT NOT NULL,
  program_id BIGINT NOT NULL,
  section VARCHAR(10) NOT NULL DEFAULT 'A',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (course_id, semester_id, program_id, section),
  FOREIGN KEY (course_id) REFERENCES courses(id),
  FOREIGN KEY (semester_id) REFERENCES semesters(id),
  FOREIGN KEY (teacher_id) REFERENCES teachers(id),
  FOREIGN KEY (program_id) REFERENCES programs(id)
);

CREATE TABLE enrollments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  offering_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ENROLLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (student_id, offering_id),
  FOREIGN KEY (student_id) REFERENCES students(id),
  FOREIGN KEY (offering_id) REFERENCES course_offerings(id)
);

CREATE TABLE assessment_components (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  offering_id BIGINT NOT NULL,
  name VARCHAR(60) NOT NULL,
  max_marks DECIMAL(6,2) NOT NULL,
  weightage DECIMAL(5,2) NOT NULL,
  is_final_exam BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (offering_id, name),
  FOREIGN KEY (offering_id) REFERENCES course_offerings(id)
);

CREATE TABLE marks (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enrollment_id BIGINT NOT NULL,
  component_id BIGINT NOT NULL,
  marks_obtained DECIMAL(6,2) NULL,
  absent BOOLEAN NOT NULL DEFAULT FALSE,
  entered_by BIGINT NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (enrollment_id, component_id),
  FOREIGN KEY (enrollment_id) REFERENCES enrollments(id),
  FOREIGN KEY (component_id) REFERENCES assessment_components(id),
  FOREIGN KEY (entered_by) REFERENCES users(id)
);

CREATE TABLE attendance_sessions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  offering_id BIGINT NOT NULL,
  session_date DATE NOT NULL,
  session_no INT NOT NULL DEFAULT 1,
  topic VARCHAR(200),
  taken_by BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (offering_id, session_date, session_no),
  FOREIGN KEY (offering_id) REFERENCES course_offerings(id),
  FOREIGN KEY (taken_by) REFERENCES users(id)
);

CREATE TABLE attendance_records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_id BIGINT NOT NULL,
  enrollment_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (session_id, enrollment_id),
  FOREIGN KEY (session_id) REFERENCES attendance_sessions(id),
  FOREIGN KEY (enrollment_id) REFERENCES enrollments(id)
);

CREATE INDEX idx_att_enrollment ON attendance_records(enrollment_id);

CREATE TABLE grade_scheme (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  letter VARCHAR(3) NOT NULL UNIQUE,
  min_percent DECIMAL(5,2) NOT NULL,
  max_percent DECIMAL(5,2) NOT NULL,
  grade_points DECIMAL(3,1) NOT NULL,
  is_pass BOOLEAN NOT NULL
);

CREATE TABLE course_results (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  enrollment_id BIGINT NOT NULL UNIQUE,
  total_percent DECIMAL(5,2) NOT NULL,
  letter_grade VARCHAR(3) NOT NULL,
  grade_points DECIMAL(3,1) NOT NULL,
  attendance_percent DECIMAL(5,2),
  status VARCHAR(20) NOT NULL,
  superseded BOOLEAN NOT NULL DEFAULT FALSE,
  version BIGINT NOT NULL DEFAULT 0,
  processed_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (enrollment_id) REFERENCES enrollments(id)
);

CREATE TABLE semester_results (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  semester_id BIGINT NOT NULL,
  total_credits DECIMAL(5,1) NOT NULL,
  earned_credits DECIMAL(5,1) NOT NULL,
  sgpa DECIMAL(4,2) NOT NULL,
  cgpa DECIMAL(4,2) NOT NULL,
  status VARCHAR(20) NOT NULL,
  rank_in_program INT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  processed_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (student_id, semester_id),
  FOREIGN KEY (student_id) REFERENCES students(id),
  FOREIGN KEY (semester_id) REFERENCES semesters(id)
);

CREATE TABLE report_documents (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  verification_code VARCHAR(40) NOT NULL UNIQUE,
  report_type VARCHAR(40) NOT NULL,
  student_id BIGINT NULL,
  semester_id BIGINT NULL,
  generated_by BIGINT NOT NULL,
  generated_at DATETIME NOT NULL,
  FOREIGN KEY (generated_by) REFERENCES users(id)
);

CREATE TABLE audit_logs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  actor_user_id BIGINT NULL,
  action VARCHAR(60) NOT NULL,
  entity_type VARCHAR(60) NOT NULL,
  entity_id BIGINT NULL,
  details TEXT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_actor ON audit_logs(actor_user_id, created_at);

CREATE TABLE app_settings (
  setting_key VARCHAR(60) PRIMARY KEY,
  setting_value VARCHAR(255) NOT NULL
);
