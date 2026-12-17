package com.openpath.repository;

import com.openpath.entity.LearningPath;
import com.openpath.entity.enums.LearningPathStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningPathRepository extends JpaRepository<LearningPath, Long> {

    Page<LearningPath> findByStatus(LearningPathStatus status, Pageable pageable);

    List<LearningPath> findByCreatorId(Long creatorId);
}
