package com.openpath.dto.bookmark;

import java.time.LocalDateTime;

public record BookmarkResponse(Long id, Long learnerId, Long resourceId, LocalDateTime createdAt) {}
