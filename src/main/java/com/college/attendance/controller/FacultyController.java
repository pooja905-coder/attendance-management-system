package com.college.attendance.controller;

import com.college.attendance.dto.Dtos.*;
import com.college.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/faculty")
@RequiredArgsConstructor
public class FacultyController {
    private final AttendanceService service;

    @GetMapping("/subjects")
    public List<FacultySubjectDto> subjects(Principal p) {
        return service.mySubjects(p.getName());
    }

    @GetMapping("/subjects/{id}/students")
    public List<StudentDto> students(@PathVariable Long id, Principal p) {
        return service.subjectStudents(p.getName(), id);
    }

    @GetMapping("/sheet")
    public List<SheetRow> sheet(@RequestParam Long subjectId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                Principal p) {
        return service.sheet(p.getName(), subjectId, date);
    }

    /** Mark or edit attendance for a class on a date (existing rows are updated, never duplicated). */
    @PostMapping("/attendance")
    public Map<String, Integer> mark(@Valid @RequestBody MarkRequest r, Principal p) {
        return Map.of("saved", service.mark(p.getName(), r));
    }

    @GetMapping("/reports/daily")
    public DailyReport daily(@RequestParam Long subjectId,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             Principal p) {
        return service.daily(p.getName(), subjectId, date);
    }

    @GetMapping("/reports/monthly")
    public List<ReportRow> monthly(@RequestParam Long subjectId,
                                   @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
                                   Principal p) {
        return service.monthly(p.getName(), subjectId, month);
    }
}
