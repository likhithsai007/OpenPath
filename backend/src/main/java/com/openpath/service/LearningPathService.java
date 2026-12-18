package com.openpath.service;

import com.openpath.dto.enrollment.EnrollmentResponse;
import com.openpath.dto.path.LearningPathCreateRequest;
import com.openpath.dto.path.LearningPathResponse;
import com.openpath.dto.path.PathItemRequest;
import com.openpath.dto.path.PathItemResponse;
import com.openpath.entity.Enrollment;
import com.openpath.entity.LearningPath;
import com.openpath.entity.PathItem;
import com.openpath.entity.enums.LearningPathStatus;
import com.openpath.entity.enums.ResourceStatus;
import com.openpath.exception.BusinessRuleException;
import com.openpath.exception.ConflictException;
import com.openpath.exception.ForbiddenOperationException;
import com.openpath.exception.ResourceNotFoundException;
import com.openpath.repository.EnrollmentRepository;
import com.openpath.repository.LearningPathRepository;
import com.openpath.repository.LearningResourceRepository;
import com.openpath.repository.PathItemRepository;
import com.openpath.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LearningPathService {
    private final LearningPathRepository pathRepository;
    private final PathItemRepository itemRepository;
    private final LearningResourceRepository resourceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NotificationService notificationService;

    @Transactional
    public LearningPathResponse create(LearningPathCreateRequest request) {
        Long creatorId = SecurityUtils.principal().getId();
        List<PathItemRequest> requested = request.items() == null ? List.of() : request.items();
        ensureUniqueSequences(requested);
        LearningPath path = pathRepository.save(LearningPath.builder().creatorId(creatorId).title(request.title().trim()).description(request.description()).status(LearningPathStatus.DRAFT).build());
        List<PathItem> items = new ArrayList<>();
        for (PathItemRequest item : requested) {
            if (!resourceRepository.existsById(item.resourceId())) throw new ResourceNotFoundException("Resource not found: " + item.resourceId());
            items.add(PathItem.builder().pathId(path.getId()).resourceId(item.resourceId()).sequenceNo(item.sequenceNo()).build());
        }
        items = itemRepository.saveAll(items);
        Map<Integer, Long> sequenceToId = items.stream().collect(Collectors.toMap(PathItem::getSequenceNo, PathItem::getId));
        for (int i = 0; i < requested.size(); i++) {
            Long requestedPrerequisite = requested.get(i).prerequisiteItemId();
            Integer prerequisiteSequence = requested.get(i).prerequisiteSequenceNo();
            if (requestedPrerequisite != null && prerequisiteSequence != null) throw new BusinessRuleException("Choose either a prerequisite item or a prerequisite step, not both");
            if (requestedPrerequisite == null && prerequisiteSequence == null) continue;
            Long resolved = prerequisiteSequence != null ? sequenceToId.get(prerequisiteSequence)
                    : items.stream().map(PathItem::getId).filter(requestedPrerequisite::equals).findFirst().orElse(null);
            if (resolved == null) throw new BusinessRuleException("Prerequisite item must belong to this path");
            if (Objects.equals(resolved, items.get(i).getId())) throw new BusinessRuleException("An item cannot be its own prerequisite");
            items.get(i).setPrerequisiteItemId(resolved);
        }
        validateAcyclic(items);
        itemRepository.saveAll(items);
        return toResponse(path, items);
    }

    @Transactional(readOnly = true)
    public Page<LearningPathResponse> list(Pageable pageable) {
        return pathRepository.findByStatus(LearningPathStatus.PUBLISHED, pageable).map(p -> toResponse(p, itemRepository.findByPathIdOrderBySequenceNoAsc(p.getId())));
    }

    @Transactional(readOnly = true)
    public LearningPathResponse get(Long id) {
        LearningPath path = find(id);
        if (path.getStatus() != LearningPathStatus.PUBLISHED) {
            Long currentUserId;
            try { currentUserId = SecurityUtils.principal().getId(); }
            catch (com.openpath.exception.UnauthorizedException ex) { throw new ResourceNotFoundException("Published path not found"); }
            if (!path.getCreatorId().equals(currentUserId)) throw new ResourceNotFoundException("Published path not found");
        }
        return toResponse(path, itemRepository.findByPathIdOrderBySequenceNoAsc(id));
    }

    @Transactional
    public LearningPathResponse publish(Long id) {
        LearningPath path = find(id);
        requireCreator(path);
        List<PathItem> items = itemRepository.findByPathIdOrderBySequenceNoAsc(id);
        if (items.isEmpty()) throw new BusinessRuleException("A learning path must contain at least one resource");
        for (PathItem item : items) {
            if (!resourceRepository.findById(item.getResourceId()).map(r -> r.getStatus() == ResourceStatus.PUBLISHED).orElse(false)) throw new BusinessRuleException("All path resources must be published");
        }
        validateAcyclic(items); path.setStatus(LearningPathStatus.PUBLISHED);
        return toResponse(pathRepository.save(path), items);
    }

    @Transactional
    public EnrollmentResponse enroll(Long pathId) {
        LearningPath path = find(pathId);
        if (path.getStatus() != LearningPathStatus.PUBLISHED) throw new BusinessRuleException("Only published paths can be joined");
        Long learnerId = SecurityUtils.principal().getId();
        if (enrollmentRepository.existsByPathIdAndLearnerId(pathId, learnerId)) throw new ConflictException("Already enrolled in this path");
        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder().pathId(pathId).learnerId(learnerId).build());
        notificationService.notify(learnerId, "PATH_ENROLLMENT", "You joined the learning path '" + path.getTitle() + "'.");
        notificationService.notify(path.getCreatorId(), "PATH_ENROLLMENT", "A learner joined your learning path '" + path.getTitle() + "'.");
        return toEnrollmentResponse(enrollment);
    }

    public LearningPath find(Long id) { return pathRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Learning path not found: " + id)); }
    private void requireCreator(LearningPath path) { if (!path.getCreatorId().equals(SecurityUtils.principal().getId())) throw new ForbiddenOperationException("Only the path creator can update this path"); }
    private void ensureUniqueSequences(List<PathItemRequest> items) { if (items.stream().map(PathItemRequest::sequenceNo).distinct().count() != items.size()) throw new ConflictException("Path sequence numbers must be unique"); }
    private void validateAcyclic(List<PathItem> items) {
        Map<Long, PathItem> byId = items.stream().collect(Collectors.toMap(PathItem::getId, Function.identity()));
        for (PathItem item : items) { Set<Long> seen = new HashSet<>(); Long cursor = item.getPrerequisiteItemId(); while (cursor != null) { if (!seen.add(cursor) || Objects.equals(cursor, item.getId())) throw new BusinessRuleException("Circular prerequisite dependency detected"); PathItem next = byId.get(cursor); if (next == null) throw new BusinessRuleException("Prerequisite item must belong to this path"); cursor = next.getPrerequisiteItemId(); } }
    }
    private LearningPathResponse toResponse(LearningPath path, List<PathItem> items) {
        var resources = resourceRepository.findAllById(items.stream().map(PathItem::getResourceId).toList()).stream()
                .collect(Collectors.toMap(com.openpath.entity.LearningResource::getId, Function.identity()));
        return new LearningPathResponse(path.getId(), path.getCreatorId(), path.getTitle(), path.getDescription(), path.getStatus(),
                items.stream().map(i -> {
                    var resource = resources.get(i.getResourceId());
                    return new PathItemResponse(i.getId(), i.getResourceId(), i.getSequenceNo(), i.getPrerequisiteItemId(),
                            resource == null ? "Unavailable resource" : resource.getTitle(), resource == null ? 0 : resource.getDurationMinutes());
                }).toList(), path.getCreatedAt(), path.getUpdatedAt());
    }
    public EnrollmentResponse toEnrollmentResponse(Enrollment e) { return new EnrollmentResponse(e.getId(), e.getPathId(), e.getLearnerId(), e.getEnrolledAt(), e.getStatus()); }
}
