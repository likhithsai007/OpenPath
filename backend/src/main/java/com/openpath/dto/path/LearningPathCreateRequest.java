package com.openpath.dto.path;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record LearningPathCreateRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 5000) String description,
        @Valid List<PathItemRequest> items) {}
