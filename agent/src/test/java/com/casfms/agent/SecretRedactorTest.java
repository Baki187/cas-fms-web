package com.casfms.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.casfms.agent.SecretRedactor.Redacted;

class SecretRedactorTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "String password = \"@\";", "PASSWORD=\"@\";", "this.userPassword = \"@\";", "String parola = \"@\";",
        "String clientSecret = \"@\";", "accessToken = \"@\";", "String apiKey = \"@\";", "String API_KEY = \"@\";",
        "String key = \"@\";", "String signingKey = \"@\";", "String password =\n    \"@\";",
        "String token = decode(\"@\");", "user.setPassword(\"@\");", "user.setPasswordHash( \"@\");"
    })
    @DisplayName("Gizli adlı değişken veya alana verilen metin gizlenir")
    void secretAssignments(String template) {
        assertEquals(new Redacted(template.replace("@", "<GİZLENDİ>"), 1),
            SecretRedactor.redact(template.replace("@", "de\\\"ger;1")));
    }

    @Test
    @DisplayName("Demo parola ve AIza değeri nerede geçerse geçsin gizlenir")
    void knownValuesAnywhere() {
        assertEquals(new Redacted("f(\"<GİZLENDİ>\"); // <GİZLENDİ>\n\"<GİZLENDİ>, <GİZLENDİ>, alan\"", 4),
            SecretRedactor.redact("f(\"Test1234!\"); // AIzaSyA-b_9\n\"YeniParola1, yeniparola2, alan\""));
    }

    @Test
    @DisplayName("Aynı ifadedeki her metin ayrı sayılır; bir değer iki kez sayılmaz")
    void countsEachValueOnce() {
        assertEquals(new Redacted("String[] passwords = {\"<GİZLENDİ>\", \"<GİZLENDİ>\"};", 2),
            SecretRedactor.redact("String[] passwords = {\"Test1234!\", \"b\"};"));
    }

    @Test
    @DisplayName("Çok satırlı metin gizlenince satır sayısı değişmez")
    void keepsLineNumbers() {
        String code = "String secret = \"\"\"\n    a\n    b\n    \"\"\";\nint x;";
        Redacted result = SecretRedactor.redact(code);
        assertEquals(1, result.count());
        assertEquals(code.lines().count(), result.text().lines().count());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "String name = \"Mk-82\";", "String keyboard = \"tr\";", "String monkey = \"x\";",
        "if (password == null) throw new X(\"Parola boş\");", "String password = \"\";",
        "String password = request.password(); log(\"tamam\");"
    })
    @DisplayName("Gizli olmayan metinler değişmez")
    void otherTextIsUntouched(String code) {
        assertEquals(new Redacted(code, 0), SecretRedactor.redact(code));
    }
}
