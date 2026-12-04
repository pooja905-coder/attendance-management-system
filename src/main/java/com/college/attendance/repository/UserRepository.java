package com.college.attendance.repository;

import com.college.attendance.entity.AppUser;
import com.college.attendance.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByRole(Role role);
    Optional<AppUser> findFirstByRoleOrderByIdAsc(Role role);
}
