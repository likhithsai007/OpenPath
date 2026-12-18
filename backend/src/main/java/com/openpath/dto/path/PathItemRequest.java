package com.openpath.dto.path;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PathItemRequest(@NotNull @Positive Long resourceId, @NotNull @Positive Integer sequenceNo,
                              Long prerequisiteItemId, @Positive Integer prerequisiteSequenceNo) {}
