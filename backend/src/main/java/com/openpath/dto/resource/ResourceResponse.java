package com.openpath.dto.resource;

import com.openpath.entity.enums.ResourceFormat;
import com.openpath.entity.enums.ResourceLevel;
import com.openpath.entity.enums.ResourceStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ResourceResponse(
        Long id, Long contributorId, String title, String topic, String language,
        ResourceLevel level, ResourceFormat format, Integer durationMinutes, String url,
        BigDecimal fileSizeMb, Boolean lowBandwidth, String accessibilityAttrs,
        ResourceStatus status, LocalDateTime createdAt, LocalDateTime updatedAt,
        String originalFilename, String contentType, Boolean uploadedFile) {}
