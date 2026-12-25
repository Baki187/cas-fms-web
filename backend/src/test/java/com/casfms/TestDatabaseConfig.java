package com.casfms;

import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Test çalıştırmasının başında test veritabanını bir kez temizleyip yeniden kurar (Flyway clean + migrate),
 * böylece her çalıştırma aynı seed verisiyle başlar. Aynı çalıştırmada açılan sonraki Spring context'leri
 * yalnızca migrate yapar.
 */
@TestConfiguration
class TestDatabaseConfig {

    private static final AtomicBoolean CLEANED = new AtomicBoolean();

    @Bean
    FlywayMigrationStrategy cleanOncePerRun() {
        return flyway -> {
            requireTestDatabase(flyway);
            if (CLEANED.compareAndSet(false, true)) {
                flyway.clean();
            }
            flyway.migrate();
        };
    }

    /** İkinci emniyet: TEST_DB_URL yanlışlıkla geliştirme veritabanını gösterse bile clean çalışmaz. */
    private static void requireTestDatabase(Flyway flyway) {
        try (var connection = flyway.getConfiguration().getDataSource().getConnection()) {
            String database = connection.getCatalog();
            if (!database.endsWith("_test")) {
                throw new IllegalStateException(
                    "Integration testleri yalnızca adı _test ile biten bir veritabanında çalışır, verilen: " + database);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Test veritabanına bağlanılamadı", e);
        }
    }
}
