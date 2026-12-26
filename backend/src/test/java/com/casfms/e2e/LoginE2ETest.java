package com.casfms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.casfms.e2e.pages.DashboardPage;
import com.casfms.e2e.pages.LoginPage;
import com.casfms.e2e.pages.PilotDashboardPage;
import com.casfms.e2e.pages.UnauthorizedPage;
import com.casfms.e2e.pages.UsersPage;

/** E2E: giriş, çıkış ve yetkisiz erişim (ekran 1 ve 2). */
class LoginE2ETest extends E2ETestBase {

    @ParameterizedTest(name = "{0}")
    @EnumSource(TestUser.class)
    @Tag("REQ-AUTH-01")
    @Tag("REQ-AUTH-05")
    @Tag("REQ-DASH-01")
    @DisplayName("REQ-AUTH-01/05, REQ-DASH-01: Her rol girişten sonra kendi panosuna düşer, üst çubukta rütbesi ve adı görünür")
    void eachRoleLandsOnItsOwnDashboard(TestUser user) {
        DashboardPage dashboard = loginAs(user); // rolün kendi pano adresini bekler

        assertThat(dashboard.title()).isEqualTo("Pano");
        assertThat(dashboard.currentUser()).isEqualTo(user.rank + " " + user.fullName);
        assertThat(dashboard.currentRole()).isEqualTo(user.roleLabel);
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Yanlış parolayla giriş reddedilir ve hata mesajı görünür")
    void wrongPasswordIsRejected() {
        LoginPage login = openLogin().submit(TestUser.PLANNER.serviceNumber, "YanlisParola1!");

        assertThat(login.error()).isEqualTo("Sicil numarası veya parola hatalı");
        // İstek sayacının çalıştığını da gösterir (bkz. shortServiceNumberIsRejectedWithoutRequest)
        assertThat(login.loginRequestCount()).isEqualTo(1);
    }

    @Test
    @Tag("REQ-AUTH-02")
    @DisplayName("REQ-AUTH-02: Askıdaki kullanıcı doğru parolayla da giriş yapamaz")
    void suspendedUserCannotLogIn() {
        // 300003: seed'de askıda olan pilot
        LoginPage login = openLogin().submit("300003", TestUser.PASSWORD);

        assertThat(login.error()).isEqualTo("Hesap askıya alınmış");
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: 5 haneli sicil no, sunucuya istek gitmeden alan hatası verir")
    void shortServiceNumberIsRejectedWithoutRequest() {
        LoginPage login = openLogin().submit("12345", TestUser.PASSWORD);

        assertThat(login.serviceNumberError()).isEqualTo("Sicil numarası 6–10 haneli rakamlardan oluşmalıdır");
        assertThat(login.loginRequestCount()).isZero();
    }

    @Test
    @Tag("REQ-AUTH-03")
    @DisplayName("REQ-AUTH-03: Pilot, yönetici ekranının adresini yazınca Yetkisiz erişim sayfasını görür")
    void pilotCannotOpenAdminScreenByAddress() {
        loginAsPilot();
        visit("/admin/users");

        UnauthorizedPage unauthorized = expectPage(UnauthorizedPage::new);
        assertThat(unauthorized.title()).isEqualTo("Yetkisiz erişim");

        unauthorized.goHome();
        expectPage(PilotDashboardPage::new);
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Çıkıştan sonra giriş sayfası açılır; geri tuşu ve adres korunan sayfayı açmaz")
    void protectedPageStaysClosedAfterLogout() {
        UsersPage users = loginAsAdmin().openUsers(); // geri tuşunun döneceği korunan sayfa: pano
        users.logout();

        goBack();
        expectPage(LoginPage::new);

        visit("/admin/users");
        expectPage(LoginPage::new);
    }
}
