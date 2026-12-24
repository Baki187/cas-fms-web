package com.casfms.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.AdminUserResponse;
import com.casfms.dto.SettingResponse;
import com.casfms.dto.SettingUpdateRequest;
import com.casfms.dto.UserCreateRequest;
import com.casfms.service.SystemSettingService;
import com.casfms.service.UserAdminService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Yalnızca SUPER_ADMIN: yönetici hesapları ve sistem ayarları (REQ-USER-04, REQ-SYS-01..03). */
@RestController
@RequestMapping("/api/super-admin")
@Tag(name = "Süper Yönetici")
@RequiredArgsConstructor
public class SuperAdminController {

    private final UserAdminService userAdminService;
    private final SystemSettingService systemSettingService;

    @GetMapping("/admins")
    public List<AdminUserResponse> admins() {
        return userAdminService.listAdmins();
    }

    @PostMapping("/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponse createAdmin(@Valid @RequestBody UserCreateRequest request,
                                         Authentication authentication) {
        return userAdminService.createAdmin(request, authentication.getName());
    }

    @GetMapping("/settings")
    public List<SettingResponse> settings() {
        return systemSettingService.list();
    }

    @PutMapping("/settings/{key}")
    public SettingResponse updateSetting(@PathVariable String key, @Valid @RequestBody SettingUpdateRequest request,
                                         Authentication authentication) {
        return systemSettingService.update(key, request.value(), authentication.getName());
    }
}
