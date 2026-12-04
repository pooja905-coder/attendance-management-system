package com.college.attendance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A subject taught to all students of the same department + semester. */
@Entity
@Table(name = "subjects")
@Getter @Setter @NoArgsConstructor
public class Subject {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 80)
    private String department;

    @Column(nullable = false)
    private int semester;

    @Column(nullable = false)
    private int credits;

    @ManyToOne
    @JoinColumn(name = "faculty_id")
    private Faculty faculty;
}
