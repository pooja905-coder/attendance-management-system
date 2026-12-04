package com.college.attendance.repository;

import com.college.attendance.entity.Faculty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    Optional<Faculty> findByUserUsername(String username);
    boolean existsByEmployeeIdIgnoreCase(String employeeId);
    boolean existsByEmployeeIdIgnoreCaseAndIdNot(String employeeId, Long id);
    List<Faculty> findAllByOrderByNameAsc();
}
