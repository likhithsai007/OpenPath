package com.openpath.repository;

import com.openpath.entity.LearningResource;
import com.openpath.entity.enums.ResourceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LearningResourceRepository
        extends JpaRepository<LearningResource, Long>, JpaSpecificationExecutor<LearningResource> {

    Page<LearningResource> findByContributorId(Long contributorId, Pageable pageable);

    Page<LearningResource> findByStatus(ResourceStatus status, Pageable pageable);

    long countByStatus(ResourceStatus status);

    long countByStatusAndLowBandwidthTrue(ResourceStatus status);

    @Query("select r.language, count(r) from LearningResource r where r.status = :status and r.createdAt >= :start and r.createdAt < :end group by r.language")
    List<Object[]> countByLanguage(@Param("status") ResourceStatus status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("select r.format, count(r) from LearningResource r where r.status = :status and r.createdAt >= :start and r.createdAt < :end group by r.format")
    List<Object[]> countByFormat(@Param("status") ResourceStatus status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(ResourceStatus status, LocalDateTime start, LocalDateTime end);
    long countByStatusAndLowBandwidthTrueAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(ResourceStatus status, LocalDateTime start, LocalDateTime end);
}
