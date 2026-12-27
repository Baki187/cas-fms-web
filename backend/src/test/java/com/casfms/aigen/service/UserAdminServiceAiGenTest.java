package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.UserCreateRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.UserRepository;
import com.casfms.service.SessionService;
import com.casfms.service.UserAdminService;
import com.casfms.service.UserPermissionPolicy;

@ExtendWith(MockitoExtension.class)
@Tag("AI-AGENT")
class UserAdminServiceAiGenTest {

    private static final String ADMIN = "100001";
    private static final String SUPER_ADMIN = "900001";

    @Mock private UserRepository userRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    @Mock private SessionService sessionService;
    @Spy private UserPermissionPolicy permissionPolicy;
    @InjectMocks private UserAdminService service;

    private static User user(String serviceNumber, Role role) {
        User u = new User();
        u.setServiceNumber(serviceNumber);
        u.setRole(role);
        u.setActive(true);
        return u;
    }

    @Test
    @DisplayName("Parola 72 bayttan uzun olduğunda BusinessRuleException fırlatılır")
    void passwordTooLongThrowsException() {
        when(userRepository.findByServiceNumber(ADMIN)).thenReturn(Optional.of(user(ADMIN, Role.ADMIN)));
        when(userRepository.existsByServiceNumber("200002")).thenReturn(false);

        String longPassword = "a".repeat(73);
        UserCreateRequest request = new UserCreateRequest("200002", "Test User", "Teğmen", Role.PILOT, longPassword);

        assertThatThrownBy(() -> service.create(request, ADMIN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Parola çok uzun");
    }

    @Test
    @DisplayName("Rol değişmediğinde checkNotLastSuperAdmin ve audit çağrılmaz")
    void changeRoleSameRoleDoesNothing() {
        User target = user("200003", Role.ADMIN);
        target.setId(5L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(target));
        when(userRepository.findByServiceNumber(SUPER_ADMIN)).thenReturn(Optional.of(user(SUPER_ADMIN, Role.SUPER_ADMIN)));

        service.changeRole(5L, Role.ADMIN, SUPER_ADMIN);

        assertThat(target.getRole()).isEqualTo(Role.ADMIN);
        verify(auditLogRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    @DisplayName("Durum değişmediğinde (zaten aktifken aktif yapma) audit ve oturum sonlandırma çağrılmaz")
    void changeStatusSameStatusDoesNothing() {
        User target = user("200004", Role.PILOT);
        target.setId(6L);
        target.setActive(true);
        when(userRepository.findById(6L)).thenReturn(Optional.of(target));
        when(userRepository.findByServiceNumber(SUPER_ADMIN)).thenReturn(Optional.of(user(SUPER_ADMIN, Role.SUPER_ADMIN)));

        service.changeStatus(6L, true, SUPER_ADMIN);

        assertThat(target.isActive()).isTrue();
        verify(auditLogRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    @DisplayName("Zaten pasif SUPER_ADMIN askıya alınırken son aktif süper yönetici sorgusu, denetim kaydı ve oturum sonlandırma çağrılmaz")
    void inactiveSuperAdminCanBeSuspendedWithoutCheckingLastOne() {
        User target = user("900005", Role.SUPER_ADMIN);
        target.setId(7L);
        target.setActive(false);
        when(userRepository.findById(7L)).thenReturn(Optional.of(target));
        when(userRepository.findByServiceNumber(SUPER_ADMIN)).thenReturn(Optional.of(user(SUPER_ADMIN, Role.SUPER_ADMIN)));

        service.changeStatus(7L, false, SUPER_ADMIN);

        assertThat(target.isActive()).isFalse();
        verify(userRepository, never()).findByRoleAndActiveTrueOrderById(any());
        verify(auditLogRepository, never()).save(any()); // durum değişmediği için kayıt da yok
        verify(sessionService, never()).terminateAll(any());
    }
}
