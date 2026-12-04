package com.college.attendance.config;

import com.college.attendance.entity.*;
import com.college.attendance.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * Runs at start-up.
 *  1. Creates the first ADMIN from the ADMIN_USERNAME / ADMIN_PASSWORD environment variables
 *     (only if no admin exists yet - an existing admin is never overwritten).
 *  2. Optionally loads demo data when SAMPLE_USER_PASSWORD is set and the database has no students/faculty.
 * No password is hard-coded anywhere in the source code.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final StudentRepository students;
    private final FacultyRepository faculties;
    private final SubjectRepository subjects;
    private final AttendanceRepository attendance;
    private final PasswordEncoder encoder;
    private final AppClock clock;

    @Value("${app.admin.username:admin}")
    private String adminUsername;
    @Value("${app.admin.password:}")
    private String adminPassword;
    @Value("${app.sample-data.password:}")
    private String samplePassword;

    @Override
    public void run(String... args) {
        createAdmin();
        if (samplePassword != null && !samplePassword.isBlank()) {
            if (samplePassword.length() < 8) {
                log.warn("SAMPLE_USER_PASSWORD is shorter than 8 characters - sample data skipped.");
            } else if (students.count() == 0 && faculties.count() == 0) {
                createSampleData();
            }
        }
    }

    private void createAdmin() {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (adminPassword == null || adminPassword.length() < 8) {
            throw new IllegalStateException(
                    "No admin account exists. Set the ADMIN_PASSWORD environment variable (minimum 8 characters) "
                  + "and optionally ADMIN_USERNAME, then restart the application.");
        }
        users.save(new AppUser(adminUsername.trim(), encoder.encode(adminPassword), Role.ADMIN));
        log.info("Initial admin account '{}' created.", adminUsername.trim());
    }

    private Faculty faculty(String empId, String name, String email, String dept) {
        Faculty f = new Faculty();
        f.setEmployeeId(empId);
        f.setName(name);
        f.setEmail(email);
        f.setDepartment(dept);
        f.setUser(new AppUser(empId, encoder.encode(samplePassword), Role.FACULTY));
        return faculties.save(f);
    }

    private Subject subject(String code, String name, String dept, int sem, int credits, Faculty f) {
        Subject s = new Subject();
        s.setCode(code);
        s.setName(name);
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setCredits(credits);
        s.setFaculty(f);
        return subjects.save(s);
    }

    private Student student(String roll, String name, String dept, int sem, String phone) {
        Student s = new Student();
        s.setRollNo(roll);
        s.setName(name);
        s.setEmail(roll.toLowerCase() + "@example.edu");
        s.setDepartment(dept);
        s.setSemester(sem);
        s.setPhone(phone);
        s.setUser(new AppUser(roll, encoder.encode(samplePassword), Role.STUDENT));
        return students.save(s);
    }

    private void createSampleData() {
        final String dept = "Computer Science";
        Faculty f1 = faculty("F001", "Dr. Anita Sharma", "anita.sharma@example.edu", dept);
        Faculty f2 = faculty("F002", "Prof. Rahul Verma", "rahul.verma@example.edu", dept);

        List<Subject> subs = List.of(
                subject("CS101", "Data Structures", dept, 3, 4, f1),
                subject("CS102", "Database Systems", dept, 3, 4, f1),
                subject("CS103", "Operating Systems", dept, 3, 3, f2),
                subject("CS104", "Web Technologies", dept, 3, 3, f2));

        List<Student> studs = List.of(
                student("S001", "Arun Kumar", dept, 3, "9876543210"),
                student("S002", "Priya Nair", dept, 3, "9876543211"),
                student("S003", "Karthik Raja", dept, 3, "9876543212"),
                student("S004", "Divya Lakshmi", dept, 3, "9876543213"),
                student("S005", "Mohammed Iqbal", dept, 3, "9876543214"),
                student("S006", "Sneha Reddy", dept, 3, "9876543215"));

        Random rnd = new Random(42);
        LocalDate day = clock.today();
        int daysDone = 0;
        while (daysDone < 12) {
            if (day.getDayOfWeek() != DayOfWeek.SATURDAY && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
                for (Subject sub : subs) {
                    for (Student st : studs) {
                        Attendance a = new Attendance();
                        a.setStudent(st);
                        a.setSubject(sub);
                        a.setDate(day);
                        a.setStatus(rnd.nextInt(100) < 80 ? AttendanceStatus.PRESENT : AttendanceStatus.ABSENT);
                        a.setMarkedBy(sub.getFaculty().getUser().getUsername());
                        attendance.save(a);
                    }
                }
                daysDone++;
            }
            day = day.minusDays(1);
        }
        log.info("Sample data created: faculty F001,F002 and students S001..S006 (password = SAMPLE_USER_PASSWORD).");
    }
}
