package com.example.resultportal.teacher;

import com.example.resultportal.academic.*;
import com.example.resultportal.common.*;
import com.example.resultportal.user.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseOfferingRepository offeringRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public PageResponse<TeacherDtos.TeacherDto> list(Pageable pageable) {
        return PageResponse.from(teacherRepository.findAllByDeletedAtIsNull(pageable).map(TeacherDtos.TeacherDto::from));
    }

    @Transactional
    public TeacherDtos.TeacherDto create(TeacherDtos.CreateTeacherRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) throw new ConflictException("Email already exists");
        if (teacherRepository.existsByEmployeeId(req.employeeId().trim())) throw new ConflictException("Employee ID already exists");

        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        User user = userRepository.save(User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(req.password()))
                .role(Role.TEACHER)
                .active(true)
                .build());
        Teacher teacher = teacherRepository.save(Teacher.builder()
                .user(user)
                .department(dept)
                .employeeId(req.employeeId().trim())
                .firstName(req.firstName().trim())
                .lastName(req.lastName().trim())
                .phone(req.phone())
                .designation(req.designation())
                .build());
        return TeacherDtos.TeacherDto.from(teacher);
    }

    @Transactional
    public TeacherDtos.TeacherDto update(Long id, TeacherDtos.UpdateTeacherRequest req) {
        Teacher t = teacherRepository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new ResourceNotFoundException("Teacher not found"));
        Department dept = departmentRepository.findById(req.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        t.setDepartment(dept);
        t.setFirstName(req.firstName().trim());
        t.setLastName(req.lastName().trim());
        t.setPhone(req.phone());
        t.setDesignation(req.designation());
        return TeacherDtos.TeacherDto.from(teacherRepository.save(t));
    }

    @Transactional
    public void deactivate(Long id) {
        Teacher t = teacherRepository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new ResourceNotFoundException("Teacher not found"));
        t.setDeletedAt(LocalDateTime.now());
        t.getUser().setActive(false);
        t.getUser().setDeletedAt(LocalDateTime.now());
        teacherRepository.save(t);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.OfferingDto> getMyOfferings(Long userId) {
        Teacher t = teacherRepository.findByUserIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found"));
        return offeringRepository.findDetailedByTeacherId(t.getId()).stream()
                .map(AcademicDtos.OfferingDto::from)
                .toList();
    }
}
