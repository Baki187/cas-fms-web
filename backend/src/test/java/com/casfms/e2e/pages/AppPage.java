package com.casfms.e2e.pages;

import java.util.List;
import java.util.regex.Pattern;

import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Giriş yapılmış tüm ekranların ortak yerleşimi: üst çubuk, sol menü, duyuru bandı, bildirim (toast), onay
 * penceresi ve tablolar. Nesne oluşturulunca ekranın adresi ve başlığı beklenir.
 */
public abstract class AppPage extends BasePage {

    protected AppPage(WebDriver driver, String path, String title) {
        super(driver);
        waitForPath(path);
        waitForText("page-title", title);
    }

    /** Adresi kimlik içeren ekranlar (ör. /planner/missions/12); başlık kaydın adıdır. */
    protected AppPage(WebDriver driver, Pattern path, String title) {
        super(driver);
        waitForPath(path);
        waitForText("page-title", title);
    }

    public String title() {
        return text("page-title");
    }

    // --- Üst çubuk ---

    /** Rütbe + ad soyad. */
    public String currentUser() {
        return text("current-user");
    }

    public String currentRole() {
        return text("current-role");
    }

    public LoginPage logout() {
        click("logout-button");
        return new LoginPage(driver);
    }

    /** Zildeki okunmamış bildirim sayısı beklenen değere gelene kadar bekler (sayı sayfa açıldıktan sonra yüklenir). */
    public void waitForUnreadNotifications(int expected) {
        waitForText("notification-count", String.valueOf(expected));
    }

    // --- Duyuru bandı ---

    public String announcement() {
        return text("system-announcement");
    }

    public void waitUntilAnnouncementGone() {
        waitUntilGone("system-announcement");
    }

    // --- Sol menü ---

    /** Bölüm başlıkları ve öğeler, ekrandaki sırayla. */
    public List<String> menu() {
        return text("side-nav").lines().toList();
    }

    public UsersPage openUsers() {
        click("nav-users");
        return new UsersPage(driver);
    }

    public AuditLogsPage openAuditLogs() {
        click("nav-audit-logs");
        return new AuditLogsPage(driver);
    }

    public MunitionsPage openMunitions() {
        click("nav-munitions");
        return new MunitionsPage(driver);
    }

    public AircraftTypesPage openAircraftTypes() {
        click("nav-aircraft-types");
        return new AircraftTypesPage(driver);
    }

    public FleetPage openFleet() {
        click("nav-fleet");
        return new FleetPage(driver);
    }

    public ZoneTypesPage openZoneTypes() {
        click("nav-zone-types");
        return new ZoneTypesPage(driver);
    }

    public AdminAccountsPage openAdminAccounts() {
        click("nav-super-admins");
        return new AdminAccountsPage(driver);
    }

    public SystemSettingsPage openSystemSettings() {
        click("nav-super-settings");
        return new SystemSettingsPage(driver);
    }

    public MissionListPage openMissions() {
        click("nav-missions");
        return new MissionListPage(driver);
    }

    public CalculationHistoryPage openCalculationHistory() {
        click("nav-calc-history");
        return new CalculationHistoryPage(driver);
    }

    public PilotMissionListPage openPilotMissions() {
        click("nav-pilot-missions");
        return new PilotMissionListPage(driver);
    }

    public KneeboardsPage openKneeboards() {
        click("nav-kneeboards");
        return new KneeboardsPage(driver);
    }

    public NotificationsPage openNotifications() {
        click("nav-notifications");
        return new NotificationsPage(driver);
    }

    public ProfilePage openProfile() {
        click("nav-profile");
        return new ProfilePage(driver);
    }

    // --- Ortak parçalar ---

    /**
     * Başarı bildirimini bekler. İşlem hata verdiyse (error-banner) süre dolana kadar beklemez, hata metniyle hemen
     * başarısız olur. Metni farklı bir toast hata sayılmaz: önceki işlemin bildirimi hâlâ ekranda olabilir.
     */
    protected void waitForToast(String message) {
        wait.withMessage("toast metni \"" + message + "\" olmadı").until(d -> {
            if (d.findElements(byTestId("toast")).stream().anyMatch(toast -> toast.getText().equals(message))) {
                return true;
            }
            d.findElements(byTestId("error-banner")).stream().filter(WebElement::isDisplayed).findFirst().ifPresent(error -> {
                throw new AssertionError("\"" + message + "\" beklenirken hata gösterildi: " + error.getText());
            });
            return false;
        });
    }

    protected void confirm() {
        click("confirm-yes");
        waitUntilGone("confirm-dialog");
    }

    /** Tablo yüklenene kadar bekler, satırların metnini döndürür (boş tabloda boş liste). */
    protected List<String> rowTexts(String resource) {
        return wait.withMessage(resource + " tablosu yüklenmedi").until(d -> {
            List<WebElement> rows = d.findElements(byTestIdPrefix(resource + "-row-"));
            if (rows.isEmpty() && d.findElements(byTestId(resource + "-empty")).isEmpty()) {
                return null;
            }
            return rows.stream().map(WebElement::getText).toList();
        });
    }

    /** Metni içeren ilk satırın kimliği (testid'in sonundaki sayı); satır görünene kadar bekler. */
    protected String rowId(String resource, String text) {
        return idByText(resource + "-row-", text);
    }

    /** Tablo dışındaki listeler (kart, pano satırı, bildirim) için {@link #rowId}: testid'i önekle başlayan öğeler. */
    protected String idByText(String prefix, String text) {
        return wait.withMessage(prefix + "* içinde \"" + text + "\" bulunamadı").until(d ->
            d.findElements(byTestIdPrefix(prefix)).stream()
                .filter(row -> row.getText().contains(text))
                .findFirst()
                .map(row -> row.getDomAttribute("data-testid").substring(prefix.length()))
                .orElseThrow(() -> new NoSuchElementException(text)));
    }

    protected void waitUntilRowGone(String resource, String text) {
        wait.withMessage(resource + " tablosunda \"" + text + "\" hâlâ var")
            .until(d -> d.findElements(byTestIdPrefix(resource + "-row-")).stream()
                .noneMatch(row -> row.getText().contains(text)));
    }
}
