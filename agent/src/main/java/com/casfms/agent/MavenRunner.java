package com.casfms.agent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.w3c.dom.Element;

import com.casfms.agent.ProjectFiles.Target;

/** Backend'in Maven Wrapper'ını çağırır. Tam çıktılar: backend/target/ai-agent/*.log */
public final class MavenRunner implements TestRunner {

    private static final int MAX_DETAILS = 4000;
    private static final boolean WINDOWS = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");

    private final ProjectFiles files;

    public MavenRunner(ProjectFiles files) {
        this.files = files;
    }

    @Override
    public Result runSingle(Target test) throws IOException, InterruptedException {
        Path report = files.backend().resolve("target/surefire-reports/TEST-" + test.fullName() + ".xml");
        Files.deleteIfExists(report);
        // jacoco.skip: kapsam verisi yalnızca sondaki verify'da toplanır
        Run run = maven(test.className() + ".log", Duration.ofMinutes(5),
            "test", "-Dtest=" + test.fullName(), "-Djacoco.skip=true");
        if (run.timedOut()) {
            return new Result(Kind.NOT_RUN, 0, "Test 5 dakikada bitmedi, durduruldu");
        }
        if (Files.isRegularFile(report)) {
            return readReport(report, run);
        }
        Kind kind = run.output().contains("COMPILATION ERROR") ? Kind.COMPILE_ERROR : Kind.NOT_RUN;
        return new Result(kind, 0, errorLines(run.output()));
    }

    @Override
    public VerifyResult verify() throws IOException, InterruptedException {
        Path xml = files.jacocoXml();
        FileTime previous = Files.getLastModifiedTime(xml);
        Run run = maven("verify.log", Duration.ofMinutes(20), "verify");
        // Unit testler kalırsa Maven yeni rapor üretmeden durur; eski rapor yeni ölçüm sanılmamalı
        boolean measured = Files.getLastModifiedTime(xml).compareTo(previous) > 0;
        boolean passed = !run.timedOut() && run.exitCode() == 0;
        String details = run.timedOut() ? "verify 20 dakikada bitmedi, durduruldu" : passed ? "" : errorLines(run.output());
        return new VerifyResult(passed, measured, details);
    }

    private Result readReport(Path report, Run run) throws IOException {
        Element suite;
        try (InputStream in = Files.newInputStream(report)) {
            suite = JacocoXmlParser.readXml(in);
        }
        int tests = JacocoXmlParser.number(suite, "tests");
        List<String> problems = new ArrayList<>();
        Set<String> failedMethods = new LinkedHashSet<>();
        Kind kind = Kind.PASSED;
        for (Element testCase : JacocoXmlParser.children(suite, "testcase")) {
            // Surefire: AssertionError → failure, diğer istisnalar → error
            for (Element failure : JacocoXmlParser.children(testCase, "failure")) {
                kind = Kind.ASSERTION_FAILED;
                problems.add(describe(testCase, failure));
                failedMethods.add(methodName(testCase));
            }
            for (Element error : JacocoXmlParser.children(testCase, "error")) {
                kind = kind == Kind.ASSERTION_FAILED ? kind : Kind.TEST_ERROR;
                problems.add(describe(testCase, error));
                failedMethods.add(methodName(testCase));
            }
        }
        if (kind == Kind.PASSED && (tests == 0 || run.exitCode() != 0)) {
            return new Result(Kind.NOT_RUN, tests, tests == 0 ? "Hiç test çalışmadı" : errorLines(run.output()));
        }
        return new Result(kind, tests, clean(String.join("\n\n", problems)), List.copyOf(failedMethods));
    }

    /** Parametreli testte ad "metot(int)[1]" biçimindedir; yalnızca metot adı alınır. */
    static String methodName(Element testCase) {
        return testCase.getAttribute("name").split("[^\\w$]", 2)[0];
    }

    private static String describe(Element testCase, Element problem) {
        String trace = problem.getTextContent().strip().lines().limit(12).collect(Collectors.joining("\n"));
        return "Test: " + testCase.getAttribute("name") + "\n" + trace;
    }

    private String errorLines(String output) {
        return clean(output.lines().filter(line -> line.startsWith("[ERROR]"))
            .filter(line -> !line.contains("[Help") && !line.contains("Re-run Maven") && !line.contains("full stack trace"))
            .distinct().collect(Collectors.joining("\n")));
    }

    /** Yerel klasör adları (kullanıcı adı içerebilir) çıkarılır, uzunluk sınırlanır. */
    private String clean(String text) {
        String result = text;
        for (String path : List.of(files.root().toString(), System.getProperty("user.home"))) {
            result = result.replace(path, "...").replace(path.replace('\\', '/'), "...");
        }
        return result.length() <= MAX_DETAILS ? result : result.substring(0, MAX_DETAILS) + "\n... (kısaltıldı)";
    }

    private record Run(int exitCode, boolean timedOut, String output) {
    }

    private Run maven(String logName, Duration limit, String... arguments) throws IOException, InterruptedException {
        Path log = files.backend().resolve("target/ai-agent").resolve(logName);
        Files.createDirectories(log.getParent());

        List<String> command = new ArrayList<>(WINDOWS
            ? List.of(files.backend().resolve("mvnw.cmd").toString())
            : List.of("sh", files.backend().resolve("mvnw").toString()));
        command.addAll(List.of("-B", "-ntp"));
        command.addAll(List.of(arguments));

        ProcessBuilder builder = new ProcessBuilder(command).directory(files.backend().toFile())
            .redirectErrorStream(true).redirectOutput(log.toFile());
        builder.environment().remove("GEMINI_API_KEY"); // üretilen test kodu anahtarı göremesin
        builder.environment().putIfAbsent("JAVA_HOME", System.getProperty("java.home"));

        Process process = builder.start();
        process.getOutputStream().close();
        boolean finished = false;
        try {
            finished = process.waitFor(limit.toSeconds(), TimeUnit.SECONDS);
        } finally {
            if (!finished) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly().waitFor();
            }
        }
        String output = new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
        return new Run(finished ? process.exitValue() : -1, !finished, output);
    }
}
