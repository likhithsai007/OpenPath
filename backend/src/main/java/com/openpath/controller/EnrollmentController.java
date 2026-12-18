package com.openpath.controller;

import com.openpath.dto.progress.ProgressResponse;
import com.openpath.dto.progress.ProgressUpdateRequest;
import com.openpath.service.ProgressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {
    private final ProgressService progressService;
    @GetMapping
    public java.util.List<com.openpath.dto.enrollment.EnrollmentResponse> listMine() { return progressService.listMine(); }
    @GetMapping("/{enrollmentId}/progress")
    public java.util.List<ProgressResponse> listProgress(@PathVariable Long enrollmentId) { return progressService.listProgress(enrollmentId); }
    @PatchMapping("/{enrollmentId}/progress/{itemId}")
    public ProgressResponse updateProgress(@PathVariable Long enrollmentId, @PathVariable Long itemId, @Valid @RequestBody ProgressUpdateRequest request) { return progressService.update(enrollmentId, itemId, request); }
}
