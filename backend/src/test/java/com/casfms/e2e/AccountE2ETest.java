package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.casfms.e2e.pages.NotificationsPage;
import com.casfms.e2e.pages.ProfilePage;

/** E2E: tüm rollerin ortak ekranları, Bildirimler ve Profilim (ekran 20 ve 19). */
class AccountE2ETest extends E2ETestBase {

    @Test
    @Tag("REQ-NOTIF-02")
    @DisplayName("REQ-NOTIF-02: Bildirimler sayfası açılır, okunma durumu filtresi değiştirilebilir")
    void notificationFilterCanBeChanged() {
        NotificationsPage notifications = loginAsPlanner().openNotifications();
        assertThat(notifications.selectedFilter()).isEqualTo("Tümü");
        assertThat(notifications.filterOptions()).containsExactly("Tümü", "Okunmamış", "Okunmuş");

        // Seed'de bildirim yoktur: liste boş olabilir, varsa hepsi filtreye uymalıdır
        notifications.filterBy("Okunmamış");
        notifications.waitUntilAllItemsAre(false);
        assertThat(notifications.selectedFilter()).isEqualTo("Okunmamış");

        notifications.filterBy("Okunmuş");
        notifications.waitUntilAllItemsAre(true);
        assertThat(notifications.selectedFilter()).isEqualTo("Okunmuş");
        assertThat(notifications.total()).matches("Toplam \\d+");
    }

    @Test
    @Tag("REQ-USER-06")
    @DisplayName("REQ-USER-06: Profilim kullanıcının bilgilerini gösterir, Arayüz ayarları sekmesi açılır")
    void profileShowsAccountInfoAndUiSettings() {
        ProfilePage profile = loginAsPlanner().openProfile();

        assertThat(profile.serviceNumber()).isEqualTo(TestUser.PLANNER.serviceNumber);
        assertThat(profile.rank()).isEqualTo(TestUser.PLANNER.rank);
        assertThat(profile.fullName()).isEqualTo(TestUser.PLANNER.fullName);
        assertThat(profile.role()).isEqualTo(TestUser.PLANNER.roleLabel);

        profile.openUiSettings();
        assertThat(profile.accountInfoVisible()).isFalse();
    }
}
