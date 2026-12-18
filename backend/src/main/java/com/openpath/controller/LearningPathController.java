package com.openpath.controller;

import com.openpath.dto.enrollment.EnrollmentResponse;
import com.openpath.dto.path.LearningPathCreateRequest;
import com.openpath.dto.path.LearningPathResponse;
import com.openpath.service.LearningPathService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/learning-paths")
@RequiredArgsConstructor
public class LearningPathController {
    private final LearningPathService service;

    @PostMapping
    public ResponseEntity<LearningPathResponse> create(@Valid @RequestBody LearningPathCreateRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request)); }
    @GetMapping
    public Page<LearningPathResponse> list(@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) { return service.list(pageable); }
    @GetMapping("/{id}")
    public LearningPathResponse get(@PathVariable Long id) { return service.get(id); }
    @PostMapping("/{id}/publish")
    public LearningPathResponse publish(@PathVariable Long id) { return service.publish(id); }
    @PostMapping("/{id}/enroll")
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable Long id) { return ResponseEntity.status(HttpStatus.CREATED).body(service.enroll(id)); }
}
