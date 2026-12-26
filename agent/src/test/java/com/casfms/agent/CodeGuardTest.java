package com.casfms.agent;

import static com.casfms.agent.Fixtures.GOOD_CODE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.casfms.agent.ProjectFiles.Target;

class CodeGuardTest {

    private static final Target TEST = new Target("com.casfms.aigen.service", "SampleServiceAiGenTest");

    private static String withStatement(String statement) {
        return GOOD_CODE.replace("assertEquals(3, 1 + 2);", "assertEquals(3, 1 + 2);\n        " + statement);
    }

    @Test
    @DisplayName("Temiz kod güvenlik ve kural denetiminden geçer")
    void cleanCodePasses() {
        assertEquals(List.of(), CodeGuard.securityViolations(GOOD_CODE));
        assertEquals(List.of(), CodeGuard.ruleViolations(GOOD_CODE, TEST));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "System.exit(0);",
        "System . exit (0);",
        "System./* gizli */exit(0);",
        "Sys\\u0074em.exit(0);",
        "Runnable r = () -> java.lang.System.exit(1);",
        "java.util.function.IntConsumer c = System::exit;",
        "System.getenv(\"GEMINI_API_KEY\");",
        "System.setProperty(\"a\", \"b\");",
        "Runtime.getRuntime().exec(\"calc\");",
        "Runtime.getRuntime().halt(1);",
        "new ProcessBuilder(\"cmd\").start();",
        "System.loadLibrary(\"x\");",
        "java.nio.file.Files.delete(null);",
        "Files.writeString(null, \"x\");",
        "new java.io.File(\"x\").delete();",
        "new java.io.FileOutputStream(\"x\");",
        "new java.io.FileWriter(\"x\");",
        "new java.io.RandomAccessFile(\"x\", \"rw\");",
        "new java.net.URL(\"http://example.com\").openStream();",
        "new java.net.Socket(\"example.com\", 80);",
        "java.net.http.HttpClient.newHttpClient();",
        "java.net.URI.create(\"http://x\").toURL().openStream();",
        "new RestTemplate().getForObject(\"http://x\", String.class);",
        "RestClient.create();",
        "String.class.getDeclaredField(\"value\");",
        "field.setAccessible(true);",
        "ReflectionTestUtils.setField(service, \"a\", 1);",
        "Class.forName(\"java.lang.Run\" + \"time\");",
        "method.invoke(null);",
        "java.lang.reflect.Field f = null;",
        "java.lang.invoke.MethodHandles.lookup();"
    })
    @DisplayName("Yasaklı ifade reddedilir")
    void forbiddenStatementsAreRejected(String statement) {
        assertFalse(CodeGuard.securityViolations(withStatement(statement)).isEmpty(), statement);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "import static java.lang.System.*;", "import java.io.*;", "import java.net.*;", "import java.nio.file.*;",
        "import java.lang.reflect.*;"
    })
    @DisplayName("Yasaklı import reddedilir")
    void forbiddenImportsAreRejected(String line) {
        String code = GOOD_CODE.replace("import org.junit.jupiter.api.Tag;", line + "\nimport org.junit.jupiter.api.Tag;");
        assertFalse(CodeGuard.securityViolations(code).isEmpty(), line);
    }

    @ParameterizedTest
    @ValueSource(strings = {"package com.casfms.service;", "package com.casfms.aigenx;", "", "// package com.casfms.aigen.service;"})
    @DisplayName("aigen dışındaki paket reddedilir")
    void otherPackagesAreRejected(String declaration) {
        String code = GOOD_CODE.replace("package com.casfms.aigen.service;", declaration);
        assertFalse(CodeGuard.securityViolations(code).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "String s = \"System.exit ve Runtime yalnızca metin\";",
        "// Files.delete ve new Socket() yalnızca yorum",
        "RuntimeException ex = new RuntimeException(\"x\");",
        "fieldError.getField();",
        "Charset.forName(\"UTF-8\");",
        "String URL = \"/api/missions\";",
        "java.net.URI uri = java.net.URI.create(\"/x\");",
        "java.io.IOException ex = new java.io.IOException();"
    })
    @DisplayName("Zararsız benzer ifadeler güvenlik ihlali sayılmaz")
    void harmlessLookalikesPass(String statement) {
        assertEquals(List.of(), CodeGuard.securityViolations(withStatement(statement)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Thread.sleep(100);", "TimeUnit.SECONDS.sleep(1);", "MockMvcBuilders.webAppContextSetup(null);",
        "new JdbcTemplate();", "Assumptions.assumeTrue(false);"
    })
    @DisplayName("Kurala aykırı ifade düzeltmeye gönderilir")
    void statementsAgainstRules(String statement) {
        assertFalse(CodeGuard.ruleViolations(withStatement(statement), TEST).isEmpty(), statement);
    }

    @Test
    @DisplayName("Eksik etiket, REQ etiketi, Spring bağlamı, @Disabled ve assert'siz test kural ihlalidir")
    void structuralRules() {
        for (String code : List.of(
                GOOD_CODE.replace("@Tag(\"AI-AGENT\")", ""),
                GOOD_CODE.replace("@Tag(\"AI-AGENT\")", "// @Tag(\"AI-AGENT\")"),
                GOOD_CODE.replace("@Tag(\"AI-AGENT\")", "@Tag(\"AI-AGENT\") @Tag(\"REQ-CALC-01\")"),
                GOOD_CODE.replace("@Tag(\"AI-AGENT\")", "@Tag(\"AI-AGENT\") @SpringBootTest"),
                GOOD_CODE.replace("@DisplayName(\"Toplama doğru\")", "@Disabled"),
                GOOD_CODE.replace("assertEquals(3, 1 + 2);", "int a = 3;"),
                GOOD_CODE.replace("aigen.service", "aigen.route"))) {
            assertFalse(CodeGuard.ruleViolations(code, TEST).isEmpty(), code);
        }
    }
}
