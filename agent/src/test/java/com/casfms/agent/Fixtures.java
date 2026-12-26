package com.casfms.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.casfms.agent.Coverage.BranchGap;
import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.Coverage.Counts;

/** Testlerin ortak örnekleri. */
final class Fixtures {

    static final String GOOD_CODE = """
        package com.casfms.aigen.service;

        import static org.junit.jupiter.api.Assertions.assertEquals;

        import org.junit.jupiter.api.DisplayName;
        import org.junit.jupiter.api.Tag;
        import org.junit.jupiter.api.Test;

        @Tag("AI-AGENT")
        class SampleServiceAiGenTest {

            @Test
            @DisplayName("Toplama doğru")
            void adds() {
                assertEquals(3, 1 + 2);
            }
        }
        """;

    private Fixtures() {
    }

    static ClassCoverage coverage(String packageName, String name, int missedLines, int missedBranches) {
        return new ClassCoverage(packageName, name, new Counts(missedLines, 10, missedBranches, 10),
            List.of(12), List.of(new BranchGap(7, 1, 2)));
    }

    static ClassCoverage sampleService() {
        return coverage("com.casfms.service", "SampleService", 1, 1);
    }

    static void write(Path root, String path, String content) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    static String block(String code) {
        return "```java\n" + code + "```\n";
    }
}
