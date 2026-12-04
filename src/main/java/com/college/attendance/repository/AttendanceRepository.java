package com.college.attendance.repository;

import com.college.attendance.entity.Attendance;
import com.college.attendance.entity.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findBySubjectIdAndDate(Long subjectId, LocalDate date);
    List<Attendance> findBySubjectIdAndDateBetween(Long subjectId, LocalDate from, LocalDate to);
    List<Attendance> findByDateBetweenOrderByDateDescIdDesc(LocalDate from, LocalDate to);
    List<Attendance> findByStudentIdOrderByDateDescIdDesc(Long studentId);
    long countByStatus(AttendanceStatus status);
    void deleteByStudentId(Long studentId);
    void deleteBySubjectId(Long subjectId);
}
