package com.openpath.dto.path;

public record PathItemResponse(Long id, Long resourceId, Integer sequenceNo, Long prerequisiteItemId,
                               String resourceTitle, Integer durationMinutes) {}
