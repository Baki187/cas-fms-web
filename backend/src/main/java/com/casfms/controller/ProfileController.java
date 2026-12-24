package com.casfms.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.PasswordChangeRequest;
import com.casfms.dto.UserResponse;
import com.casfms.service.ProfileService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Giriş yapmış her kullanıcının kendi profili (REQ-USER-06). */
@RestController
@RequestMapping("/api/profile")
@Tag(name = "Profil")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public UserResponse get(Authentication authentication) {
        return profileService.get(authentication.getName());
    }

    @PostMapping("/password")
    public UserResponse changePassword(@Valid @RequestBody PasswordChangeRequest request,
                                       Authentication authentication, HttpSession session) {
        return profileService.changePassword(authentication.getName(), request, session.getId());
    }
}
