package com.casfms.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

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

/** Kullanıcı yönetimi ve denetim kaydı (REQ-USER-01..05). Kimin kimi yönetebileceği: {@link UserPermissionPolicy}. */
@Service
@RequiredArgsConstructor
@Transactional
public class UserAdminService {

    static final String ROLE_CHANGED = "ROLE_CHANGED";
    static final String USER_SUSPENDED = "USER_SUSPENDED";
    static final String USER_ACTIVATED = "USER_ACTIVATED";
    private static final String ACTIVE = "ACTIVE";
    private static final String SUSPENDED = "SUSPENDED";
    private static final Set<Role> ADMIN_ROLES = Set.of(Role.SUPER_ADMIN, Role.ADMIN);

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserPermissionPolicy permissionPolicy;
    private final SessionService sessionService;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> list() {
        return userRepository.findAll(Sort.by("serviceNumber")).stream().map(AdminUserResponse::from).toList();
    }

    /** ADMIN ve SUPER_ADMIN rolündeki kullanıcılar. */
    @Transactional(readOnly = true)
    public List<AdminUserResponse> listAdmins() {
        return userRepository.findByRoleInOrderByServiceNumber(ADMIN_ROLES).stream()
            .map(AdminUserResponse::from).toList();
    }

    /** Yönetici hesabı ekler; diğer kurallar {@link #create} ile aynıdır. */
    public AdminUserResponse createAdmin(UserCreateRequest request, String actorServiceNumber) {
        if (!ADMIN_ROLES.contains(request.role())) {
            throw new BusinessRuleException("Rol, Yönetici veya Süper Yönetici olmalıdır");
        }
        return create(request, actorServiceNumber);
    }

    public AdminUserResponse create(UserCreateRequest request, String actorServiceNumber) {
        permissionPolicy.checkCanAssign(actor(actorServiceNumber).getRole(), request.role());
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

    /** Rol gerçekten değişiyorsa eski ve yeni değer denetim kaydına yazılır, açık oturumlar sonlandırılır (REQ-USER-02). */
    public AdminUserResponse changeRole(Long userId, Role newRole, String actorServiceNumber) {
        User target = find(userId);
        User actor = actor(actorServiceNumber);
        permissionPolicy.checkCanManage(actor.getRole(), target.getRole());
        permissionPolicy.checkCanAssign(actor.getRole(), newRole);
        Role oldRole = target.getRole();
        if (oldRole != newRole) {
            checkNotLastSuperAdmin(target);
            target.setRole(newRole);
            audit(actor, ROLE_CHANGED, target, oldRole.name(), newRole.name());
            sessionService.terminateAll(target.getServiceNumber());
        }
        return AdminUserResponse.from(target);
    }

    /** Askıya alma / etkinleştirme (REQ-USER-03). Askıya alınanın açık oturumları sonlandırılır. Kimse kendi hesabını askıya alamaz. */
    public AdminUserResponse changeStatus(Long userId, boolean active, String actorServiceNumber) {
        User target = find(userId);
        if (!active && target.getServiceNumber().equals(actorServiceNumber)) {
            throw new BusinessRuleException("Kendi hesabınızı askıya alamazsınız");
        }
        User actor = actor(actorServiceNumber);
        permissionPolicy.checkCanManage(actor.getRole(), target.getRole());
        if (target.isActive() != active) {
            checkNotLastSuperAdmin(target);
            target.setActive(active);
            audit(actor, active ? USER_ACTIVATED : USER_SUSPENDED, target,
                active ? SUSPENDED : ACTIVE, active ? ACTIVE : SUSPENDED);
            if (!active) {
                sessionService.terminateAll(target.getServiceNumber());
            }
        }
        return AdminUserResponse.from(target);
    }

    /** SUPER_ADMIN tüm kayıtları, ADMIN yalnızca yönetebildiği kullanıcıların kayıtlarını görür. */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> auditLogs(String actorServiceNumber) {
        List<AuditLog> logs = actor(actorServiceNumber).getRole() == Role.SUPER_ADMIN
            ? auditLogRepository.findAllByOrderByCreatedAtDescIdDesc()
            : auditLogRepository.findByTargetUserRoleInOrderByCreatedAtDescIdDesc(
                UserPermissionPolicy.MANAGED_BY_ADMIN);
        return logs.stream().map(AuditLogResponse::from).toList();
    }

    /** Panodaki son 10 kayıt; görünürlük kuralı {@link #auditLogs} ile aynıdır (REQ-DASH-02). */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> recentAuditLogs(String actorServiceNumber) {
        List<AuditLog> logs = actor(actorServiceNumber).getRole() == Role.SUPER_ADMIN
            ? auditLogRepository.findTop10ByOrderByCreatedAtDescIdDesc()
            : auditLogRepository.findTop10ByTargetUserRoleInOrderByCreatedAtDescIdDesc(
                UserPermissionPolicy.MANAGED_BY_ADMIN);
        return logs.stream().map(AuditLogResponse::from).toList();
    }

    /**
     * Aktif bir SUPER_ADMIN'in askıya alınmasından veya rolünün değişmesinden önce çağrılır (REQ-USER-05).
     * Askıdaki süper yönetici aktif sayısını etkilemediği için kontrol edilmez.
     */
    private void checkNotLastSuperAdmin(User target) {
        if (target.getRole() == Role.SUPER_ADMIN && target.isActive()
                && userRepository.findByRoleAndActiveTrueOrderById(Role.SUPER_ADMIN).size() <= 1) {
            throw new BusinessRuleException("Sistemde en az bir aktif süper yönetici kalmalı");
        }
    }

    private User actor(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber)
            .orElseThrow(() -> new IllegalStateException("Oturumdaki kullanıcı bulunamadı"));
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı"));
    }

    private void audit(User actor, String action, User target, String oldValue, String newValue) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setAction(action);
        entry.setTargetUser(target);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        auditLogRepository.save(entry);
    }
}
