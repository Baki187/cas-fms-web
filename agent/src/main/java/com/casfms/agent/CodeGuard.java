package com.casfms.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.casfms.agent.ProjectFiles.Target;

/**
 * Üretilen kodu derlemeden ve çalıştırmadan önce denetler. Güvenlik ihlali testi hemen reddettirir; kural ihlali
 * (Thread.sleep, eksik etiket ...) düzeltilmek üzere Gemini'ye geri gönderilir.
 *
 * Yasak liste her kötü niyetli kodu yakalayamaz; ilk süzgeçtir. Üretilen testler commit'ten önce insan tarafından okunur.
 */
public final class CodeGuard {

    private static final Map<String, Pattern> FORBIDDEN = new LinkedHashMap<>();
    private static final Map<String, Pattern> AGAINST_RULES = new LinkedHashMap<>();

    static {
        forbid("System.exit", "\\bSystem(\\.|::)exit\\b|\\bimport static java\\.lang\\.System\\b");
        forbid("ortam değişkeni / sistem özelliği",
            "\\bSystem(\\.|::)(getenv|getProperty|getProperties|setProperty|setProperties|clearProperty)\\b");
        forbid("Runtime (exec, halt)", "\\bRuntime\\b");
        forbid("süreç başlatma (ProcessBuilder)", "\\bProcess(Builder|Handle)?\\b");
        forbid("native kütüphane yükleme", "\\bSystem(\\.|::)load(Library)?\\b");
        forbid("dosya erişimi", "\\bjava\\.nio\\.(file|channels)\\b|\\bjava\\.io\\.\\*"
            + "|\\b(File|Files|Paths|FileOutputStream|FileInputStream|FileWriter|FileReader|RandomAccessFile|PrintWriter"
            + "|FileChannel|FileUtils|FileSystemUtils|FileCopyUtils|FileSystemResource|FileHandler|TempDir)\\b");
        forbid("ağ erişimi", "\\bjava\\.net\\.(?!URI\\b|URISyntaxException\\b)|\\bjavax\\.net\\b|\\bcom\\.sun\\.net\\b"
            + "|\\b(HttpClient|Socket|ServerSocket|DatagramSocket|SocketChannel|URLConnection|HttpURLConnection"
            + "|InetAddress|RestTemplate|TestRestTemplate|RestClient|WebClient|WebTestClient)\\b|\\.toURL\\b");
        forbid("reflection", "\\bjava\\.lang\\.(reflect\\.(?!Method\\b)|invoke\\b)"
            + "|(\\.|::)(getDeclaredFields?|setAccessible|trySetAccessible|getDeclaredConstructors?|invoke|loadClass"
            + "|defineClass|getClassLoader)\\b|(?<!Charset\\.)\\bforName\\b"
            + "|\\b(ReflectionTestUtils|ReflectionUtils|FieldUtils|MethodUtils|Whitebox|Unsafe|MethodHandles|VarHandle"
            + "|DirectFieldAccessor|PropertyAccessorFactory|ClassLoader|URLClassLoader|ScriptEngineManager"
            + "|SpelExpressionParser)\\b");

        rule("Thread.sleep / sleep kullanılamaz", "(\\.|::)sleep\\b|\\bimport static java\\.lang\\.Thread\\b");
        rule("Spring bağlamı başlatılamaz", "@(SpringBootTest|WebMvcTest|DataJpaTest|JdbcTest|ContextConfiguration"
            + "|SpringJUnitConfig|SpringJUnitWebConfig)\\b|\\b(SpringExtension|SpringApplication"
            + "|AnnotationConfigApplicationContext|webAppContextSetup)\\b");
        rule("veritabanı kullanılamaz", "\\bjava\\.sql\\.(DriverManager|Connection)\\b"
            + "|\\b(DriverManager|JdbcTemplate|DataSource|Flyway)\\b");
        rule("test devre dışı bırakılamaz", "@Disabled\\w*|\\bAssumptions\\b|\\bassum(e|ing)\\w*\\(");
    }

    private CodeGuard() {
    }

    private static void forbid(String label, String regex) {
        FORBIDDEN.put(label, Pattern.compile(regex));
    }

    private static void rule(String label, String regex) {
        AGAINST_RULES.put(label, Pattern.compile(regex));
    }

