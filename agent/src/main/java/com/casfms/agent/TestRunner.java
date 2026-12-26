package com.casfms.agent;

import java.io.IOException;
import java.util.List;

import com.casfms.agent.ProjectFiles.Target;

/** Backend testlerini çalıştırır. Gerçeği {@link MavenRunner}; testlerde taklit edilir. */
public interface TestRunner {

    enum Kind {
        PASSED("geçti"),
        COMPILE_ERROR("derleme hatası"),
        ASSERTION_FAILED("assert başarısız"),
        TEST_ERROR("test hata verdi"),
        NOT_RUN("test çalıştırılamadı");

        final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    /**
     * @param details       başarısızsa kısaltılmış, yerel yollardan arındırılmış hata çıktısı
     * @param failedMethods geçmeyen test metotlarının adları
     */
    record Result(Kind kind, int testCount, String details, List<String> failedMethods) {

        Result(Kind kind, int testCount, String details) {
            this(kind, testCount, details, List.of());
        }

        /** Test derlendi ve çalıştı mı (sonucu ne olursa olsun). */
        boolean executed() {
            return kind == Kind.PASSED || kind == Kind.ASSERTION_FAILED || kind == Kind.TEST_ERROR;
        }
    }

    /** @param coverageMeasured bu çalıştırmada yeni jacoco.xml üretildi mi */
    record VerifyResult(boolean passed, boolean coverageMeasured, String details) {
    }

    Result runSingle(Target test) throws IOException, InterruptedException;

    VerifyResult verify() throws IOException, InterruptedException;
}
