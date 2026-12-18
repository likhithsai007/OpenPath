package com.openpath.service;

import com.openpath.dto.resource.ResourceResponse;
import com.openpath.dto.resource.ReviewRequest;
import com.openpath.entity.AccessibilityReview;
import com.openpath.entity.LearningResource;
import com.openpath.entity.enums.ResourceStatus;
import com.openpath.entity.enums.ReviewDecision;
import com.openpath.exception.BusinessRuleException;
import com.openpath.repository.AccessibilityReviewRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openpath.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccessibilityReviewService {
    private final AccessibilityReviewRepository reviewRepository;
    private final ResourceService resourceService;
    private final NotificationService notificationService;

    @Transactional
    public ResourceResponse review(Long resourceId, ReviewRequest request) {
        JsonNode checklist;
        try { checklist = new ObjectMapper().readTree(request.checklistJson()); }
        catch (Exception ex) { throw new BusinessRuleException("Checklist must be valid JSON"); }
        if (checklist == null || !checklist.isObject()) throw new BusinessRuleException("Checklist must be a JSON object");
        for (String key : java.util.List.of("captions", "keyboardNavigation", "altText", "contrast", "documentFormat")) {
            if (!checklist.has(key) || !checklist.get(key).isBoolean()) throw new BusinessRuleException("Checklist must include Boolean " + key);
        }
        LearningResource resource = resourceService.find(resourceId);
        if (resource.getStatus() != ResourceStatus.SUBMITTED) throw new BusinessRuleException("Only submitted resources can be reviewed");
        AccessibilityReview review = reviewRepository.findByResourceId(resourceId).orElseGet(AccessibilityReview::new);
        review.setResourceId(resourceId); review.setReviewerId(SecurityUtils.principal().getId());
        review.setChecklistJson(request.checklistJson()); review.setDecision(request.decision()); review.setComments(request.comments());
        reviewRepository.save(review);
        resource.setStatus(request.decision() == ReviewDecision.APPROVED ? ResourceStatus.APPROVED : ResourceStatus.CHANGES_REQUESTED);
        notificationService.notify(resource.getContributorId(), "RESOURCE_REVIEW", "Your resource '" + resource.getTitle() + "' was reviewed: " + request.decision());
        return resourceService.toResponse(resource);
    }
}