    /** Güvenlik ihlalleri; boş liste = temiz. */
    public static List<String> securityViolations(String code) {
        String text = normalize(code, false);
        List<String> violations = new ArrayList<>();
        if (!(packageOf(text) + ".").startsWith("com.casfms.aigen.")) {
            violations.add("paket com.casfms.aigen altında değil");
        }
        addMatches(FORBIDDEN, text, violations);
        return violations;
    }

    /** İstemdeki test kurallarına aykırılıklar; boş liste = uygun. */
    public static List<String> ruleViolations(String code, Target test) {
        String text = normalize(code, false);
        String withLiterals = normalize(code, true);
        List<String> violations = new ArrayList<>();
        if (!packageOf(text).equals(test.packageName())) {
            violations.add("paket " + test.packageName() + " olmalı");
        }
        addMatches(AGAINST_RULES, text, violations);
        if (!withLiterals.contains("@Tag(\"AI-AGENT\")")) {
            violations.add("@Tag(\"AI-AGENT\") eksik");
        }
        if (withLiterals.contains("@Tag(\"REQ-")) {
            violations.add("@Tag(\"REQ-...\") kullanılamaz (izlenebilirlik matrisini değiştirir)");
        }
        if (!text.contains("@DisplayName(")) {
            violations.add("@DisplayName eksik");
        }
        if (!Pattern.compile("\\b(assert\\w*|verify\\w*|andExpect\\w*|fail)\\(").matcher(text).find()) {
            violations.add("hiçbir assert veya verify yok");
        }
        return violations;
    }

    private static void addMatches(Map<String, Pattern> patterns, String text, List<String> violations) {
        patterns.forEach((label, pattern) -> {
            if (pattern.matcher(text).find()) {
                violations.add(label);
            }
        });
    }

    private static String packageOf(String text) {
        Matcher matcher = Pattern.compile("\\bpackage\\s+([\\w.]+)\\s*;").matcher(text);
        return matcher.find() ? matcher.group(1) : "";
    }

    /** Gizleme yollarını kapatır: unicode kaçışları çözülür, yorumlar atılır, nokta ve parantez önü boşluklar silinir. */
    static String normalize(String code, boolean keepLiterals) {
        String text = stripComments(decodeUnicodeEscapes(code), keepLiterals);
        return text.replaceAll("\\s+", " ").replaceAll(" ?(\\.|::) ?", "$1").replaceAll(" ?\\( ?", "(")
            .replaceAll("@ ", "@");
    }

    private static String decodeUnicodeEscapes(String code) {
        return Pattern.compile("(?<!\\\\)((?:\\\\\\\\)*)\\\\u+([0-9a-fA-F]{4})").matcher(code).replaceAll(match ->
            Matcher.quoteReplacement(match.group(1) + (char) Integer.parseInt(match.group(2), 16)));
    }

    /** Yorumları atar; keepLiterals false ise metin değişmezlerinin içini de boşaltır. */
    private static String stripComments(String code, boolean keepLiterals) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < code.length()) {
            int end;
            if (code.startsWith("//", i)) {
                i = endOfLine(code, i);
            } else if (code.startsWith("/*", i)) {
                end = code.indexOf("*/", i + 2);
                i = end < 0 ? code.length() : end + 2;
                out.append(' ');
            } else if (code.charAt(i) == '"' || code.charAt(i) == '\'') {
                String quote = code.startsWith("\"\"\"", i) ? "\"\"\"" : code.substring(i, i + 1);
                end = endOfLiteral(code, i + quote.length(), quote);
                out.append(keepLiterals ? code.substring(i, end) : "\"\"");
                i = end;
            } else {
                out.append(code.charAt(i++));
            }
        }
        return out.toString();
    }

    private static int endOfLine(String code, int from) {
        int i = from;
        while (i < code.length() && code.charAt(i) != '\n' && code.charAt(i) != '\r') {
            i++;
        }
        return i;
    }

    /** Kapanış tırnağından sonraki konum. Tek satırlık metin kapanmadan satır biterse orada kesilir (kod gizlenemesin). */
    private static int endOfLiteral(String code, int from, String quote) {
        for (int i = from; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '\\') {
                i++;
            } else if (code.startsWith(quote, i)) {
                return i + quote.length();
            } else if (quote.length() == 1 && (c == '\n' || c == '\r')) {
                return i;
            }
        }
        return code.length();
    }
}
