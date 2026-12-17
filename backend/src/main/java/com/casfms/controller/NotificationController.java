package com.casfms.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.NotificationResponse;
import com.casfms.dto.UnreadCountResponse;
import com.casfms.service.NotificationService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Bildirimler (REQ-NOTIF-01). Giriş yapmış her rol yalnızca kendi bildirimlerine erişir. */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Bildirimler")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public List<NotificationResponse> list(Authentication authentication) {
        return notificationService.list(authentication.getName());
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
