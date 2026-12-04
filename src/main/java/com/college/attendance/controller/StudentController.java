package com.college.attendance.controller;

import com.college.attendance.dto.Dtos.*;
import com.college.attendance.service.AttendanceService;
import com.college.attendance.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentController {
    private final StudentService studentService;
    private final AttendanceService attendanceService;

    @GetMapping("/profile")
    public StudentDto profile(Principal p) {
        return studentService.profile(p.getName());
    }

    @GetMapping("/attendance/summary")
    public List<SubjectSummary> summary(Principal p) {
        return attendanceService.studentSummary(p.getName());
    }

    @GetMapping("/attendance/history")
    public List<AttendanceDto> history(@RequestParam(required = false) Long subjectId, Principal p) {
        return attendanceService.studentHistory(p.getName(), subjectId);
    }
}
