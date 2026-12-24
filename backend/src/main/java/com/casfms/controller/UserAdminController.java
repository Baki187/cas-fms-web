package com.casfms.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.AdminUserResponse;
import com.casfms.dto.AuditLogResponse;
import com.casfms.dto.RoleChangeRequest;
import com.casfms.dto.StatusChangeRequest;
import com.casfms.dto.UserCreateRequest;
import com.casfms.service.UserAdminService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Kullanıcı Yönetimi")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping("/users")
    public List<AdminUserResponse> list() {
        return userAdminService.list();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponse create(@Valid @RequestBody UserCreateRequest request, Authentication authentication) {
        return userAdminService.create(request, authentication.getName());
    }

    @PatchMapping("/users/{id}/role")
    public AdminUserResponse changeRole(@PathVariable Long id, @Valid @RequestBody RoleChangeRequest request,
                                        Authentication authentication) {
        return userAdminService.changeRole(id, request.role(), authentication.getName());
    }

    @PatchMapping("/users/{id}/status")
    public AdminUserResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request,
                                          Authentication authentication) {
        return userAdminService.changeStatus(id, request.active(), authentication.getName());
    }

    @GetMapping("/audit-logs")
    public List<AuditLogResponse> auditLogs(Authentication authentication) {
        return userAdminService.auditLogs(authentication.getName());
    }
}
