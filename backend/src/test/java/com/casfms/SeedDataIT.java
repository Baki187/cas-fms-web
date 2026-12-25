package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AircraftType;
import com.casfms.domain.Hardpoint;
import com.casfms.domain.Munition;
import com.casfms.domain.Role;
import com.casfms.domain.SystemSetting;
import com.casfms.domain.User;
import com.casfms.repository.AirBaseRepository;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MunitionRepository;
import com.casfms.repository.SquadronRepository;
import com.casfms.repository.SystemSettingRepository;
import com.casfms.repository.ThreatTypeRepository;
import com.casfms.repository.UserRepository;

/**
 * Integration test (Failsafe, gerçek PostgreSQL): Flyway başlangıç verisinin (V3, V7) doğruluğu.
 * Beklenen değerler docs/seed-data.md tablolarından alınmıştır.
 * Her test @Transactional: sonunda geri alınır, veritabanı kirlenmez.
 */
@SpringBootTest
@Transactional
class SeedDataIT extends IntegrationTestBase {

    @Autowired private AirBaseRepository airBaseRepository;
    @Autowired private SquadronRepository squadronRepository;
    @Autowired private AircraftTypeRepository aircraftTypeRepository;
    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private HardpointRepository hardpointRepository;
    @Autowired private MunitionRepository munitionRepository;
    @Autowired private HardpointCompatibilityRepository compatibilityRepository;
    @Autowired private ThreatTypeRepository threatTypeRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private SystemSettingRepository systemSettingRepository;

    @Test
    @DisplayName("Başlangıç verisi: her tablodaki kayıt sayısı beklendiği gibi")
    void recordCountsMatchSeedData() {
        assertThat(airBaseRepository.count()).isEqualTo(2);
        assertThat(squadronRepository.count()).isEqualTo(3);
        assertThat(aircraftTypeRepository.count()).isEqualTo(3);
        assertThat(aircraftRepository.count()).isEqualTo(6);
        // İstasyonlar: F-16C 9 + F-16D 9 + F-4E 5 = 23
        assertThat(hardpointRepository.count()).isEqualTo(23);
        assertThat(munitionRepository.count()).isEqualTo(8);
        assertThat(threatTypeRepository.count()).isEqualTo(4);
        assertThat(userRepository.count()).isEqualTo(7);
        assertThat(systemSettingRepository.count()).isEqualTo(3);

        // Uyumluluk sayısı:
        //   F-16 düzeni (istasyon: mühimmat sayısı)
        //     1:1 (AIM-9) + 9:1 (AIM-9)
        //     2:2 + 8:2 (AIM-9, Karşı Tedbir)
        //     3:4 + 7:4 (Mk-82, Mk-84, GBU-12, GBU-31)
        //     4:3 + 6:3 (Mk-82, GBU-12, EW Podu)
        //     5:2 (ASELPOD, EW Podu)
        //     = 1+1+2+2+4+4+3+3+2 = 22  → F-16C 22 + F-16D 22 = 44
        //   F-4E 2020
        //     1, 2, 4, 5: her biri 4 (Mk-82, Mk-84, GBU-12, GBU-31) = 16
        //     3: 3 (ASELPOD, EW Podu, Karşı Tedbir) = 3
        //     = 19
        //   Toplam = 44 + 19 = 63
        assertThat(compatibilityRepository.count()).isEqualTo(63);
    }

    @Test
    @DisplayName("Başlangıç verisi: her istasyonun 3D konumu tanımlı (0,0,0 değil)")
    void everyHardpointHasModelPosition() {
        assertThat(hardpointRepository.findAll())
            .isNotEmpty()
            .allSatisfy(h -> assertThat(h.getPosX() == 0 && h.getPosY() == 0 && h.getPosZ() == 0)
                .as("istasyon %d (id %d)", h.getStationNo(), h.getId())
                .isFalse());
    }

    @Test
    @Tag("REQ-INV-02")
    @DisplayName("REQ-INV-02: F-16C istasyon 3 Mk-84 ile uyumlu, istasyon 1 uyumsuz")
    void f16cStationCompatibilityWithMk84() {
        AircraftType f16c = aircraftTypeRepository.findAll().stream()
            .filter(t -> t.getName().equals("F-16C Blok 50")).findFirst().orElseThrow();
        Munition mk84 = munitionRepository.findAll().stream()
            .filter(m -> m.getName().equals("Mk-84")).findFirst().orElseThrow();
        var stations = hardpointRepository.findByAircraftTypeIdOrderByStationNo(f16c.getId());

        Hardpoint station1 = stations.stream().filter(h -> h.getStationNo() == 1).findFirst().orElseThrow();
        Hardpoint station3 = stations.stream().filter(h -> h.getStationNo() == 3).findFirst().orElseThrow();

        assertThat(compatibilityRepository.existsByHardpointIdAndMunitionId(station3.getId(), mk84.getId())).isTrue();
        assertThat(compatibilityRepository.existsByHardpointIdAndMunitionId(station1.getId(), mk84.getId())).isFalse();
    }

    @Test
    @Tag("REQ-USER-01")
    @DisplayName("REQ-USER-01: Aynı sicil no ile ikinci kullanıcı kaydı benzersizlik hatası verir")
    void duplicateServiceNumberIsRejected() {
        User duplicate = new User();
        duplicate.setServiceNumber("100001"); // başlangıç verisindeki ADMIN ile aynı
        duplicate.setPasswordHash("$2a$10$abcdefghijklmnopqrstuuabcdefghijklmnopqrstuvwxyz01234");
        duplicate.setFullName("Kopya Kullanıcı");
        duplicate.setRank("Ütğm.");
        duplicate.setRole(Role.PILOT);

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(duplicate));
    }

    @Test
    @Tag("REQ-SYS-01")
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-01, REQ-SYS-02: Sistem ayarları kapalı ve boş başlar")
    void systemSettingsStartInactive() {
        assertThat(systemSettingRepository.findAllByOrderByKey())
            .extracting(SystemSetting::getKey, SystemSetting::getValue)
            .containsExactly(
                tuple("announcement_active", "false"),
                tuple("announcement_text", ""),
                tuple("maintenance_mode", "false"));
    }

    @Test
    @Tag("REQ-AUTH-02")
    @DisplayName("REQ-AUTH-02: 300003 kullanıcısı askıda (active = false)")
    void suspendedPilotIsInactive() {
        User user = userRepository.findByServiceNumber("300003").orElseThrow();

        assertThat(user.isActive()).isFalse();
        assertThat(user.getRole()).isEqualTo(Role.PILOT);
    }

    @Test
    @Tag("REQ-AUTH-04")
    @DisplayName("REQ-AUTH-04: Demo kullanıcıların parolası BCrypt hash'i olarak saklanır ve Test1234! ile eşleşir")
    void seedPasswordsAreBcryptHashes() {
        var encoder = new BCryptPasswordEncoder();

        assertThat(userRepository.findAll()).allSatisfy(user -> {
            assertThat(user.getPasswordHash()).startsWith("$2a$10$").isNotEqualTo("Test1234!");
            assertThat(encoder.matches("Test1234!", user.getPasswordHash())).isTrue();
        });
    }
}
