package com.casfms.e2e.pages;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Ekran 15 — Görev Çalışma Alanı (/planner/missions/{id}); beş sekme. Sekmeye ait metotlar, sekmesi açıkken
 * çağrılır (openGeneral, openLoadout, openRoute, openCalc, openSubmit).
 */
public class MissionWorkspacePage extends AppPage {

    private static final Pattern PATH = Pattern.compile("/planner/missions/\\d+");
    /** Ekran kartı olmadan (SwiftShader) sahnenin ilk açılışı uzun sürer. */
    private static final Duration HANGAR_TIMEOUT = Duration.ofSeconds(90);

    public MissionWorkspacePage(WebDriver driver, String missionName) {
        super(driver, PATH, missionName);
    }

    /** Görevin kimliği (adresin sonundaki sayı). */
    public long id() {
        String path = URI.create(driver.getCurrentUrl()).getPath();
        return Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
    }

    // --- Üst kısım ---

    public String status() {
        return text("mission-status");
    }

    /** Durum rozetinin tonu: ok / warn / danger / muted (warn = amber). */
    public String statusTone() {
        return visible("mission-status").getDomAttribute("data-tone");
    }

    public String readOnlyBanner() {
        return text("mission-readonly-banner");
    }

    /** Revizyon istendiyse pilotun notu (sarı bant). */
    public String revisionNote() {
        return text("mission-revision-note");
    }

    public boolean isTabSelected(String tab) {
        return "true".equals(visible("mission-tab-" + tab).getDomAttribute("aria-selected"));
    }

    private void openTab(String tab) {
        click("mission-tab-" + tab);
        waitForAttribute("mission-tab-" + tab, "aria-selected", "true");
    }

    /** Kaydeder; bildirimi ve sekmedeki "kaydedilmemiş değişiklik" noktasının kaybolmasını bekler. */
    private void save(String button, String tab, String toast) {
        click(button);
        waitForToast(toast);
        waitUntilGone("mission-tab-" + tab + "-dirty");
    }

    // --- Kaydedilmemiş değişiklik ---

    /** Menüden Bildirimler'e tıklar; sayfa değişmez, onay penceresi beklenir. Penceredeki metni döndürür. */
    public String tryToLeave() {
        click("nav-notifications");
        return text("confirm-message");
    }

    /** Onay penceresinde "Hayır" (arayüzde "Vazgeç"). */
    public void cancelLeaving() {
        click("confirm-no");
        waitUntilGone("confirm-dialog");
    }

    // --- Genel sekmesi ---

    public void openGeneral() {
        openTab("general");
        visible("mission-form-name");
    }

    public void typeName(String name) {
        type("mission-form-name", name);
    }

    public String nameField() {
        return visible("mission-form-name").getDomProperty("value");
    }

    public boolean nameFieldEnabled() {
        return isEnabled("mission-form-name");
    }

    /** Listelerdeki tam metinle seçer, ör. "91-0011, F-16C Blok 50, 101. Filo" ve "Ütğm. Pilot Bir". */
    public void assign(String aircraftLabel, String pilotLabel, String loiterMinutes) {
        select("mission-form-aircraft-id", aircraftLabel);
        select("mission-form-pilot-id", pilotLabel);
        type("mission-form-loiter-minutes", loiterMinutes);
        save("mission-general-save-button", "general", "Genel bilgiler kaydedildi");
    }

    public boolean generalSaveEnabled() {
        return isEnabled("mission-general-save-button");
    }

    // --- Yükleme sekmesi ---

    public void openLoadout() {
        openTab("loadout");
        visible("loadout-table");
    }

    public void selectLoad(int station, String loadName) {
        select("loadout-select-" + station, loadName);
    }

    /** İstasyonda seçili yükün adı ("Boş" olabilir). */
    public String loadAt(int station) {
        return new Select(visible("loadout-select-" + station)).getFirstSelectedOption().getText();
    }

    public String loadWeightAt(int station) {
        return text("loadout-weight-" + station);
    }

    public String loadDragAt(int station) {
        return text("loadout-drag-" + station);
    }

    /** Göstergeler seçimden 300 ms sonra, tek yanıtla birlikte güncellenir; bu yüzden drag index beklenir. */
    public void waitForDragIndex(String expected) {
        waitForText("gauge-drag-index", expected);
    }

    public String grossWeightGauge() {
        return text("gauge-gross-weight");
    }

    public String fuelFlowGauge() {
        return text("gauge-fuel-flow");
    }

    public void saveLoadout() {
        save("loadout-save-button", "loadout", "Yükleme kaydedildi");
    }

    public boolean loadoutSaveEnabled() {
        return isEnabled("loadout-save-button");
    }

    /** 3D sahnenin çizilmesini bekler. Açılamazsa veya süre dolarsa açık bir mesajla başarısız olur. */
    public void waitUntilHangarReady() {
        new WebDriverWait(driver, HANGAR_TIMEOUT)
            .withMessage("3D hangar " + HANGAR_TIMEOUT.toSeconds() + " sn içinde hazır olmadı (hangar-canvas data-ready=true değil)")
            .until(d -> {
                if (isPresent("hangar-error") || isPresent("hangar-no-model")) {
                    throw new AssertionError("3D hangar açılamadı: WebGL yok, model dosyası indirilemedi veya tanımlı değil");
                }
                return !d.findElements(byTestId("hangar-canvas")).isEmpty() && hangarReady();
            });
    }

    public boolean hangarReady() {
        return "true".equals(driver.findElement(byTestId("hangar-canvas")).getDomAttribute("data-ready"));
    }

