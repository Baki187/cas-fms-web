package com.casfms.service;

import java.nio.charset.StandardCharsets;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AuditLog;
import com.casfms.domain.User;
import com.casfms.dto.PasswordChangeRequest;
import com.casfms.dto.UserResponse;
import com.casfms.exception.InvalidFieldException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Kullanıcının kendi profili ve parolası (REQ-USER-06). */
@Service
@RequiredArgsConstructor
@Transactional
public class ProfileService {

    static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
    /** BCrypt en fazla 72 bayt işler; Türkçe karakterler 2 bayt tutar. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;

    @Transactional(readOnly = true)
    public UserResponse get(String serviceNumber) {
        return UserResponse.from(find(serviceNumber));
    }

    /**
     * Parolayı değiştirir, denetim kaydına yazar (parola değerleri yazılmaz) ve verilen oturum dışındaki
     * oturumları sonlandırır. En az 8 karakter kuralı PasswordChangeRequest'tedir.
     */
    public UserResponse changePassword(String serviceNumber, PasswordChangeRequest request, String currentSessionId) {
        User user = find(serviceNumber);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidFieldException("currentPassword", "Mevcut parola hatalı");
        }
        validateNewPassword(request);

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        AuditLog entry = new AuditLog();
        entry.setActor(user);
        entry.setAction(PASSWORD_CHANGED);
        entry.setTargetUser(user);
        auditLogRepository.save(entry);
        sessionService.terminateOthers(serviceNumber, currentSessionId);
        return UserResponse.from(user);
    }

    private static void validateNewPassword(PasswordChangeRequest request) {
        String newPassword = request.newPassword();
        if (newPassword.isBlank()) { // giriş formu boş parola kabul etmez: kullanıcı dışarıda kalırdı
            throw new InvalidFieldException("newPassword", "Parola yalnızca boşluklardan oluşamaz");
        }
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new InvalidFieldException("newPassword", "Parola çok uzun");
        }
        if (newPassword.equals(request.currentPassword())) {
            throw new InvalidFieldException("newPassword", "Yeni parola mevcut paroladan farklı olmalıdır");
        }
        if (!newPassword.equals(request.newPasswordConfirm())) {
            throw new InvalidFieldException("newPasswordConfirm", "Parolalar eşleşmiyor");
        }
    }

    private User find(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber)
            .orElseThrow(() -> new IllegalStateException("Oturumdaki kullanıcı bulunamadı"));
    }
}
