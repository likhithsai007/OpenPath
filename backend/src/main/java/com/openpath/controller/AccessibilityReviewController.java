package com.openpath.controller;

import com.openpath.dto.resource.ResourceResponse;
import com.openpath.dto.resource.ReviewRequest;
import com.openpath.service.AccessibilityReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class AccessibilityReviewController {
    private final AccessibilityReviewService reviewService;

    @PatchMapping("/{id}/review")
    public ResourceResponse review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return reviewService.review(id, request);
    }
}
