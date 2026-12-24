package com.casfms.service;

import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.casfms.domain.AuditLog;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.PasswordChangeRequest;
import com.casfms.exception.InvalidFieldException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.UserRepository;

/** Parola değiştirme kuralları. Uzunluk sınırı: PasswordChangeRequestValidationTest. */
@ExtendWith(MockitoExtension.class)
@Tag("REQ-USER-06")
class ProfileServiceTest {

    private static final String PILOT = "300001";
    private static final String CURRENT = "Test1234!";
    private static final String SESSION = "bu-oturum";

    @Mock private UserRepository userRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private SessionService sessionService;
    @InjectMocks private ProfileService service;

    private User pilot;

    @BeforeEach
    void setUp() {
        pilot = user(5L, PILOT, Role.PILOT, true);
        pilot.setPasswordHash("eski-hash");
        when(userRepository.findByServiceNumber(PILOT)).thenReturn(Optional.of(pilot));
    }

    private void expectRejected(PasswordChangeRequest request, String field, String message) {
        assertThatThrownBy(() -> service.changePassword(PILOT, request, SESSION))
            .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.getField()).isEqualTo(field))
            .hasMessage(message);
        assertThat(pilot.getPasswordHash()).isEqualTo("eski-hash");
        verifyNoInteractions(auditLogRepository, sessionService);
    }

    @Test
    @DisplayName("REQ-USER-06: Mevcut parola yanlış → reddedilir, hiçbir şey değişmez")
    void wrongCurrentPassword() {
        when(passwordEncoder.matches("Yanlis123!", "eski-hash")).thenReturn(false);

        expectRejected(new PasswordChangeRequest("Yanlis123!", "YeniParola1", "YeniParola1"),
            "currentPassword", "Mevcut parola hatalı");
    }

    @ParameterizedTest(name = "yeni \"{0}\", tekrar \"{1}\" → {3}")
    @CsvSource({
        "Test1234!,   Test1234!,   newPassword,        Yeni parola mevcut paroladan farklı olmalıdır",
        "YeniParola1, YeniParola2, newPasswordConfirm, Parolalar eşleşmiyor",
        "YeniParola1, yeniparola1, newPasswordConfirm, Parolalar eşleşmiyor",
        "'        ',  '        ',  newPassword,        Parola yalnızca boşluklardan oluşamaz"
    })
    @DisplayName("REQ-USER-06: Kurala uymayan yeni parola reddedilir, hiçbir şey değişmez")
    void invalidNewPassword(String newPassword, String confirm, String field, String message) {
        when(passwordEncoder.matches(CURRENT, "eski-hash")).thenReturn(true);

        expectRejected(new PasswordChangeRequest(CURRENT, newPassword, confirm), field, message);
    }

    // BCrypt sınırı 72 bayt; "ş" UTF-8'de 2 bayt: 36 × 2 = 72 geçerli, 37 × 2 = 74 geçersiz
    @ParameterizedTest(name = "{0} adet \"ş\" → geçerli mi: {1}")
    @CsvSource({"36, true", "37, false"})
    @DisplayName("REQ-USER-06: Yeni parola 72 baytı aşamaz (sınır değerler)")
    void maxPasswordBytes(int length, boolean expectedValid) {
        when(passwordEncoder.matches(CURRENT, "eski-hash")).thenReturn(true);
        String password = "ş".repeat(length);
        var request = new PasswordChangeRequest(CURRENT, password, password);

        if (expectedValid) {
            when(passwordEncoder.encode(password)).thenReturn("yeni-hash");
            service.changePassword(PILOT, request, SESSION);
            assertThat(pilot.getPasswordHash()).isEqualTo("yeni-hash");
        } else {
            expectRejected(request, "newPassword", "Parola çok uzun");
        }
    }

    @Test
    @DisplayName("REQ-USER-06: Başarıda hash güncellenir, AuditLog yazılır, diğer oturumlar sonlandırılır")
    void successIsAuditedAndTerminatesOtherSessions() {
        when(passwordEncoder.matches(CURRENT, "eski-hash")).thenReturn(true);
        when(passwordEncoder.encode("YeniParola1")).thenReturn("yeni-hash");

        service.changePassword(PILOT, new PasswordChangeRequest(CURRENT, "YeniParola1", "YeniParola1"), SESSION);

        assertThat(pilot.getPasswordHash()).isEqualTo("yeni-hash");
        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(saved.capture());
        assertThat(saved.getValue().getAction()).isEqualTo("PASSWORD_CHANGED");
        assertThat(saved.getValue().getActor()).isSameAs(pilot);
        assertThat(saved.getValue().getTargetUser()).isSameAs(pilot);
        // Parola veya hash denetim kaydına sızmaz
        assertThat(saved.getValue().getOldValue()).isNull();
        assertThat(saved.getValue().getNewValue()).isNull();
        verify(sessionService).terminateOthers(PILOT, SESSION);
    }
}
