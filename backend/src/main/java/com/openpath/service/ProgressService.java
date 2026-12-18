package com.openpath.service;

import com.openpath.dto.progress.ProgressResponse;
import com.openpath.dto.progress.ProgressUpdateRequest;
import com.openpath.entity.Enrollment;
import com.openpath.entity.PathItem;
import com.openpath.entity.Progress;
import com.openpath.entity.enums.EnrollmentStatus;
import com.openpath.entity.enums.ProgressStatus;
import com.openpath.exception.BusinessRuleException;
import com.openpath.exception.ForbiddenOperationException;
import com.openpath.exception.ResourceNotFoundException;
import com.openpath.repository.EnrollmentRepository;
import com.openpath.repository.PathItemRepository;
import com.openpath.repository.ProgressRepository;
import com.openpath.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.openpath.dto.enrollment.EnrollmentResponse;

@Service
@RequiredArgsConstructor
public class ProgressService {
    private final EnrollmentRepository enrollmentRepository;
    private final PathItemRepository itemRepository;
    private final ProgressRepository progressRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public java.util.List<EnrollmentResponse> listMine() {
        return enrollmentRepository.findByLearnerId(SecurityUtils.principal().getId()).stream()
                .map(e -> new EnrollmentResponse(e.getId(), e.getPathId(), e.getLearnerId(), e.getEnrolledAt(), e.getStatus())).toList();
    }

    @Transactional(readOnly = true)
    public java.util.List<ProgressResponse> listProgress(Long enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + enrollmentId));
        if (!enrollment.getLearnerId().equals(SecurityUtils.principal().getId())) {
            throw new ForbiddenOperationException("Only the enrolled learner can view progress");
        }
        return progressRepository.findByEnrollmentId(enrollmentId).stream()
                .map(p -> new ProgressResponse(p.getId(), p.getEnrollmentId(), p.getPathItemId(), p.getStatus(), p.getCompletedAt())).toList();
    }

    @Transactional
    public ProgressResponse update(Long enrollmentId, Long itemId, ProgressUpdateRequest request) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId).orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + enrollmentId));
        if (!enrollment.getLearnerId().equals(SecurityUtils.principal().getId())) throw new ForbiddenOperationException("Only the enrolled learner can update progress");
        PathItem item = itemRepository.findById(itemId).orElseThrow(() -> new ResourceNotFoundException("Path item not found: " + itemId));
        if (!item.getPathId().equals(enrollment.getPathId())) throw new BusinessRuleException("Path item does not belong to this enrollment");
        if (request.status() == ProgressStatus.COMPLETED && item.getPrerequisiteItemId() != null && progressRepository.findByEnrollmentIdAndPathItemId(enrollmentId, item.getPrerequisiteItemId()).map(p -> p.getStatus() == ProgressStatus.COMPLETED).orElse(false) == false) throw new BusinessRuleException("Complete the prerequisite item first");
        Progress progress = progressRepository.findByEnrollmentIdAndPathItemId(enrollmentId, itemId).orElseGet(() -> Progress.builder().enrollmentId(enrollmentId).pathItemId(itemId).build());
        progress.setStatus(request.status()); progress = progressRepository.save(progress);
        if (request.status() == ProgressStatus.COMPLETED) notificationService.notify(enrollment.getLearnerId(), "PROGRESS_COMPLETED", "You completed a step in your learning path.");
        long total = itemRepository.findByPathIdOrderBySequenceNoAsc(enrollment.getPathId()).size();
        if (total > 0 && progressRepository.countByEnrollmentIdAndStatus(enrollmentId, ProgressStatus.COMPLETED) >= total) enrollment.setStatus(EnrollmentStatus.COMPLETED); else if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollmentRepository.save(enrollment);
        return new ProgressResponse(progress.getId(), progress.getEnrollmentId(), progress.getPathItemId(), progress.getStatus(), progress.getCompletedAt());
    }
}
