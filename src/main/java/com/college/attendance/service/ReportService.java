package com.college.attendance.service;

import com.college.attendance.dto.Dtos.ReportRow;
import com.college.attendance.dto.Mapper;
import com.college.attendance.entity.Attendance;
import com.college.attendance.entity.AttendanceStatus;
import com.college.attendance.entity.Student;
import com.college.attendance.entity.Subject;
import com.college.attendance.exception.ApiException;
import com.college.attendance.repository.AttendanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final AttendanceRepository attendance;

    private static final class Acc {
        Student student;
        Subject subject;
        long present;
        long absent;
    }

    /** Per student + subject totals for a date range, optionally limited to one subject / department. */
    @Transactional(readOnly = true)
    public List<ReportRow> summary(LocalDate from, LocalDate to, Long subjectId, String department) {
        if (from == null || to == null || to.isBefore(from)) {
            throw ApiException.badRequest("Please provide a valid date range");
        }
        List<Attendance> records = subjectId != null
                ? attendance.findBySubjectIdAndDateBetween(subjectId, from, to)
                : attendance.findByDateBetweenOrderByDateDescIdDesc(from, to);

        Map<String, Acc> map = new LinkedHashMap<>();
        for (Attendance a : records) {
            if (department != null && !department.isBlank()
                    && !a.getStudent().getDepartment().equalsIgnoreCase(department.trim())) {
                continue;
            }
            Acc acc = map.computeIfAbsent(a.getStudent().getId() + "-" + a.getSubject().getId(), k -> {
                Acc n = new Acc();
                n.student = a.getStudent();
                n.subject = a.getSubject();
                return n;
            });
            if (a.getStatus() == AttendanceStatus.PRESENT) {
                acc.present++;
            } else {
                acc.absent++;
            }
        }
        return map.values().stream()
                .sorted(Comparator.comparing((Acc x) -> x.student.getRollNo())
                        .thenComparing(x -> x.subject.getCode()))
                .map(x -> new ReportRow(x.student.getId(), x.student.getRollNo(), x.student.getName(),
                        x.student.getDepartment(), x.subject.getId(), x.subject.getCode(), x.subject.getName(),
                        x.present, x.absent, x.present + x.absent, Mapper.pct(x.present, x.present + x.absent)))
                .toList();
    }

    public String toCsv(List<ReportRow> rows) {
        StringBuilder sb = new StringBuilder(
                "Roll No,Student,Department,Subject Code,Subject,Present,Absent,Total,Percentage\n");
        for (ReportRow r : rows) {
            sb.append(csv(r.rollNo())).append(',').append(csv(r.studentName())).append(',')
              .append(csv(r.department())).append(',').append(csv(r.subjectCode())).append(',')
              .append(csv(r.subjectName())).append(',').append(r.present()).append(',')
              .append(r.absent()).append(',').append(r.total()).append(',').append(r.percentage()).append('\n');
        }
        return sb.toString();
    }

    /** Quotes a CSV cell and neutralises spreadsheet formula injection. */
    private String csv(String v) {
        if (v == null) {
            return "\"\"";
        }
        String s = v;
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
