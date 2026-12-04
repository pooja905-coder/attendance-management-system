package com.college.attendance.service;

import com.college.attendance.config.AppClock;
import com.college.attendance.dto.Dtos.*;
import com.college.attendance.dto.Mapper;
import com.college.attendance.entity.Attendance;
import com.college.attendance.entity.AttendanceStatus;
import com.college.attendance.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final StudentRepository students;
    private final FacultyRepository faculties;
    private final SubjectRepository subjects;
    private final AttendanceRepository attendance;
    private final AppClock clock;

    @Transactional(readOnly = true)
    public DashboardDto build() {
        long present = attendance.countByStatus(AttendanceStatus.PRESENT);
        long absent = attendance.countByStatus(AttendanceStatus.ABSENT);
        List<Attendance> all = attendance.findAll();

        Map<Long, long[]> perSubject = new HashMap<>();
        LocalDate end = clock.today();
        LocalDate start = end.minusDays(6);
        Map<LocalDate, long[]> perDay = new TreeMap<>();
        for (int i = 0; i < 7; i++) {
            perDay.put(start.plusDays(i), new long[2]);
        }
        for (Attendance a : all) {
            int idx = a.getStatus() == AttendanceStatus.PRESENT ? 0 : 1;
            perSubject.computeIfAbsent(a.getSubject().getId(), k -> new long[2])[idx]++;
            long[] day = perDay.get(a.getDate());
            if (day != null) {
                day[idx]++;
            }
        }
        List<SubjectStat> stats = subjects.findAllByOrderByCodeAsc().stream().map(s -> {
            long[] c = perSubject.getOrDefault(s.getId(), new long[2]);
            return new SubjectStat(s.getCode(), s.getName(), c[0], c[1], Mapper.pct(c[0], c[0] + c[1]));
        }).toList();
        List<DayStat> trend = perDay.entrySet().stream()
                .map(e -> new DayStat(e.getKey().toString(), e.getValue()[0], e.getValue()[1]))
                .toList();
        return new DashboardDto(students.count(), faculties.count(), subjects.count(), present, absent,
                Mapper.pct(present, present + absent), stats, trend);
    }
}
