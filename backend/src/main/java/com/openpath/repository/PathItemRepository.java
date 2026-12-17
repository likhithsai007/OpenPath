package com.openpath.repository;

import com.openpath.entity.PathItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PathItemRepository extends JpaRepository<PathItem, Long> {

    List<PathItem> findByPathIdOrderBySequenceNoAsc(Long pathId);

    Optional<PathItem> findByIdAndPathId(Long id, Long pathId);

    boolean existsByPathIdAndSequenceNo(Long pathId, Integer sequenceNo);
}
