package com.openpath.service;

import com.openpath.dto.bookmark.BookmarkResponse;
import com.openpath.entity.Bookmark;
import com.openpath.entity.enums.ResourceStatus;
import com.openpath.exception.ConflictException;
import com.openpath.exception.ResourceNotFoundException;
import com.openpath.repository.BookmarkRepository;
import com.openpath.repository.LearningResourceRepository;
import com.openpath.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookmarkService {
    private final BookmarkRepository bookmarkRepository;
    private final LearningResourceRepository resourceRepository;
    @Transactional
    public BookmarkResponse add(Long resourceId) {
        Long learnerId = SecurityUtils.principal().getId();
        if (!resourceRepository.findById(resourceId).map(resource -> resource.getStatus() == ResourceStatus.PUBLISHED).orElse(false)) {
            throw new ResourceNotFoundException("Published resource not found: " + resourceId);
        }
        if (bookmarkRepository.existsByLearnerIdAndResourceId(learnerId, resourceId)) throw new ConflictException("Resource is already bookmarked");
        return toResponse(bookmarkRepository.save(Bookmark.builder().learnerId(learnerId).resourceId(resourceId).build()));
    }
    @Transactional
    public void remove(Long resourceId) { bookmarkRepository.deleteByLearnerIdAndResourceId(SecurityUtils.principal().getId(), resourceId); }
    @Transactional(readOnly = true)
    public Page<BookmarkResponse> list(Pageable pageable) { return bookmarkRepository.findByLearnerId(SecurityUtils.principal().getId(), pageable).map(this::toResponse); }
    private BookmarkResponse toResponse(Bookmark b) { return new BookmarkResponse(b.getId(), b.getLearnerId(), b.getResourceId(), b.getCreatedAt()); }
}
