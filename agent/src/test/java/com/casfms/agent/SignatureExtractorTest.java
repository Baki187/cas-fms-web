package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.casfms.agent.SignatureExtractor.Reference;

class SignatureExtractorTest {

    private static String signature(String packageName, String name, String source) {
        return SignatureExtractor.signature(source, new Reference(packageName, name, null)).orElseThrow().text();
    }

    @Test
    @DisplayName("Record: başlık ve public kurucu görünür; gövde, yorum ve anotasyon değeri görünmez")
    void recordSignature() {
        String text = signature("com.casfms.dto", "ErrorResponse", """
            package com.casfms.dto;
            /** YORUM */
            public record ErrorResponse(@NotBlank(message = "ANOTASYON (1)") String message,
                                        Map<@Size(max = 3) String, List<String>> fieldErrors) {
                private static final String HIDDEN = "SABIT";
                public ErrorResponse {
                    check("KOMPAKT");
                }
                public ErrorResponse(String message) {
                    this(message, Map.of("GOVDE", List.of()));
                }
                private void secret() { }
            }
            """);

        assertEquals("""
            // com.casfms.dto.ErrorResponse
            public record ErrorResponse(String message, Map<String, List<String>> fieldErrors) {
                public ErrorResponse(String message);
            }
            """, text);
    }

    @Test
    @DisplayName("Enum: sabit adları ve public metotlar görünür, sabitlerin değerleri görünmez")
    void enumSignature() {
        String text = signature("com.casfms.domain", "Role", """
            public enum Role {
                ADMIN("GIZLI-DEGER"), PILOT("x") { @Override public String label() { return "GOVDE"; } };
                private final String label;
                Role(String label) { this.label = label; }
                public String label() { return label; }
            }
            """);

        assertEquals("""
            // com.casfms.domain.Role
            public enum Role {
                ADMIN, PILOT;
                private final String label;
                public String label();
            }
            """, text);
    }

    @Test
    @DisplayName("Exception: üst sınıf, kurucu ve Lombok anotasyonu görünür")
    void exceptionSignature() {
        String text = signature("com.casfms.exception", "InvalidFieldException", """
            @Getter
            public class InvalidFieldException extends RuntimeException {
                private final String field;
                private String cached = "ILK-DEGER";
                public InvalidFieldException(String field, String message) { super(message); this.field = field; }
                public <T extends Comparable<T>> T max(List<T> items) throws IOException { return null; }
                void internal() { }
            }
            """);

        assertEquals("""
            // com.casfms.exception.InvalidFieldException
            @Getter public class InvalidFieldException extends RuntimeException {
                private final String field;
                private String cached;
                public InvalidFieldException(String field, String message);
                public <T extends Comparable<T>> T max(List<T> items) throws IOException;
            }
            """, text);
    }

    @Test
    @DisplayName("Servis imzası çıkarılmaz; içindeki kullanılan record çıkarılır")
    void otherTypesAreNotSent() {
        String service = "public class AuthService { public record Login(String user) { } public void login() { } }";
        assertTrue(SignatureExtractor.signature(service,
            new Reference("com.casfms.service", "AuthService", null)).isEmpty());

        var nested = SignatureExtractor.signature(service,
            new Reference("com.casfms.service", "AuthService", "Login")).orElseThrow();
        assertTrue(nested.name().endsWith("AuthService.java → Login"));
        assertTrue(nested.text().contains("public record Login(String user)"));
        assertFalse(nested.text().contains("login()"));
    }

    @Test
    @DisplayName("Entity: Lombok anotasyonları ve alanlar görünür; sütun adları ve ilk değerler görünmez")
    void entitySignature() {
        assertEquals("""
            // com.casfms.domain.User
            @Getter @Setter public class User {
                private String passwordHash;
                private boolean active;
                public boolean isPilot();
            }
            """, signature("com.casfms.domain", "User", """
            @Entity @Table(name = "app_user") @Getter @Setter
            public class User {
                @Column(name = "password_hash") private String passwordHash;
                private boolean active = true;
                public boolean isPilot() { return "GOVDE".isEmpty(); }
            }
            """));
    }

    @Test
    @DisplayName("Repository: metot imzaları görünür, @Query metni görünmez")
    void repositorySignature() {
        assertEquals("""
            // com.casfms.repository.UserRepository
            public interface UserRepository extends JpaRepository<User, Long> {
                public record RoleCount(Role role, long count) {
                }
                List<RoleCount> countByRole(Role role);
            }
            """, signature("com.casfms.repository", "UserRepository", """
            public interface UserRepository extends JpaRepository<User, Long> {
                record RoleCount(Role role, long count) { }
                @Query("SELECT GIZLI-SORGU") List<RoleCount> countByRole(@Param("r") Role role);
            }
            """));
    }

    @Test
    @DisplayName("Yalnızca kullanılan proje tipleri aranır: import, aynı paket ve iç tip")
    void findsReferences() {
        List<Reference> references = SignatureExtractor.references("""
            package com.casfms.service;
            import java.util.List;
            import com.casfms.dto.ErrorResponse;
            import com.casfms.dto.Unused;
            import com.casfms.repository.UserRepository.RoleCount;
            /** {@link Unused} */
            public class SampleService {
                List<ErrorResponse> errors(RoleCount count, Helper helper, Inner inner) { return null; }
                record Inner() { }
            }
            """);

        assertEquals(List.of(new Reference("com.casfms.dto", "ErrorResponse", null),
            new Reference("com.casfms.repository", "UserRepository", "RoleCount"),
            new Reference("com.casfms.service", "Helper", null)), references);
    }
}
