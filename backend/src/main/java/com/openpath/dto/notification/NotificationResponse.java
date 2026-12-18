package com.openpath.dto.notification;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String type, String message, LocalDateTime createdAt, LocalDateTime readAt) {}
