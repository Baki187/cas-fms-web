package com.casfms.service;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AuditLog;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.AdminUserResponse;
import com.casfms.dto.AuditLogResponse;
import com.casfms.dto.UserCreateRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Kullanıcı yönetimi ve denetim kaydı (REQ-USER-01..03). */
@Service
@RequiredArgsConstructor
@Transactional
public class UserAdminService {

    static final String ROLE_CHANGED = "ROLE_CHANGED";
    static final String USER_SUSPENDED = "USER_SUSPENDED";
    static final String USER_ACTIVATED = "USER_ACTIVATED";
    private static final String ACTIVE = "ACTIVE";
    private static final String SUSPENDED = "SUSPENDED";

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> list() {
        return userRepository.findAll(Sort.by("serviceNumber")).stream().map(AdminUserResponse::from).toList();
    }

    public AdminUserResponse create(UserCreateRequest request) {
        if (userRepository.existsByServiceNumber(request.serviceNumber())) {
            throw new ConflictException("Bu sicil numarası zaten kayıtlı");
        }
        // BCrypt en fazla 72 bayt işler; Türkçe karakterler 2 bayt tutar
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessRuleException("Parola çok uzun");
        }
        User user = new User();
        user.setServiceNumber(request.serviceNumber());
        user.setFullName(request.fullName().strip());
        user.setRank(request.rank().strip());
        user.setRole(request.role());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        return AdminUserResponse.from(userRepository.save(user));
    }

    /** Rol gerçekten değişiyorsa eski ve yeni değer denetim kaydına yazılır (REQ-USER-02). */
    public AdminUserResponse changeRole(Long userId, Role newRole, String actorServiceNumber) {
        User target = find(userId);
        Role oldRole = target.getRole();
        if (oldRole != newRole) {
            target.setRole(newRole);
            audit(actorServiceNumber, ROLE_CHANGED, target, oldRole.name(), newRole.name());
        }
        return AdminUserResponse.from(target);
    }

    /** Askıya alma / etkinleştirme (REQ-USER-03). ADMIN kendi hesabını askıya alamaz. */
    public AdminUserResponse changeStatus(Long userId, boolean active, String actorServiceNumber) {
        User target = find(userId);
        if (!active && target.getServiceNumber().equals(actorServiceNumber)) {
            throw new BusinessRuleException("Kendi hesabınızı askıya alamazsınız");
        }
        if (target.isActive() != active) {
            target.setActive(active);
            audit(actorServiceNumber, active ? USER_ACTIVATED : USER_SUSPENDED, target,
                active ? SUSPENDED : ACTIVE, active ? ACTIVE : SUSPENDED);
        }
        return AdminUserResponse.from(target);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> auditLogs() {
        return auditLogRepository.findAllByOrderByCreatedAtDescIdDesc().stream().map(AuditLogResponse::from).toList();
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı"));
    }

    private void audit(String actorServiceNumber, String action, User target, String oldValue, String newValue) {
        AuditLog entry = new AuditLog();
        entry.setActor(userRepository.findByServiceNumber(actorServiceNumber)
            .orElseThrow(() -> new IllegalStateException("Oturumdaki kullanıcı bulunamadı")));
        entry.setAction(action);
        entry.setTargetUser(target);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        auditLogRepository.save(entry);
    }
}
