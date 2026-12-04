package com.college.attendance.dto;

import com.college.attendance.dto.Dtos.*;
import com.college.attendance.entity.Attendance;
import com.college.attendance.entity.Faculty;
import com.college.attendance.entity.Student;
import com.college.attendance.entity.Subject;

public final class Mapper {
    private Mapper() {}

    /** Percentage rounded to one decimal place. */
    public static double pct(long present, long total) {
        return total == 0 ? 0.0 : Math.round(present * 1000.0 / total) / 10.0;
    }

    public static StudentDto toDto(Student s) {
        return new StudentDto(s.getId(), s.getRollNo(), s.getName(), s.getEmail(), s.getDepartment(),
                s.getSemester(), s.getPhone());
    }

    public static FacultyDto toDto(Faculty f) {
        return new FacultyDto(f.getId(), f.getEmployeeId(), f.getName(), f.getEmail(), f.getDepartment());
    }

    public static SubjectDto toDto(Subject s) {
        Faculty f = s.getFaculty();
        return new SubjectDto(s.getId(), s.getCode(), s.getName(), s.getDepartment(), s.getSemester(),
                s.getCredits(), f == null ? null : f.getId(), f == null ? null : f.getName());
    }

    public static AttendanceDto toDto(Attendance a) {
        return new AttendanceDto(a.getId(), a.getStudent().getId(), a.getStudent().getRollNo(),
                a.getStudent().getName(), a.getSubject().getId(), a.getSubject().getCode(),
                a.getSubject().getName(), a.getDate(), a.getStatus().name(), a.getMarkedBy());
    }
}
