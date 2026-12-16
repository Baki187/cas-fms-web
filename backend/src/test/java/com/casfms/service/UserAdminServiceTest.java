package com.casfms.service;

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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.casfms.domain.AuditLog;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.UserCreateRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.ConflictException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    private static final String ADMIN = "100001";

    @Mock private UserRepository userRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private UserAdminService service;

    private static User user(String serviceNumber, Role role) {
        User user = new User();
        user.setServiceNumber(serviceNumber);
        user.setRole(role);
        return user;
    }

    @Test
    @Tag("REQ-USER-02")
    @DisplayName("REQ-USER-02: Rol değişince eski ve yeni rol AuditLog'a kaydedilir")
    void roleChangeIsAudited() {
        User admin = user(ADMIN, Role.ADMIN);
        User target = user("200001", Role.PLANNER);
        when(userRepository.findById(7L)).thenReturn(Optional.of(target));
        when(userRepository.findByServiceNumber(ADMIN)).thenReturn(Optional.of(admin));

        service.changeRole(7L, Role.PILOT, ADMIN);

        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(saved.capture());
        assertThat(saved.getValue().getAction()).isEqualTo("ROLE_CHANGED");
        assertThat(saved.getValue().getOldValue()).isEqualTo("PLANNER");
        assertThat(saved.getValue().getNewValue()).isEqualTo("PILOT");
        assertThat(saved.getValue().getActor()).isSameAs(admin);
        assertThat(saved.getValue().getTargetUser()).isSameAs(target);
        assertThat(target.getRole()).isEqualTo(Role.PILOT);
    }

    @Test
    @Tag("REQ-USER-03")
    @DisplayName("REQ-USER-03: ADMIN kendi hesabını askıya alamaz")
    void adminCannotSuspendOwnAccount() {
        User admin = user(ADMIN, Role.ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.changeStatus(1L, false, ADMIN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Kendi hesabınızı askıya alamazsınız");

        assertThat(admin.isActive()).isTrue();
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-USER-01")
    @DisplayName("REQ-USER-01: Aynı sicil no → ConflictException, kayıt yapılmaz")
    void duplicateServiceNumberIsRejected() {
        when(userRepository.existsByServiceNumber("200001")).thenReturn(true);
        var request = new UserCreateRequest("200001", "Yeni Kullanıcı", "Ütğm.", Role.PILOT, "Test1234!");

        assertThatThrownBy(() -> service.create(request))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Bu sicil numarası zaten kayıtlı");

        verify(userRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-USER-01")
    @DisplayName("REQ-USER-01: Yeni kullanıcının parolası encoder'dan geçirilerek kaydedilir")
    void passwordIsEncodedBeforeSave() {
        when(passwordEncoder.encode("Test1234!")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        service.create(new UserCreateRequest("400001", "Yeni Kullanıcı", "Ütğm.", Role.PILOT, "Test1234!"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        verify(passwordEncoder).encode("Test1234!");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hash");
    }
}
