package com.casfms.e2e;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.casfms.e2e.pages.AdminDashboardPage;
import com.casfms.e2e.pages.DashboardPage;
import com.casfms.e2e.pages.LoginPage;
import com.casfms.e2e.pages.PilotDashboardPage;
import com.casfms.e2e.pages.PlannerDashboardPage;
import com.casfms.e2e.pages.SuperAdminDashboardPage;

/**
 * Tüm Selenium testlerinin temeli: her test kendi tarayıcısında çalışır (çerezler de sıfırdan başlar).
 * Adres E2E_BASE_URL, görünür tarayıcı için E2E_HEADLESS=false. Testler driver'a erişmez, sayfa sınıflarını kullanır.
 */
@Tag("E2E")
@ExtendWith(ScreenshotOnFailure.class)
abstract class E2ETestBase {

    private static final String BASE_URL = env("E2E_BASE_URL", "http://localhost:8081").replaceAll("/+$", "");
    private static final boolean HEADLESS = !"false".equalsIgnoreCase(env("E2E_HEADLESS", "true"));
    private static final Path SCREENSHOT_DIR = Path.of("target", "e2e-screenshots");
    private static final Path BROWSER_LOG_DIR = Path.of("target", "e2e-browser-logs");

    /**
     * Selenium, Chrome'dan eskiyse her tarayıcı açılışında "CDP implementation" uyarısı yazar. CDP kullanılmadığı
     * için susturulur; alan olarak tutulmazsa logger çöp toplayıcıyla silinip ayarını kaybedebilir.
     */
    private static final Logger SELENIUM_LOG = Logger.getLogger("org.openqa.selenium");
    static {
        SELENIUM_LOG.setLevel(Level.SEVERE);
    }

    private WebDriver driver;

    @BeforeEach
    void openBrowser() {
        driver = new ChromeDriver(chromeOptions()); // sürücüyü Selenium Manager bulur / indirir
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    private static ChromeOptions chromeOptions() {
        ChromeOptions options = new ChromeOptions();
        if (HEADLESS) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1440,900");
        // 3D hangar: ekran kartı olmadan yazılımsal WebGL (SwiftShader)
        options.addArguments("--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist");
        // Demo parolası sızmış parola listelerinde olduğu için Chrome'un parola uyarısı sayfayı kapatmasın
        options.setExperimentalOption("prefs", Map.of(
            "credentials_enable_service", false,
            "profile.password_manager_enabled", false,
            "profile.password_manager_leak_detection", false));
        // Konsol kayıtları (JavaScript hataları, başarısız istekler) başarısız testte dosyaya yazılır
        LoggingPreferences logging = new LoggingPreferences();
        logging.enable(LogType.BROWSER, Level.ALL);
        options.setCapability(ChromeOptions.LOGGING_PREFS, logging);
        return options;
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    // --- Tarayıcı işlemleri ---

    /** Adres çubuğuna yazar gibi açar (sayfa baştan yüklenir). */
    protected void visit(String path) {
        driver.get(BASE_URL + path);
    }

    /** Tarayıcının geri tuşu. Geri gidiş gerçekleşene kadar bekler: sonraki kontrol önceki sayfaya bakmasın. */
    protected void goBack() {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("window.e2eWentBack = false;"
            + "window.addEventListener('popstate', () => { window.e2eWentBack = true }, { once: true });");
        driver.navigate().back();
        // Sayfa baştan yüklendiyse değişken yoktur (undefined): o da geri gidilmiş demektir
        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(d -> js.executeScript("return window.e2eWentBack !== false"));
    }

    /**
     * Bundan sonraki gerçek fare tıklamalarını sayar (REQ-FLOW-05). Sayaç sayfadadır: menü ve bağlantılar sayfayı
     * baştan yüklemediği için korunur; yüklenirse {@link #clickCount()} hata verir, eksik sayı döndürmez.
     */
    protected void startCountingClicks() {
        ((JavascriptExecutor) driver).executeScript("window.e2eClicks = 0;"
            + "document.addEventListener('click', e => { if (e.isTrusted) window.e2eClicks++ }, true);");
    }

    protected int clickCount() {
        Object count = ((JavascriptExecutor) driver).executeScript("return window.e2eClicks");
        if (count == null) {
            throw new IllegalStateException("Tıklama sayacı yok: sayım başlatılmadı veya sayfa baştan yüklendi");
        }
        return ((Long) count).intValue();
    }

    /** Oturumu bırakıp giriş sayfasını açar. @AfterEach temizliğinde, test nerede kalmış olursa olsun çalışır. */
    protected LoginPage startNewSession() {
        driver.manage().deleteAllCookies();
        return openLogin();
    }

    // --- Giriş ---

    protected LoginPage openLogin() {
        visit("/login");
        return new LoginPage(driver);
    }

    /** Giriş yapar, rolün kendi panosunun açılmasını bekler. */
    protected DashboardPage loginAs(TestUser user) {
        openLogin().submit(user.serviceNumber, TestUser.PASSWORD);
        return new DashboardPage(driver, user.dashboardPath);
    }

    protected SuperAdminDashboardPage loginAsSuperAdmin() {
        loginAs(TestUser.SUPER_ADMIN);
        return new SuperAdminDashboardPage(driver);
    }

    protected AdminDashboardPage loginAsAdmin() {
        loginAs(TestUser.ADMIN);
        return new AdminDashboardPage(driver);
    }

    protected PlannerDashboardPage loginAsPlanner() {
        loginAs(TestUser.PLANNER);
        return new PlannerDashboardPage(driver);
    }

    protected PilotDashboardPage loginAsPilot() {
        loginAs(TestUser.PILOT);
        return new PilotDashboardPage(driver);
    }

    /** Açılmış olması beklenen sayfa, ör. {@code expectPage(UnauthorizedPage::new)}. */
    protected <P> P expectPage(Function<WebDriver, P> page) {
        return page.apply(driver);
    }

    /** Görüntü alınamazsa testin asıl hatası gizlenmesin diye yalnızca uyarı yazılır. */
    void saveScreenshot(String name) {
        if (driver == null) {
            return;
        }
        try {
            Files.createDirectories(SCREENSHOT_DIR);
            Path file = SCREENSHOT_DIR.resolve(name + ".png");
            Files.write(file, ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
            System.out.println("Ekran görüntüsü: " + file.toAbsolutePath());
        } catch (IOException | WebDriverException e) {
            System.err.println("Ekran görüntüsü alınamadı: " + e.getMessage());
        }
    }

    /** Tarayıcı konsolunu dosyaya yazar; konsol boşsa dosya da boştur. */
    void saveBrowserLog(String name) {
        if (driver == null) {
            return;
        }
        try {
            Files.createDirectories(BROWSER_LOG_DIR);
            String log = driver.manage().logs().get(LogType.BROWSER).getAll().stream()
                .map(entry -> entry + System.lineSeparator())
                .collect(Collectors.joining());
            Files.writeString(BROWSER_LOG_DIR.resolve(name + ".log"), log);
        } catch (IOException | WebDriverException e) {
            System.err.println("Tarayıcı konsolu alınamadı: " + e.getMessage());
        }
    }
}
