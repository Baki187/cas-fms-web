package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** E2E: rol bazlı sol menü. Beklenen listeler menüdeki sırayla bölüm başlıkları ve öğelerdir. */
class NavigationE2ETest extends E2ETestBase {

    @Test
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-AUTH-05: Planlama subayının menüsünde yalnızca planlama bölümleri vardır")
    void plannerMenu() {
        assertThat(loginAsPlanner().menu()).containsExactly(
            "Genel", "Pano", "Görevlerim",
            "Planlama araçları", "Hesap geçmişi",
            "Hesabım", "Bildirimler", "Profilim");
    }

    @Test
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-AUTH-05: Yöneticinin menüsünde 'Yönetici hesapları' ve 'Sistem' bölümü yoktur")
    void adminMenu() {
        assertThat(loginAsAdmin().menu())
            .containsExactly(
                "Genel", "Pano",
                "Kullanıcı yönetimi", "Kullanıcılar",
                "Envanter", "Uçak tipleri", "Üs / filo / uçak", "Harici yükler", "Kısıtlı bölge tipleri",
                "Kayıtlar", "Denetim kayıtları",
                "Hesabım", "Bildirimler", "Profilim")
            .doesNotContain("Yönetici hesapları", "Sistem", "Sistem ayarları");
    }

    @Test
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-AUTH-05: Süper yöneticinin menüsünde yönetici ekranlarına ek olarak 'Yönetici hesapları' ve 'Sistem' vardır")
    void superAdminMenu() {
        assertThat(loginAsSuperAdmin().menu()).containsExactly(
            "Genel", "Pano",
            "Kullanıcı yönetimi", "Yönetici hesapları", "Kullanıcılar",
            "Envanter", "Uçak tipleri", "Üs / filo / uçak", "Harici yükler", "Kısıtlı bölge tipleri",
            "Kayıtlar", "Denetim kayıtları",
            "Sistem", "Sistem ayarları",
            "Hesabım", "Bildirimler", "Profilim");
    }
}
