package com.openpath.repository;

import com.openpath.entity.Enrollment;
import com.openpath.entity.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByPathIdAndLearnerId(Long pathId, Long learnerId);

    boolean existsByPathIdAndLearnerId(Long pathId, Long learnerId);

    List<Enrollment> findByLearnerId(Long learnerId);

    long countByStatus(EnrollmentStatus status);
    long countByEnrolledAtGreaterThanEqualAndEnrolledAtLessThan(LocalDateTime start, LocalDateTime end);
    long countByStatusAndEnrolledAtGreaterThanEqualAndEnrolledAtLessThan(EnrollmentStatus status, LocalDateTime start, LocalDateTime end);
}
