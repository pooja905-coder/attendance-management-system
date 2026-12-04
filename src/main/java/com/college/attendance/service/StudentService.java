package com.college.attendance.service;

import com.college.attendance.dto.Dtos.StudentDto;
import com.college.attendance.dto.Dtos.StudentRequest;
import com.college.attendance.dto.Mapper;
import com.college.attendance.entity.AppUser;
import com.college.attendance.entity.Role;
import com.college.attendance.entity.Student;
import com.college.attendance.exception.ApiException;
import com.college.attendance.repository.AttendanceRepository;
import com.college.attendance.repository.StudentRepository;
import com.college.attendance.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentService {
    private final StudentRepository students;
    private final UserRepository users;
    private final AttendanceRepository attendance;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<StudentDto> search(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        return students.findAllByOrderByRollNoAsc().stream()
                .filter(x -> s.isEmpty()
                        || x.getRollNo().toLowerCase().contains(s)
                        || x.getName().toLowerCase().contains(s)
                        || x.getDepartment().toLowerCase().contains(s))
                .map(Mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentDto profile(String username) {
        return students.findByUserUsername(username)
                .map(Mapper::toDto)
                .orElseThrow(() -> ApiException.notFound("Student profile not found"));
    }

    @Transactional
    public StudentDto create(StudentRequest r) {
        String roll = r.rollNo().trim();
        if (r.password() == null || r.password().isBlank()) {
            throw ApiException.badRequest("Password is required for a new student");
        }
        if (students.existsByRollNoIgnoreCase(roll) || users.existsByUsername(roll)) {
            throw ApiException.conflict("Roll number '" + roll + "' is already in use");
        }
        Student s = new Student();
        apply(s, r);
        s.setUser(new AppUser(roll, encoder.encode(r.password()), Role.STUDENT));
        return Mapper.toDto(students.save(s));
    }

    @Transactional
    public StudentDto update(Long id, StudentRequest r) {
        Student s = students.findById(id).orElseThrow(() -> ApiException.notFound("Student not found"));
        String roll = r.rollNo().trim();
        if (!roll.equals(s.getRollNo())) {
            if (students.existsByRollNoIgnoreCaseAndIdNot(roll, id) || users.existsByUsername(roll)) {
                throw ApiException.conflict("Roll number '" + roll + "' is already in use");
            }
            s.getUser().setUsername(roll);
        }
        apply(s, r);
        if (r.password() != null && !r.password().isBlank()) {
            s.getUser().setPassword(encoder.encode(r.password()));
        }
        return Mapper.toDto(students.save(s));
    }

    @Transactional
    public void delete(Long id) {
        Student s = students.findById(id).orElseThrow(() -> ApiException.notFound("Student not found"));
        attendance.deleteByStudentId(id);
        students.delete(s); // cascades to the login account
    }

    private void apply(Student s, StudentRequest r) {
        s.setRollNo(r.rollNo().trim());
        s.setName(r.name().trim());
        s.setEmail(r.email().trim());
        s.setDepartment(r.department().trim());
        s.setSemester(r.semester());
        s.setPhone(r.phone() == null || r.phone().isBlank() ? null : r.phone().trim());
    }
}
