package com.openpath.service;

import com.openpath.dto.notification.NotificationResponse;
import com.openpath.entity.Notification;
import com.openpath.exception.ResourceNotFoundException;
import com.openpath.repository.NotificationRepository;
import com.openpath.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service @RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repository;

    @Transactional
    public void notify(Long userId, String type, String message) {
        if (userId != null) repository.save(Notification.builder().userId(userId).type(type).message(message).build());
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(Pageable pageable) {
        return repository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.principal().getId(), pageable).map(this::response);
    }

    @Transactional
    public NotificationResponse markRead(Long id) {
        Notification notification = repository.findByIdAndUserId(id, SecurityUtils.principal().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        if (notification.getReadAt() == null) notification.setReadAt(LocalDateTime.now());
        return response(notification);
    }

    private NotificationResponse response(Notification n) { return new NotificationResponse(n.getId(), n.getType(), n.getMessage(), n.getCreatedAt(), n.getReadAt()); }
}
