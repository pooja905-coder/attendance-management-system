# 🎓 Student Attendance Management System

A complete college project: role-based attendance management with **Admin**, **Faculty** and **Student** portals.

| Layer | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript, Bootstrap 5, Chart.js |
| Backend | Java 17, Spring Boot 3.2, Spring Security (BCrypt), Spring Data JPA |
| Database | Neon PostgreSQL (permanent storage) |
| Container | Docker (multi-stage build) |
| Hosting | Render |
| Source control | GitHub |

> **Start here:** open [`DEPLOYMENT_GUIDE.md`](DEPLOYMENT_GUIDE.md) for beginner-friendly, step-by-step instructions
> (local setup → GitHub → Neon → Docker → Render → verification → troubleshooting).

## Features

**Admin** – login/logout · add, edit, delete, search students · manage faculty and subjects · assign subjects to faculty ·
view/filter attendance records · attendance reports (on screen + CSV export) · dashboard with totals, present/absent counts,
overall %, subject-wise chart, present/absent chart and 7-day trend.

**Faculty** – login/logout · view assigned subjects and their students · mark attendance (Present/Absent) ·
edit attendance by re-opening a date · daily report · monthly report.

**Student** – login · profile · subject-wise attendance with percentage · attendance history (filter by subject) · low-attendance warning (< 75 %).

## How it works

* A **subject** belongs to a department + semester. Its students are all students with the same department and semester.
* **Logins:** Admin = admin username · Faculty = Employee ID · Student = Roll number.
* **No duplicate attendance:** the database has a unique constraint on *(student, subject, date)* and the service updates an
  existing record instead of inserting a second one.
* **Security:** BCrypt password hashes, session login, CSRF protection, role-based URL rules
  (`/api/admin/**`, `/api/faculty/**`, `/api/student/**`), faculty can only touch their own subjects,
  all input validated, JSON error responses.
* **No secrets in code:** database credentials and the first admin password come from environment variables.

## Project structure

```
Student_Attendance_Management_System/
├── pom.xml                      Maven build
├── Dockerfile / .dockerignore   Production container
├── render.yaml                  Optional Render blueprint
├── .env.example                 Template for your own environment variables (copy to .env)
├── db/schema.sql, sample_data.sql   Reference SQL (tables are auto-created by the app)
├── README.md / DEPLOYMENT_GUIDE.md
└── src/main
    ├── java/com/college/attendance
    │   ├── config/        SecurityConfig, DataInitializer (admin + sample data), AppClock
    │   ├── controller/    Auth, Admin, Faculty, Student REST controllers
    │   ├── service/       Business logic (students, faculty, subjects, attendance, reports, dashboard)
    │   ├── repository/    Spring Data JPA repositories
    │   ├── entity/        AppUser, Student, Faculty, Subject, Attendance, enums
    │   ├── dto/           Request/response objects + validation rules
    │   └── exception/     ApiException + global JSON error handler
    └── resources
        ├── application.properties, application-local.properties
        └── static/        login.html, admin.html, faculty.html, student.html, css/, js/
```

## Environment variables

| Variable | Required | Description |
|---|---|---|
| `DB_URL` | yes | `jdbc:postgresql://<neon-host>/<db>?sslmode=require` |
| `DB_USERNAME` | yes | Neon database user |
| `DB_PASSWORD` | yes | Neon database password |
| `ADMIN_PASSWORD` | yes (first run) | Password for the first admin (min. 8 chars) |
| `ADMIN_USERNAME` | no | Default `admin` |
| `SAMPLE_USER_PASSWORD` | no | If set (min. 8 chars) *and* the database is empty, demo faculty `F001`,`F002`, students `S001`–`S006`, 4 subjects and ~12 days of attendance are created, all using this password |
| `APP_TIMEZONE` | no | Default `Asia/Kolkata` (used for "today") |
| `PORT` | no | Set automatically by Render; default 8080 |
| `SPRING_PROFILES_ACTIVE` | no | `local` = in-memory H2 database (testing only, data lost on stop) |

## Quick start (60 seconds, no database account needed)

```bash
# macOS / Linux
export SPRING_PROFILES_ACTIVE=local ADMIN_PASSWORD='ChooseYourOwn123' SAMPLE_USER_PASSWORD='DemoPass123'
mvn spring-boot:run
```
```powershell
# Windows PowerShell
$env:SPRING_PROFILES_ACTIVE="local"; $env:ADMIN_PASSWORD="ChooseYourOwn123"; $env:SAMPLE_USER_PASSWORD="DemoPass123"
mvn spring-boot:run
```
Open <http://localhost:8080> → log in as `admin` / your `ADMIN_PASSWORD`, or as `F001` / `S001` with `SAMPLE_USER_PASSWORD`.

For permanent storage with Neon, Docker and Render, follow `DEPLOYMENT_GUIDE.md`.

## Main REST endpoints

| Role | Endpoints |
|---|---|
| Public | `POST /api/login`, `POST /api/logout`, `GET /api/csrf`, `GET /actuator/health` |
| Any user | `GET /api/me` |
| Admin | `/api/admin/dashboard`, `/students`, `/faculty`, `/subjects`, `PUT /subjects/{id}/faculty`, `/attendance`, `/reports/attendance`, `/reports/export` |
| Faculty | `/api/faculty/subjects`, `/subjects/{id}/students`, `/sheet`, `POST /attendance`, `/reports/daily`, `/reports/monthly` |
| Student | `/api/student/profile`, `/attendance/summary`, `/attendance/history` |

## Notes for your viva / report

* Passwords are hashed with BCrypt (`BCryptPasswordEncoder`); plain-text passwords are never stored or logged.
* `spring.jpa.hibernate.ddl-auto=update` creates tables automatically; for a bigger production system you would use Flyway/Liquibase migrations.
* Neon's free tier suspends idle databases and Render's free tier sleeps idle web services, so the first request after a pause can take 30–60 seconds.
