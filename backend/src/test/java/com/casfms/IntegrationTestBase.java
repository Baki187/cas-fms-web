package com.casfms;

import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Tüm integration testlerinin (*IT) temel sınıfı: "test" profili ve ayrı test veritabanı (casfms_test).
 * Önkoşul: docker compose up -d db (veya TEST_DB_URL ile başka bir Postgres).
 * Yeni bir *IT sınıfı bunu ya da ApiTestSupport'u genişletmelidir; yoksa geliştirme veritabanına bağlanır.
 */
@ActiveProfiles("test")
@Import(TestDatabaseConfig.class)
abstract class IntegrationTestBase {
}
