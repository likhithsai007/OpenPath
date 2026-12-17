package com.openpath.repository;

import com.openpath.entity.Bookmark;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    Optional<Bookmark> findByLearnerIdAndResourceId(Long learnerId, Long resourceId);

    boolean existsByLearnerIdAndResourceId(Long learnerId, Long resourceId);

    Page<Bookmark> findByLearnerId(Long learnerId, Pageable pageable);

    void deleteByLearnerIdAndResourceId(Long learnerId, Long resourceId);
}
