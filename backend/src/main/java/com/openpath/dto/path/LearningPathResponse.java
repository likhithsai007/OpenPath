package com.openpath.dto.path;

import com.openpath.entity.enums.LearningPathStatus;

import java.time.LocalDateTime;
import java.util.List;

public record LearningPathResponse(Long id, Long creatorId, String title, String description,
                                   LearningPathStatus status, List<PathItemResponse> items,
                                   LocalDateTime createdAt, LocalDateTime updatedAt) {}
