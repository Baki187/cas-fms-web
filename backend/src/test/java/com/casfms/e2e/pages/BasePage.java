package com.casfms.e2e.pages;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Tüm sayfa sınıflarının ortak yardımcıları. Öğeler yalnızca data-testid ile bulunur, bekleme yalnızca
 * WebDriverWait iledir. React listeyi yeniden çizerken eskiyen öğe hata sayılmaz, beklemede yeniden aranır.
 */
public abstract class BasePage {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, TIMEOUT);
        // ElementNotInteractableException, "tıklama başka öğeye denk geldi" (intercepted) durumunu da kapsar
        wait.ignoreAll(List.of(StaleElementReferenceException.class, ElementNotInteractableException.class));
    }

    /** byTestId("login-submit") → [data-testid='login-submit'] */
    protected static By byTestId(String testId) {
        return By.cssSelector("[data-testid='" + testId + "']");
    }

    /** Kimliği önceden bilinmeyen öğeler: byTestIdPrefix("munition-row-") → tüm satırlar. */
    protected static By byTestIdPrefix(String prefix) {
        return By.cssSelector("[data-testid^='" + prefix + "']");
    }

    protected WebElement visible(String testId) {
        return wait.withMessage(testId + " görünmedi").until(d -> {
            WebElement element = d.findElement(byTestId(testId));
            return element.isDisplayed() ? element : null;
        });
    }

    /** Öğe sayfa altındaki sabit eylem çubuğunun arkasındaysa, kullanıcı gibi önce sayfayı kaydırır. */
    protected void click(String testId) {
        wait.withMessage(testId + " tıklanamadı").until(d -> {
            WebElement element = d.findElement(byTestId(testId));
            if (!element.isDisplayed() || !element.isEnabled()) {
                return false;
            }
            try {
                element.click();
                return true;
            } catch (ElementClickInterceptedException e) {
                ((JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({ block: 'center' })", element);
                return false; // yeniden denenir
            }
        });
    }

    /** Alandaki metni silip yenisini yazar. */
    protected void type(String testId, String value) {
        WebElement input = visible(testId);
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        input.sendKeys(value);
    }

    /** Açılır listeden görünen metne göre seçer. */
    protected void select(String testId, String label) {
        new Select(visible(testId)).selectByVisibleText(label);
    }

    protected List<String> optionsOf(String testId) {
        return new Select(visible(testId)).getOptions().stream().map(WebElement::getText).toList();
    }

    /** Öğe görünür ve metni dolu olana kadar bekler, metni döndürür. */
    protected String text(String testId) {
        return wait.withMessage(testId + " metni gelmedi").until(d -> {
            WebElement element = d.findElement(byTestId(testId));
            String text = element.isDisplayed() ? element.getText() : "";
            return text.isEmpty() ? null : text;
        });
    }

    protected void waitForText(String testId, String expected) {
        wait.withMessage(testId + " metni \"" + expected + "\" olmadı")
            .until(d -> d.findElement(byTestId(testId)).getText().equals(expected));
    }

    protected void waitForAttribute(String testId, String attribute, String expected) {
        wait.withMessage(testId + " " + attribute + "=" + expected + " olmadı")
            .until(d -> expected.equals(d.findElement(byTestId(testId)).getDomAttribute(attribute)));
    }

    protected void waitUntilGone(String testId) {
        wait.withMessage(testId + " kaybolmadı").until(d -> d.findElements(byTestId(testId)).isEmpty());
    }

    /** Öğe görünene kadar bekler; pasif (disabled) buton veya alan için false döner. */
    protected boolean isEnabled(String testId) {
        return visible(testId).isEnabled();
    }

    /** Şu an sayfada var mı? Beklemez; yalnızca sayfanın yerleştiği bilinen anlarda kullanılır. */
    protected boolean isPresent(String testId) {
        return !driver.findElements(byTestId(testId)).isEmpty();
    }

    protected void waitForPath(String path) {
        wait.withMessage("Adres " + path + " olmadı")
            .until(d -> URI.create(d.getCurrentUrl()).getPath().equals(path));
    }

    /** Kimlik içeren adresler, ör. /planner/missions/12. */
    protected void waitForPath(Pattern path) {
        wait.withMessage("Adres " + path + " biçiminde olmadı")
            .until(d -> path.matcher(URI.create(d.getCurrentUrl()).getPath()).matches());
    }
}
