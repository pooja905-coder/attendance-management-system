-- Reference schema (PostgreSQL / Neon).
-- The application creates/updates these tables automatically (spring.jpa.hibernate.ddl-auto=update),
-- so you do NOT need to run this file. It is provided for documentation and manual setups.

CREATE TABLE IF NOT EXISTS app_users (
    id        BIGSERIAL PRIMARY KEY,
    username  VARCHAR(60)  NOT NULL UNIQUE,
    password  VARCHAR(255) NOT NULL,           -- BCrypt hash
    role      VARCHAR(20)  NOT NULL,           -- ADMIN | FACULTY | STUDENT
    enabled   BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS students (
    id         BIGSERIAL PRIMARY KEY,
    roll_no    VARCHAR(30)  NOT NULL UNIQUE,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(120) NOT NULL,
    department VARCHAR(80)  NOT NULL,
    semester   INTEGER      NOT NULL,
    phone      VARCHAR(20),
    user_id    BIGINT NOT NULL UNIQUE REFERENCES app_users(id)
);

CREATE TABLE IF NOT EXISTS faculty (
    id          BIGSERIAL PRIMARY KEY,
    employee_id VARCHAR(30)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(120) NOT NULL,
    department  VARCHAR(80)  NOT NULL,
    user_id     BIGINT NOT NULL UNIQUE REFERENCES app_users(id)
);

CREATE TABLE IF NOT EXISTS subjects (
    id         BIGSERIAL PRIMARY KEY,
    code       VARCHAR(20)  NOT NULL UNIQUE,
    name       VARCHAR(100) NOT NULL,
    department VARCHAR(80)  NOT NULL,
    semester   INTEGER      NOT NULL,
    credits    INTEGER      NOT NULL,
    faculty_id BIGINT REFERENCES faculty(id)
);

CREATE TABLE IF NOT EXISTS attendance (
    id              BIGSERIAL PRIMARY KEY,
    student_id      BIGINT NOT NULL REFERENCES students(id),
    subject_id      BIGINT NOT NULL REFERENCES subjects(id),
    attendance_date DATE   NOT NULL,
    status          VARCHAR(10) NOT NULL,      -- PRESENT | ABSENT
    marked_by       VARCHAR(60),
    CONSTRAINT uk_attendance_student_subject_date UNIQUE (student_id, subject_id, attendance_date)
);
