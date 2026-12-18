package com.openpath.controller;

import com.openpath.dto.notification.NotificationResponse;
import com.openpath.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/notifications") @RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;
    @GetMapping public Page<NotificationResponse> list(@PageableDefault(size=20) Pageable pageable) { return service.list(pageable); }
    @PatchMapping("/{id}/read") public NotificationResponse markRead(@PathVariable Long id) { return service.markRead(id); }
}
