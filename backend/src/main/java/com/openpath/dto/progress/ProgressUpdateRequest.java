package com.openpath.dto.progress;

import com.openpath.entity.enums.ProgressStatus;
import jakarta.validation.constraints.NotNull;

public record ProgressUpdateRequest(@NotNull ProgressStatus status) {}
