package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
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
    private static final String SUPER_ADMIN = "900001";
    private static final String LAST_SUPER_ADMIN = "Sistemde en az bir aktif süper yönetici kalmalı";

    @Mock private UserRepository userRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private SessionService sessionService;
    @Spy private UserPermissionPolicy permissionPolicy; // gerçek kurallar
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
        when(userRepository.findByServiceNumber(ADMIN)).thenReturn(Optional.of(user(ADMIN, Role.ADMIN)));
        when(userRepository.existsByServiceNumber("200001")).thenReturn(true);
        var request = new UserCreateRequest("200001", "Yeni Kullanıcı", "Ütğm.", Role.PILOT, "Test1234!");

        assertThatThrownBy(() -> service.create(request, ADMIN))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Bu sicil numarası zaten kayıtlı");

        verify(userRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-USER-01")
    @DisplayName("REQ-USER-01: Yeni kullanıcının parolası encoder'dan geçirilerek kaydedilir")
    void passwordIsEncodedBeforeSave() {
        when(userRepository.findByServiceNumber(ADMIN)).thenReturn(Optional.of(user(ADMIN, Role.ADMIN)));
        when(passwordEncoder.encode("Test1234!")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        service.create(new UserCreateRequest("400001", "Yeni Kullanıcı", "Ütğm.", Role.PILOT, "Test1234!"), ADMIN);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        verify(passwordEncoder).encode("Test1234!");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hash");
    }

    /**
     * Sınır değer (REQ-USER-05): aktif SUPER_ADMIN sayısı 1 → reddedilir, 2 → izin verilir.
     * Hedef (id 9) aktif bir SUPER_ADMIN'dir ve sayıya dahildir. İşlemi yapan başka bir süper yöneticidir ki
     * "kendi hesabı" kuralı devreye girmesin.
     */
    private User superAdminTarget(int activeSuperAdmins) {
        User target = user("900002", Role.SUPER_ADMIN);
        User actor = user(SUPER_ADMIN, Role.SUPER_ADMIN);
        when(userRepository.findById(9L)).thenReturn(Optional.of(target));
        when(userRepository.findByServiceNumber(SUPER_ADMIN)).thenReturn(Optional.of(actor));
        when(userRepository.findByRoleAndActiveTrueOrderById(Role.SUPER_ADMIN))
            .thenReturn(List.of(target, actor).subList(0, activeSuperAdmins));
        return target;
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Aktif SUPER_ADMIN sayısı 1 iken askıya alma → BusinessRuleException (422)")
    void lastSuperAdminCannotBeSuspended() {
        User target = superAdminTarget(1);

        assertThatThrownBy(() -> service.changeStatus(9L, false, SUPER_ADMIN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage(LAST_SUPER_ADMIN);

        assertThat(target.isActive()).isTrue();
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Aktif SUPER_ADMIN sayısı 2 iken askıya alma → izin var")
    void oneOfTwoSuperAdminsCanBeSuspended() {
        User target = superAdminTarget(2);

        service.changeStatus(9L, false, SUPER_ADMIN);

        assertThat(target.isActive()).isFalse();
        verify(auditLogRepository).save(any());
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Aktif SUPER_ADMIN sayısı 1 iken rol düşürme → BusinessRuleException (422)")
    void lastSuperAdminCannotBeDemoted() {
        User target = superAdminTarget(1);

        assertThatThrownBy(() -> service.changeRole(9L, Role.ADMIN, SUPER_ADMIN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage(LAST_SUPER_ADMIN);

        assertThat(target.getRole()).isEqualTo(Role.SUPER_ADMIN);
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Aktif SUPER_ADMIN sayısı 2 iken rol düşürme → izin var")
    void oneOfTwoSuperAdminsCanBeDemoted() {
        User target = superAdminTarget(2);

        service.changeRole(9L, Role.ADMIN, SUPER_ADMIN);

        assertThat(target.getRole()).isEqualTo(Role.ADMIN);
        verify(auditLogRepository).save(any());
    }

    /**
     * Hedef (id 9) askıdaki bir SUPER_ADMIN'dir; sistemdeki tek aktif SUPER_ADMIN işlemi yapandır.
     * Sorgu lenient: doğru kodda hiç çağrılmaz, kontrol yanlışlıkla yapılırsa gerçekteki gibi 1 kişi döner.
     */
    private User suspendedSuperAdminTarget() {
        User target = user("900002", Role.SUPER_ADMIN);
        target.setActive(false);
        User actor = user(SUPER_ADMIN, Role.SUPER_ADMIN);
        when(userRepository.findById(9L)).thenReturn(Optional.of(target));
        when(userRepository.findByServiceNumber(SUPER_ADMIN)).thenReturn(Optional.of(actor));
        lenient().when(userRepository.findByRoleAndActiveTrueOrderById(Role.SUPER_ADMIN)).thenReturn(List.of(actor));
        return target;
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Tek aktif SUPER_ADMIN varken askıdaki SUPER_ADMIN etkinleştirilebilir")
    void suspendedSuperAdminCanBeActivated() {
        User target = suspendedSuperAdminTarget();

        service.changeStatus(9L, true, SUPER_ADMIN);

        // REQ-USER-05: "Sistemde her zaman en az bir aktif SUPER_ADMIN bulunur."
        // Aktif sayısı 1 → 1 + 1 = 2 olur; kural ihlal edilmez, işleme izin verilir.
        assertThat(target.isActive()).isTrue();
        verify(auditLogRepository).save(any());
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Tek aktif SUPER_ADMIN varken askıdaki SUPER_ADMIN'in rolü düşürülebilir")
    void suspendedSuperAdminCanBeDemoted() {
        User target = suspendedSuperAdminTarget();

        service.changeRole(9L, Role.ADMIN, SUPER_ADMIN);

        // REQ-USER-05: "Son aktif SUPER_ADMIN ... rolü düşürülemez."
        // Hedef aktif değil, yani son aktif SUPER_ADMIN o değil; aktif sayısı 1 → 1 kalır, işleme izin verilir.
        assertThat(target.getRole()).isEqualTo(Role.ADMIN);
        assertThat(target.isActive()).isFalse();
        verify(auditLogRepository).save(any());
    }
}
