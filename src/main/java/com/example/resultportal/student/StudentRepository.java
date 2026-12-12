package com.example.resultportal.student;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByRollNumber(String rollNumber);
    Optional<Student> findByRollNumberAndDeletedAtIsNull(String rollNumber);
    Optional<Student> findByUserIdAndDeletedAtIsNull(Long userId);
    Optional<Student> findByIdAndDeletedAtIsNull(Long id);
    long countByDeletedAtIsNull();

    @Query("""
        SELECT s FROM Student s
        WHERE s.deletedAt IS NULL
          AND (:q IS NULL OR LOWER(s.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(s.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(s.rollNumber) LIKE LOWER(CONCAT('%', :q, '%')))
          AND (:programId IS NULL OR s.program.id = :programId)
          AND (:semester IS NULL OR s.currentSemester = :semester)
          AND (:status IS NULL OR s.status = :status)
    """)
    Page<Student> search(
            @Param("q") String q,
            @Param("programId") Long programId,
            @Param("semester") Integer semester,
            @Param("status") StudentStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT e.student FROM Enrollment e
        WHERE e.offering.teacher.id = :teacherId
          AND e.student.deletedAt IS NULL
          AND (:q IS NULL OR LOWER(e.student.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(e.student.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(e.student.rollNumber) LIKE LOWER(CONCAT('%', :q, '%')))
    """)
    Page<Student> searchForTeacher(@Param("teacherId") Long teacherId, @Param("q") String q, Pageable pageable);

    List<Student> findAllByDeletedAtIsNullOrderByRollNumberAsc();
}
