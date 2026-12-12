package com.example.resultportal.teacher;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    boolean existsByEmployeeId(String employeeId);
    Optional<Teacher> findByUserIdAndDeletedAtIsNull(Long userId);
    Optional<Teacher> findByIdAndDeletedAtIsNull(Long id);
    Page<Teacher> findAllByDeletedAtIsNull(Pageable pageable);
    long countByDeletedAtIsNull();
}
