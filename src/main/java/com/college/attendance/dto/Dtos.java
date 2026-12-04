package com.college.attendance.dto;

import com.college.attendance.entity.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

/** All request/response objects in one place. */
public final class Dtos {
    private Dtos() {}

    // ---------- requests (validated) ----------
    public record StudentRequest(
            @NotBlank @Size(max = 30) String rollNo,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(max = 80) String department,
            @NotNull @Min(1) @Max(12) Integer semester,
            @Pattern(regexp = "^[0-9+\\- ]{7,15}$", message = "must be 7-15 digits") String phone,
            @Size(min = 8, max = 72, message = "must be 8-72 characters") String password) {}

    public record FacultyRequest(
            @NotBlank @Size(max = 30) String employeeId,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(max = 80) String department,
            @Size(min = 8, max = 72, message = "must be 8-72 characters") String password) {}

    public record SubjectRequest(
            @NotBlank @Size(max = 20) String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 80) String department,
            @NotNull @Min(1) @Max(12) Integer semester,
            @NotNull @Min(1) @Max(10) Integer credits,
            Long facultyId) {}

    public record AssignRequest(Long facultyId) {}

    public record MarkEntry(@NotNull Long studentId, @NotNull AttendanceStatus status) {}

    public record MarkRequest(
            @NotNull Long subjectId,
            @NotNull LocalDate date,
            @NotEmpty @Valid List<MarkEntry> records) {}

    // ---------- responses ----------
    public record StudentDto(Long id, String rollNo, String name, String email, String department,
                             int semester, String phone) {}

    public record FacultyDto(Long id, String employeeId, String name, String email, String department) {}

    public record SubjectDto(Long id, String code, String name, String department, int semester, int credits,
                             Long facultyId, String facultyName) {}

    public record FacultySubjectDto(Long id, String code, String name, String department, int semester,
                                    int credits, int studentCount) {}

    public record AttendanceDto(Long id, Long studentId, String rollNo, String studentName, Long subjectId,
                                String subjectCode, String subjectName, LocalDate date, String status,
                                String markedBy) {}

    public record SheetRow(Long studentId, String rollNo, String name, String status, Long attendanceId) {}

    public record DailyReport(LocalDate date, long present, long absent, long notMarked, List<SheetRow> rows) {}

    public record SubjectSummary(Long subjectId, String code, String name, long present, long absent,
                                 long total, double percentage) {}

    public record ReportRow(Long studentId, String rollNo, String studentName, String department,
                            Long subjectId, String subjectCode, String subjectName,
                            long present, long absent, long total, double percentage) {}

    public record SubjectStat(String code, String name, long present, long absent, double percentage) {}

    public record DayStat(String date, long present, long absent) {}

    public record DashboardDto(long totalStudents, long totalFaculty, long totalSubjects, long present,
                               long absent, double overallPercentage, List<SubjectStat> subjectStats,
                               List<DayStat> trend) {}
}
