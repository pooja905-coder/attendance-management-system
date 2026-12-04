package com.college.attendance.service;

import com.college.attendance.config.AppClock;
import com.college.attendance.dto.Dtos.*;
import com.college.attendance.dto.Mapper;
import com.college.attendance.entity.*;
import com.college.attendance.exception.ApiException;
import com.college.attendance.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceService {
    private final AttendanceRepository attendance;
    private final StudentRepository students;
    private final SubjectRepository subjects;
    private final FacultyRepository faculties;
    private final ReportService reports;
    private final AppClock clock;

    // ------------------------------------------------------------------ helpers
    private Subject ownedSubject(String facultyUsername, Long subjectId) {
        Faculty f = faculties.findByUserUsername(facultyUsername)
                .orElseThrow(() -> ApiException.forbidden("Faculty profile not found"));
        Subject s = subjects.findById(subjectId).orElseThrow(() -> ApiException.notFound("Subject not found"));
        if (s.getFaculty() == null || !s.getFaculty().getId().equals(f.getId())) {
            throw ApiException.forbidden("This subject is not assigned to you");
        }
        return s;
    }

    /** Students of a subject = students of the same department and semester. */
    private List<Student> classList(Subject s) {
        return students.findByDepartmentIgnoreCaseAndSemesterOrderByRollNoAsc(s.getDepartment(), s.getSemester());
    }

    private Map<Long, Attendance> existingFor(Long subjectId, LocalDate date) {
        return attendance.findBySubjectIdAndDate(subjectId, date).stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), a -> a, (a, b) -> a));
    }

    // ------------------------------------------------------------------ faculty
    @Transactional(readOnly = true)
    public List<FacultySubjectDto> mySubjects(String username) {
        Faculty f = faculties.findByUserUsername(username)
                .orElseThrow(() -> ApiException.forbidden("Faculty profile not found"));
        return subjects.findByFacultyIdOrderByCodeAsc(f.getId()).stream()
                .map(s -> new FacultySubjectDto(s.getId(), s.getCode(), s.getName(), s.getDepartment(),
                        s.getSemester(), s.getCredits(), classList(s).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentDto> subjectStudents(String username, Long subjectId) {
        return classList(ownedSubject(username, subjectId)).stream().map(Mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<SheetRow> sheet(String username, Long subjectId, LocalDate date) {
        Subject s = ownedSubject(username, subjectId);
        Map<Long, Attendance> existing = existingFor(subjectId, date);
        return classList(s).stream().map(st -> {
            Attendance a = existing.get(st.getId());
            return new SheetRow(st.getId(), st.getRollNo(), st.getName(),
                    a == null ? null : a.getStatus().name(), a == null ? null : a.getId());
        }).toList();
    }

    /**
     * Marks attendance for a whole class on a date. If a record already exists for the same
     * student + subject + date it is UPDATED, so duplicates can never be created.
     */
    @Transactional
    public int mark(String username, MarkRequest r) {
        Subject s = ownedSubject(username, r.subjectId());
        if (r.date().isAfter(clock.today())) {
            throw ApiException.badRequest("Cannot mark attendance for a future date");
        }
        Set<Long> classIds = classList(s).stream().map(Student::getId).collect(Collectors.toSet());
        Map<Long, AttendanceStatus> wanted = new LinkedHashMap<>();
        for (MarkEntry e : r.records()) {
            if (!classIds.contains(e.studentId())) {
                throw ApiException.badRequest("Student " + e.studentId() + " does not belong to this class");
            }
            wanted.put(e.studentId(), e.status());
        }
        Map<Long, Attendance> existing = existingFor(s.getId(), r.date());
        for (Map.Entry<Long, AttendanceStatus> e : wanted.entrySet()) {
            Attendance a = existing.get(e.getKey());
            if (a == null) {
                a = new Attendance();
                a.setStudent(students.getReferenceById(e.getKey()));
                a.setSubject(s);
                a.setDate(r.date());
            }
            a.setStatus(e.getValue());
            a.setMarkedBy(username);
            attendance.save(a);
        }
        return wanted.size();
    }

    @Transactional(readOnly = true)
    public DailyReport daily(String username, Long subjectId, LocalDate date) {
        List<SheetRow> rows = sheet(username, subjectId, date);
        long present = rows.stream().filter(r -> "PRESENT".equals(r.status())).count();
        long absent = rows.stream().filter(r -> "ABSENT".equals(r.status())).count();
        return new DailyReport(date, present, absent, rows.size() - present - absent, rows);
    }

    @Transactional(readOnly = true)
    public List<ReportRow> monthly(String username, Long subjectId, YearMonth month) {
        ownedSubject(username, subjectId);
        return reports.summary(month.atDay(1), month.atEndOfMonth(), subjectId, null);
    }

    // ------------------------------------------------------------------ admin
    @Transactional(readOnly = true)
    public List<AttendanceDto> records(LocalDate from, LocalDate to, Long subjectId, String q) {
        if (to.isBefore(from)) {
            throw ApiException.badRequest("'From' date must not be after 'To' date");
        }
        String s = q == null ? "" : q.trim().toLowerCase();
        return attendance.findByDateBetweenOrderByDateDescIdDesc(from, to).stream()
                .filter(a -> subjectId == null || a.getSubject().getId().equals(subjectId))
                .filter(a -> s.isEmpty()
                        || a.getStudent().getRollNo().toLowerCase().contains(s)
                        || a.getStudent().getName().toLowerCase().contains(s))
                .limit(2000)
                .map(Mapper::toDto)
                .toList();
    }

    // ------------------------------------------------------------------ student
    @Transactional(readOnly = true)
    public List<SubjectSummary> studentSummary(String username) {
        Student st = students.findByUserUsername(username)
                .orElseThrow(() -> ApiException.notFound("Student profile not found"));
        Map<Long, Subject> subs = new LinkedHashMap<>();
        subjects.findByDepartmentIgnoreCaseAndSemesterOrderByCodeAsc(st.getDepartment(), st.getSemester())
                .forEach(s -> subs.put(s.getId(), s));
        List<Attendance> records = attendance.findByStudentIdOrderByDateDescIdDesc(st.getId());
        records.forEach(a -> subs.putIfAbsent(a.getSubject().getId(), a.getSubject()));

        Map<Long, long[]> counts = new HashMap<>();
        for (Attendance a : records) {
            counts.computeIfAbsent(a.getSubject().getId(), k -> new long[2])
                    [a.getStatus() == AttendanceStatus.PRESENT ? 0 : 1]++;
        }
        return subs.values().stream().map(s -> {
            long[] c = counts.getOrDefault(s.getId(), new long[2]);
            return new SubjectSummary(s.getId(), s.getCode(), s.getName(), c[0], c[1], c[0] + c[1],
                    Mapper.pct(c[0], c[0] + c[1]));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> studentHistory(String username, Long subjectId) {
        Student st = students.findByUserUsername(username)
                .orElseThrow(() -> ApiException.notFound("Student profile not found"));
        return attendance.findByStudentIdOrderByDateDescIdDesc(st.getId()).stream()
                .filter(a -> subjectId == null || a.getSubject().getId().equals(subjectId))
                .map(Mapper::toDto)
                .toList();
    }
}
