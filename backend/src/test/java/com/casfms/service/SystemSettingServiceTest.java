package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.AuditLog;
import com.casfms.domain.Role;
import com.casfms.domain.SystemSetting;
import com.casfms.domain.User;
import com.casfms.exception.InvalidFieldException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AuditLogRepository;
import com.casfms.repository.SystemSettingRepository;
import com.casfms.repository.UserRepository;

/** Unit + Mockito: ayar doğrulama ve denetim kaydı (REQ-SYS-01..03). */
@ExtendWith(MockitoExtension.class)
class SystemSettingServiceTest {

    private static final String SUPER_ADMIN = "900001";
    private static final String TOO_LONG = "Duyuru metni en fazla 200 karakter olabilir";
    private static final String NOT_BOOLEAN = "Değer yalnızca \"true\" veya \"false\" olabilir";

    @Mock private SystemSettingRepository settingRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private UserRepository userRepository;
    @Mock private SystemSettingCache cache;
    @Mock private SessionService sessionService;
    @InjectMocks private SystemSettingService service;

    private SystemSetting existing(String key, String value) {
        SystemSetting setting = new SystemSetting();
        setting.setKey(key);
        setting.setValue(value);
        when(settingRepository.findByKey(key)).thenReturn(Optional.of(setting));
        return setting;
    }

    private User actor() {
        User actor = new User();
        actor.setServiceNumber(SUPER_ADMIN);
        actor.setFullName("Süper Yönetici");
        actor.setRole(Role.SUPER_ADMIN);
        when(userRepository.findByServiceNumber(SUPER_ADMIN)).thenReturn(Optional.of(actor));
        return actor;
    }

    /** ayar, eski değer (yeni değerden farklı), yeni değer */
    static Stream<Arguments> validValues() {
        return Stream.of(
            arguments("announcement_text", "eski", ""),
            arguments("announcement_text", "eski", "a".repeat(200)), // üst sınır
            arguments("announcement_active", "false", "true"),
            arguments("maintenance_mode", "false", "true"),
            arguments("maintenance_mode", "true", "false"));
    }

    @ParameterizedTest
    @MethodSource("validValues")
    @Tag("REQ-SYS-01")
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-01, REQ-SYS-02: Geçerli ayar değerleri kaydedilir (duyuru üst sınırı 200 karakter)")
    void validValueIsSaved(String key, String oldValue, String newValue) {
        SystemSetting setting = existing(key, oldValue);
        User actor = actor();

        service.update(key, newValue, SUPER_ADMIN);

        assertThat(setting.getValue()).isEqualTo(newValue);
        assertThat(setting.getUpdatedBy()).isSameAs(actor);
        assertThat(setting.getUpdatedAt()).isNotNull();
        verify(cache).invalidate();
    }

    /** ayar, geçersiz değer, beklenen mesaj */
    static Stream<Arguments> invalidValues() {
        return Stream.of(
            arguments("announcement_text", "a".repeat(201), TOO_LONG), // üst sınırın bir üstü
            arguments("announcement_active", "evet", NOT_BOOLEAN),
            arguments("maintenance_mode", "evet", NOT_BOOLEAN),
            arguments("maintenance_mode", "TRUE", NOT_BOOLEAN),
            arguments("maintenance_mode", "", NOT_BOOLEAN));
    }

    @ParameterizedTest
    @MethodSource("invalidValues")
    @Tag("REQ-SYS-01")
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-01, REQ-SYS-02: Geçersiz ayar değeri reddedilir, hiçbir şey değişmez")
    void invalidValueIsRejected(String key, String newValue, String expectedMessage) {
        SystemSetting setting = existing(key, "false");

        assertThatThrownBy(() -> service.update(key, newValue, SUPER_ADMIN))
            .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.getField()).isEqualTo("value"))
            .hasMessage(expectedMessage);

        assertThat(setting.getValue()).isEqualTo("false");
        verify(auditLogRepository, never()).save(any());
        verify(cache, never()).invalidate();
    }

    @Test
    @Tag("REQ-SYS-03")
    @DisplayName("REQ-SYS-03: Ayar değişince eski ve yeni değer AuditLog'a kaydedilir")
    void changeIsAudited() {
        existing("maintenance_mode", "false");
        User actor = actor();

        service.update("maintenance_mode", "true", SUPER_ADMIN);

        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(saved.capture());
        assertThat(saved.getValue().getAction()).isEqualTo("SETTING_CHANGED");
        assertThat(saved.getValue().getSettingKey()).isEqualTo("maintenance_mode");
        assertThat(saved.getValue().getOldValue()).isEqualTo("false");
        assertThat(saved.getValue().getNewValue()).isEqualTo("true");
        assertThat(saved.getValue().getActor()).isSameAs(actor);
        assertThat(saved.getValue().getTargetUser()).isNull();
    }

    @Test
    @Tag("REQ-SYS-03")
    @DisplayName("REQ-SYS-03: Değer aynıysa denetim kaydı oluşmaz")
    void unchangedValueIsNotAudited() {
        existing("maintenance_mode", "false");

        service.update("maintenance_mode", "false", SUPER_ADMIN);

        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("Bilinmeyen ayar anahtarı → NotFoundException")
    void unknownKeyIsRejected() {
        when(settingRepository.findByKey("yok")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("yok", "true", SUPER_ADMIN)).isInstanceOf(NotFoundException.class);
    }
}
