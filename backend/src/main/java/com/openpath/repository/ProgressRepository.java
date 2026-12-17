package com.openpath.repository;

import com.openpath.entity.Progress;
import com.openpath.entity.enums.ProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressRepository extends JpaRepository<Progress, Long> {

    Optional<Progress> findByEnrollmentIdAndPathItemId(Long enrollmentId, Long pathItemId);

    List<Progress> findByEnrollmentId(Long enrollmentId);

    long countByEnrollmentIdAndStatus(Long enrollmentId, ProgressStatus status);

    long countByStatus(ProgressStatus status);
}
