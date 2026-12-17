package com.openpath.repository;

import com.openpath.entity.ResourceViewEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface ResourceViewEventRepository extends JpaRepository<ResourceViewEvent, Long> {

    long countByResourceId(Long resourceId);

    long countByViewedAtBetween(LocalDateTime start, LocalDateTime end);
}
