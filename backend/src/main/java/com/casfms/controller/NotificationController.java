package com.casfms.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.NotificationResponse;
import com.casfms.dto.PageResponse;
import com.casfms.dto.UnreadCountResponse;
import com.casfms.service.NotificationService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/** Bildirimler (REQ-NOTIF-01, REQ-NOTIF-02). Giriş yapmış her rol yalnızca kendi bildirimlerine erişir. */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Bildirimler")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public PageResponse<NotificationResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) Boolean read,
            Authentication authentication) {
        return notificationService.list(authentication.getName(), read, page, size);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(Authentication authentication) {
        return notificationService.unreadCount(authentication.getName());
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id, Authentication authentication) {
        return notificationService.markRead(id, authentication.getName());
    }

    @PatchMapping("/read-all")
    public UnreadCountResponse markAllRead(Authentication authentication) {
        return notificationService.markAllRead(authentication.getName());
    }
}
