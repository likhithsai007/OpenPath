package com.openpath.dto.resource;

import com.openpath.entity.enums.ReviewDecision;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReviewRequest(@NotNull ReviewDecision decision, @NotBlank String checklistJson, String comments) {}
