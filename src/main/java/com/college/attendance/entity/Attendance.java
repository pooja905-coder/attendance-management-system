package com.college.attendance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** One row per student + subject + date. The unique constraint prevents duplicates at database level. */
@Entity
@Table(name = "attendance",
       uniqueConstraints = @UniqueConstraint(name = "uk_attendance_student_subject_date",
               columnNames = {"student_id", "subject_id", "attendance_date"}))
@Getter @Setter @NoArgsConstructor
public class Attendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AttendanceStatus status;

    @Column(name = "marked_by", length = 60)
    private String markedBy;
}
