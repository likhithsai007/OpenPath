package com.openpath.dto.resource;

import com.openpath.entity.enums.ResourceFormat;
import com.openpath.entity.enums.ResourceLevel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResourceUploadRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 120) String topic,
        @NotBlank @Size(max = 16) @Pattern(regexp = "[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*") String language,
        @NotNull ResourceLevel level,
        @NotNull ResourceFormat format,
        @NotNull @Min(1) Integer durationMinutes,
        Boolean lowBandwidth,
        @NotBlank String accessibilityAttrs
) {}
