package com.college.attendance.service;

import com.college.attendance.dto.Dtos.FacultyDto;
import com.college.attendance.dto.Dtos.FacultyRequest;
import com.college.attendance.dto.Mapper;
import com.college.attendance.entity.AppUser;
import com.college.attendance.entity.Faculty;
import com.college.attendance.entity.Role;
import com.college.attendance.entity.Subject;
import com.college.attendance.exception.ApiException;
import com.college.attendance.repository.FacultyRepository;
import com.college.attendance.repository.SubjectRepository;
import com.college.attendance.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FacultyService {
    private final FacultyRepository faculties;
    private final SubjectRepository subjects;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<FacultyDto> list() {
        return faculties.findAllByOrderByNameAsc().stream().map(Mapper::toDto).toList();
    }

    @Transactional
    public FacultyDto create(FacultyRequest r) {
        String emp = r.employeeId().trim();
        if (r.password() == null || r.password().isBlank()) {
            throw ApiException.badRequest("Password is required for a new faculty member");
        }
        if (faculties.existsByEmployeeIdIgnoreCase(emp) || users.existsByUsername(emp)) {
            throw ApiException.conflict("Employee ID '" + emp + "' is already in use");
        }
        Faculty f = new Faculty();
        apply(f, r);
        f.setUser(new AppUser(emp, encoder.encode(r.password()), Role.FACULTY));
        return Mapper.toDto(faculties.save(f));
    }

    @Transactional
    public FacultyDto update(Long id, FacultyRequest r) {
        Faculty f = faculties.findById(id).orElseThrow(() -> ApiException.notFound("Faculty not found"));
        String emp = r.employeeId().trim();
        if (!emp.equals(f.getEmployeeId())) {
            if (faculties.existsByEmployeeIdIgnoreCaseAndIdNot(emp, id) || users.existsByUsername(emp)) {
                throw ApiException.conflict("Employee ID '" + emp + "' is already in use");
            }
            f.getUser().setUsername(emp);
        }
        apply(f, r);
        if (r.password() != null && !r.password().isBlank()) {
            f.getUser().setPassword(encoder.encode(r.password()));
        }
        return Mapper.toDto(faculties.save(f));
    }

    @Transactional
    public void delete(Long id) {
        Faculty f = faculties.findById(id).orElseThrow(() -> ApiException.notFound("Faculty not found"));
        List<Subject> assigned = subjects.findByFacultyIdOrderByCodeAsc(id);
        assigned.forEach(s -> s.setFaculty(null)); // subjects stay, just become unassigned
        subjects.saveAll(assigned);
        faculties.delete(f);
    }

    private void apply(Faculty f, FacultyRequest r) {
        f.setEmployeeId(r.employeeId().trim());
        f.setName(r.name().trim());
        f.setEmail(r.email().trim());
        f.setDepartment(r.department().trim());
    }
}
