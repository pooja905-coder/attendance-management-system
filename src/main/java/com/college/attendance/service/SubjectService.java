package com.college.attendance.service;

import com.college.attendance.dto.Dtos.SubjectDto;
import com.college.attendance.dto.Dtos.SubjectRequest;
import com.college.attendance.dto.Mapper;
import com.college.attendance.entity.Faculty;
import com.college.attendance.entity.Subject;
import com.college.attendance.exception.ApiException;
import com.college.attendance.repository.AttendanceRepository;
import com.college.attendance.repository.FacultyRepository;
import com.college.attendance.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {
    private final SubjectRepository subjects;
    private final FacultyRepository faculties;
    private final AttendanceRepository attendance;

    @Transactional(readOnly = true)
    public List<SubjectDto> list() {
        return subjects.findAllByOrderByCodeAsc().stream().map(Mapper::toDto).toList();
    }

    @Transactional
    public SubjectDto create(SubjectRequest r) {
        String code = r.code().trim();
        if (subjects.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Subject code '" + code + "' already exists");
        }
        Subject s = new Subject();
        apply(s, r);
        return Mapper.toDto(subjects.save(s));
    }

    @Transactional
    public SubjectDto update(Long id, SubjectRequest r) {
        Subject s = subjects.findById(id).orElseThrow(() -> ApiException.notFound("Subject not found"));
        String code = r.code().trim();
        if (subjects.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.conflict("Subject code '" + code + "' already exists");
        }
        apply(s, r);
        return Mapper.toDto(subjects.save(s));
    }

    /** Assign a subject to a faculty member (facultyId = null un-assigns it). */
    @Transactional
    public SubjectDto assign(Long subjectId, Long facultyId) {
        Subject s = subjects.findById(subjectId).orElseThrow(() -> ApiException.notFound("Subject not found"));
        s.setFaculty(findFaculty(facultyId));
        return Mapper.toDto(subjects.save(s));
    }

    @Transactional
    public void delete(Long id) {
        Subject s = subjects.findById(id).orElseThrow(() -> ApiException.notFound("Subject not found"));
        attendance.deleteBySubjectId(id);
        subjects.delete(s);
    }

    private Faculty findFaculty(Long facultyId) {
        if (facultyId == null) {
            return null;
        }
        return faculties.findById(facultyId).orElseThrow(() -> ApiException.notFound("Faculty not found"));
    }

    private void apply(Subject s, SubjectRequest r) {
        s.setCode(r.code().trim());
        s.setName(r.name().trim());
        s.setDepartment(r.department().trim());
        s.setSemester(r.semester());
        s.setCredits(r.credits());
        s.setFaculty(findFaculty(r.facultyId()));
    }
}
