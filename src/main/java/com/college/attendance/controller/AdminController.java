package com.college.attendance.controller;

import com.college.attendance.config.AppClock;
import com.college.attendance.dto.Dtos.*;
import com.college.attendance.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final StudentService studentService;
    private final FacultyService facultyService;
    private final SubjectService subjectService;
    private final AttendanceService attendanceService;
    private final ReportService reportService;
    private final DashboardService dashboardService;
    private final AppClock clock;

    // ---------- dashboard ----------
    @GetMapping("/dashboard")
    public DashboardDto dashboard() {
        return dashboardService.build();
    }

    // ---------- students ----------
    @GetMapping("/students")
    public List<StudentDto> students(@RequestParam(required = false) String q) {
        return studentService.search(q);
    }

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDto createStudent(@Valid @RequestBody StudentRequest r) {
        return studentService.create(r);
    }

    @PutMapping("/students/{id}")
    public StudentDto updateStudent(@PathVariable Long id, @Valid @RequestBody StudentRequest r) {
        return studentService.update(id, r);
    }

    @DeleteMapping("/students/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@PathVariable Long id) {
        studentService.delete(id);
    }

    // ---------- faculty ----------
    @GetMapping("/faculty")
    public List<FacultyDto> faculty() {
        return facultyService.list();
    }

    @PostMapping("/faculty")
    @ResponseStatus(HttpStatus.CREATED)
    public FacultyDto createFaculty(@Valid @RequestBody FacultyRequest r) {
        return facultyService.create(r);
    }

    @PutMapping("/faculty/{id}")
    public FacultyDto updateFaculty(@PathVariable Long id, @Valid @RequestBody FacultyRequest r) {
        return facultyService.update(id, r);
    }

    @DeleteMapping("/faculty/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFaculty(@PathVariable Long id) {
        facultyService.delete(id);
    }

    // ---------- subjects ----------
    @GetMapping("/subjects")
    public List<SubjectDto> subjects() {
        return subjectService.list();
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectDto createSubject(@Valid @RequestBody SubjectRequest r) {
        return subjectService.create(r);
    }

    @PutMapping("/subjects/{id}")
    public SubjectDto updateSubject(@PathVariable Long id, @Valid @RequestBody SubjectRequest r) {
        return subjectService.update(id, r);
    }

    @PutMapping("/subjects/{id}/faculty")
    public SubjectDto assign(@PathVariable Long id, @RequestBody AssignRequest r) {
        return subjectService.assign(id, r.facultyId());
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable Long id) {
        subjectService.delete(id);
    }

    // ---------- attendance records & reports ----------
    @GetMapping("/attendance")
    public List<AttendanceDto> records(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String q) {
        LocalDate end = to != null ? to : clock.today();
        LocalDate start = from != null ? from : end.minusDays(29);
        return attendanceService.records(start, end, subjectId, q);
    }

    @GetMapping("/reports/attendance")
    public List<ReportRow> report(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String department) {
        LocalDate end = to != null ? to : clock.today();
        LocalDate start = from != null ? from : end.withDayOfMonth(1);
        return reportService.summary(start, end, subjectId, department);
    }

    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String department) {
        byte[] body = reportService.toCsv(report(from, to, subjectId, department)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=attendance-report.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }
}
