package com.casfms.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.AnnouncementResponse;
import com.casfms.service.SystemSettingCache;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Giriş yapmış herkesin okuduğu sistem bilgileri (REQ-SYS-01). */
@RestController
@RequestMapping("/api/system")
@Tag(name = "Sistem")
@RequiredArgsConstructor
public class SystemController {

    private final SystemSettingCache settings;

    @GetMapping("/announcement")
    public AnnouncementResponse announcement() {
        return new AnnouncementResponse(settings.activeAnnouncement());
    }
}
