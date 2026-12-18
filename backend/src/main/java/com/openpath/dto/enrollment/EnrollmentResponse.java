package com.openpath.dto.enrollment;

import com.openpath.entity.enums.EnrollmentStatus;
import java.time.LocalDateTime;

public record EnrollmentResponse(Long id, Long pathId, Long learnerId, LocalDateTime enrolledAt, EnrollmentStatus status) {}
