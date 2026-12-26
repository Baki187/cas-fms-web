package com.casfms.e2e;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler;

/**
 * Başarısız testin ekran görüntüsünü ve tarayıcı konsolunu kaydeder. TestWatcher kullanılmaz: o, @AfterEach'ten sonra, yani tarayıcı
 * kapandıktan sonra çalışır. @BeforeEach ve @AfterEach içindeki hatalar da kapsanır.
 */
class ScreenshotOnFailure implements AfterTestExecutionCallback, LifecycleMethodExecutionExceptionHandler {

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isPresent()) {
            save(context, "");
        }
    }

    @Override
    public void handleBeforeEachMethodExecutionException(ExtensionContext context, Throwable error) throws Throwable {
        save(context, "-BeforeEach");
        throw error;
    }

    @Override
    public void handleAfterEachMethodExecutionException(ExtensionContext context, Throwable error) throws Throwable {
        save(context, "-AfterEach");
        throw error;
    }

    private void save(ExtensionContext context, String suffix) {
        E2ETestBase test = (E2ETestBase) context.getRequiredTestInstance();
        String method = context.getRequiredTestMethod().getName();
        // Parametreli testte her tekrarın görüntüsü ayrı dosyaya: LoginE2ETest.method-PILOT.png
        String displayName = context.getDisplayName();
        String parameter = context.getRequiredTestMethod().getParameterCount() > 0 ? "-" + displayName : "";
        String name = context.getRequiredTestClass().getSimpleName() + "." + method + parameter + suffix;
        String fileName = name.replaceAll("[^\\p{L}\\p{N}._-]+", "_");
        test.saveScreenshot(fileName);
        test.saveBrowserLog(fileName);
    }
}
