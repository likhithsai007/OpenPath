package com.openpath.repository;

import com.openpath.entity.AccessibilityReview;
import com.openpath.entity.enums.ReviewDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccessibilityReviewRepository extends JpaRepository<AccessibilityReview, Long> {

    Optional<AccessibilityReview> findByResourceId(Long resourceId);

    boolean existsByResourceId(Long resourceId);

    long countByDecision(ReviewDecision decision);
}
