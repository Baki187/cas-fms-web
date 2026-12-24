package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.SystemSetting;
import com.casfms.repository.SystemSettingRepository;

/** Unit + Mockito: ayar önbelleği (REQ-SYS-02). */
@Tag("REQ-SYS-02")
@ExtendWith(MockitoExtension.class)
class SystemSettingCacheTest {

    @Mock private SystemSettingRepository repository;
    @InjectMocks private SystemSettingCache cache;

    private static List<SystemSetting> maintenance(String value) {
        SystemSetting setting = new SystemSetting();
        setting.setKey("maintenance_mode");
        setting.setValue(value);
        return List.of(setting);
    }

    @Test
    @DisplayName("REQ-SYS-02: Art arda sorgular veritabanını bir kez okur")
    void repeatedReadsHitDatabaseOnce() {
        when(repository.findAll()).thenReturn(maintenance("true"));

        assertThat(cache.isMaintenanceMode()).isTrue();
        assertThat(cache.isMaintenanceMode()).isTrue();

        verify(repository, times(1)).findAll();
    }

    @Test
    @DisplayName("REQ-SYS-02: Geçersiz kılınınca yeni değer hemen görünür")
    void invalidateReloads() {
        when(repository.findAll()).thenReturn(maintenance("false"), maintenance("true"));
        assertThat(cache.isMaintenanceMode()).isFalse();

        cache.invalidate();

        assertThat(cache.isMaintenanceMode()).isTrue();
    }

    @Test
    @DisplayName("REQ-SYS-02: Okuma sürerken yapılan değişiklik eski değerin önbellekte kalmasına yol açmaz")
    void changeDuringReadIsNotLost() {
        when(repository.findAll())
            .thenAnswer(call -> {
                cache.invalidate(); // başka bir istek tam bu sırada ayarı değiştirdi
                return maintenance("false");
            })
            .thenReturn(maintenance("true"));

        cache.isMaintenanceMode();

        assertThat(cache.isMaintenanceMode()).isTrue();
    }
}
