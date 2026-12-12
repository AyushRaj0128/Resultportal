package com.example.resultportal.academic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CourseOfferingRepository extends JpaRepository<CourseOffering, Long> {
    boolean existsByCourseIdAndSemesterIdAndProgramIdAndSection(Long courseId, Long semesterId, Long programId, String section);
    List<CourseOffering> findByTeacherId(Long teacherId);
    List<CourseOffering> findBySemesterId(Long semesterId);
    List<CourseOffering> findBySemesterIdAndProgramId(Long semesterId, Long programId);

    @Query("SELECT o FROM CourseOffering o JOIN FETCH o.course JOIN FETCH o.semester JOIN FETCH o.teacher JOIN FETCH o.program WHERE o.teacher.id = :teacherId")
    List<CourseOffering> findDetailedByTeacherId(@Param("teacherId") Long teacherId);

    @Query("SELECT o FROM CourseOffering o JOIN FETCH o.course JOIN FETCH o.semester JOIN FETCH o.teacher JOIN FETCH o.program")
    List<CourseOffering> findAllDetailed();
}
