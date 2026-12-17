package com.openpath.repository;

import com.openpath.entity.LearningResource;
import com.openpath.entity.enums.ResourceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LearningResourceRepository
        extends JpaRepository<LearningResource, Long>, JpaSpecificationExecutor<LearningResource> {

    Page<LearningResource> findByContributorId(Long contributorId, Pageable pageable);

    Page<LearningResource> findByStatus(ResourceStatus status, Pageable pageable);

    long countByStatus(ResourceStatus status);

    long countByStatusAndLowBandwidthTrue(ResourceStatus status);
}
