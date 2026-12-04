package com.college.attendance.repository;

import com.college.attendance.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserUsername(String username);
    boolean existsByRollNoIgnoreCase(String rollNo);
    boolean existsByRollNoIgnoreCaseAndIdNot(String rollNo, Long id);
    List<Student> findAllByOrderByRollNoAsc();
    List<Student> findByDepartmentIgnoreCaseAndSemesterOrderByRollNoAsc(String department, int semester);
}
