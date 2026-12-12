package com.example.resultportal.marks;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentComponentRepository extends JpaRepository<AssessmentComponent, Long> {
    List<AssessmentComponent> findByOfferingIdOrderByIdAsc(Long offeringId);
    boolean existsByOfferingIdAndName(Long offeringId, String name);
}
