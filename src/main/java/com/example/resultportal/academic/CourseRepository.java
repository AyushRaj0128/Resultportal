package com.example.resultportal.academic;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    boolean existsByCode(String code);
    Page<Course> findAllByDeletedAtIsNull(Pageable pageable);
    Optional<Course> findByIdAndDeletedAtIsNull(Long id);
}
