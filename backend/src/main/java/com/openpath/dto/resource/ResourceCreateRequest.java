package com.openpath.dto.resource;

import com.openpath.entity.enums.ResourceFormat;
import com.openpath.entity.enums.ResourceLevel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record ResourceCreateRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 120) String topic,
        @NotBlank @Size(max = 16) @Pattern(regexp = "[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*") String language,
        @NotNull ResourceLevel level,
        @NotNull ResourceFormat format,
        @NotNull @Min(1) Integer durationMinutes,
        @NotBlank @Size(max = 1024) String url,
        @DecimalMin(value = "0.0", inclusive = true) @Digits(integer = 6, fraction = 2) BigDecimal fileSizeMb,
        Boolean lowBandwidth,
        @NotBlank String accessibilityAttrs
) {}
