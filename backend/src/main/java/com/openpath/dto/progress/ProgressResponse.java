package com.openpath.dto.progress;

import com.openpath.entity.enums.ProgressStatus;

import java.time.LocalDateTime;

public record ProgressResponse(Long id, Long enrollmentId, Long pathItemId, ProgressStatus status, LocalDateTime completedAt) {}
