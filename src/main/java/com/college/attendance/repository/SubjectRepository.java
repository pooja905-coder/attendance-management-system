package com.college.attendance.repository;

import com.college.attendance.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    List<Subject> findAllByOrderByCodeAsc();
    List<Subject> findByFacultyIdOrderByCodeAsc(Long facultyId);
    List<Subject> findByDepartmentIgnoreCaseAndSemesterOrderByCodeAsc(String department, int semester);
}