    // --- Rota ve kısıtlı bölgeler sekmesi (tablo üzerinden) ---

    public void openRoute() {
        openTab("route");
        visible("waypoint-table");
    }

    /** "Üs ekle" listesinden, ör. "Malatya Erhaç (LTAT)". */
    public void addBase(String label) {
        int next = waypointCount() + 1;
        select("waypoint-add-base", label);
        visible("waypoint-row-" + next);
    }

    /** Tip: "Üs", "Giriş Noktası" veya "Görev Noktası". */
    public void addWaypoint(String typeLabel, String latitude, String longitude) {
        int next = waypointCount() + 1;
        click("waypoint-add-button");
        select("waypoint-type-" + next, typeLabel);
        type("waypoint-lat-" + next, latitude);
        type("waypoint-lon-" + next, longitude);
    }

    /** Ör. "SA-8 (6 NM)". */
    public void addZone(String typeLabel, String latitude, String longitude) {
        int next = rowTexts("zone").size() + 1;
        click("zone-add-button");
        select("zone-type-" + next, typeLabel);
        type("zone-lat-" + next, latitude);
        type("zone-lon-" + next, longitude);
    }

    public int waypointCount() {
        return rowTexts("waypoint").size();
    }

    public void undo() {
        click("waypoint-undo");
    }

    /** Temizle; onay penceresini onaylar. */
    public void clearWaypoints() {
        click("waypoint-clear");
        confirm();
    }

    public void saveRoute() {
        save("route-save-button", "route", "Rota ve kısıtlı bölgeler kaydedildi");
    }

    public boolean routeSaveEnabled() {
        return isEnabled("route-save-button");
    }

    public void waitUntilMapReady() {
        waitForAttribute("mission-map", "data-ready", "true");
    }

    /** "Rota değişti, yeniden hesaplayın" uyarısı. */
    public boolean routeStaleWarningVisible() {
        return isPresent("map-route-stale");
    }

    public void waitForRouteStaleWarning() {
        visible("map-route-stale");
    }

    /**
     * Haritada hesaplanmış rota çizili mi? Çizginin testid'i yoktur; haritanın görüntüsünde macenta (#ff5cf4) aranır.
     * Bu renk arayüzde yalnızca güncel rota için kullanılır (CLAUDE.md, Tema).
     */
    public void waitUntilRouteDrawn() {
        wait.withMessage("Haritada macenta rota çizgisi yok").until(d -> magentaPixels() > 50);
    }

    public void waitUntilRouteNotDrawn() {
        wait.withMessage("Haritada hâlâ macenta rota çizgisi var").until(d -> magentaPixels() == 0);
    }

    private long magentaPixels() {
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(visible("mission-map").getScreenshotAs(OutputType.BYTES)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        long count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int red = rgb >> 16 & 0xff;
                int green = rgb >> 8 & 0xff;
                int blue = rgb & 0xff;
                // Çizgi %95 opak: zeminle karışınca renk biraz kayar
                if (red > 225 && green > 70 && green < 120 && blue > 215) {
                    count++;
                }
            }
        }
        return count;
    }

    // --- Hesap sekmesi ---

    public void openCalc() {
        openTab("calc");
    }

    /** Hesaplar; yeni hesabın geçmiş tablosuna eklenmesini bekler. */
    public void calculate() {
        int expected = calculationCount() + 1;
        click("calc-run-button");
        wait.withMessage("Yeni hesap geçmişe eklenmedi")
            .until(d -> d.findElements(byTestIdPrefix("calc-history-row-")).size() == expected);
    }

    /** Karar rozeti: UYGUN / UYGUN DEĞİL. */
    public String verdict() {
        return text("calc-result");
    }

    /** Kararın yazı rengi, ör. "rgba(255, 107, 97, 1)". Rozetin tonu üst öğenin sınıfındadır, yazı onu devralır. */
    public String verdictColor() {
        return visible("calc-result").getCssValue("color");
    }

    /** Sonuç eski olarak işaretli mi (data-stale)? */
    public boolean verdictStale() {
        return "true".equals(visible("calc-result").getDomAttribute("data-stale"));
    }

    public List<String> reasons() {
        return text("calc-reasons").lines().toList();
    }

    public String staleWarning() {
        return text("calc-stale-warning");
    }

    /** Uyarı bandının yazı rengi. */
    public String staleWarningColor() {
        return visible("calc-stale-warning").getCssValue("color");
    }

    public boolean staleWarningVisible() {
        return isPresent("calc-stale-warning");
    }

    public int calculationCount() {
        return rowTexts("calc-history").size();
    }

    public boolean calculateEnabled() {
        return isEnabled("calc-run-button");
    }

    // --- Gönder sekmesi ---

    public void openSubmit() {
        openTab("submit");
        visible("submit-check-1");
    }

    /** Beş koşulun sonucu, ekrandaki sırayla (true = ✓). */
    public List<Boolean> submitChecks() {
        return driver.findElements(byTestIdPrefix("submit-check-")).stream()
            .map(MissionWorkspacePage::isOk)
            .toList();
    }

    private static boolean isOk(WebElement check) {
        return "true".equals(check.getDomAttribute("data-ok"));
    }

    /** Sağlanmayan koşula tıklar; ilgili sekme açılır. */
    public void goToFixOfCheck(int no) {
        click("submit-goto-" + no);
    }

    public boolean submitEnabled() {
        return isEnabled("submit-button");
    }

    /** Pilota gönderir, durumun "İncelemede" olmasını bekler. */
    public void submitToPilot() {
        click("submit-button");
        waitForText("mission-status", "İncelemede");
    }
}
