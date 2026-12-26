package com.casfms.agent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import com.sun.source.tree.ImportTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.util.TreeScanner;

/** Test sınıfını, geçen ve geçmeyen test metotları için iki ayrı sınıf metnine böler. */
final class MethodSplitter {

    private MethodSplitter() {
    }

    /**
     * @param kept      yalnızca geçen testleri içeren sınıf
     * @param separated yalnızca geçmeyen testleri içeren sınıf (yardımcı kod ikisinde de kalır)
     * @param names     ayrılan metotların adları
     */
    record Split(String kept, String separated, List<String> names) {
    }

    private record Method(String name, int start, int end) {
    }

    /**
     * Boş döner: geçmeyen yoksa, hiç geçen test kalmıyorsa veya hata bir test metoduna bağlanamıyorsa
     * (ör. @BeforeAll). Aynı adlı metotlar (overload) birlikte ayrılır.
     */
    static Optional<Split> split(String code, Collection<String> failedMethods) {
        JavaSource java = JavaSource.parse(code);
        List<Method> tests = new ArrayList<>();
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitMethod(MethodTree node, Void unused) {
                if (JavaSource.isTest(node)) {
                    tests.add(new Method(node.getName().toString(),
                        (int) java.positions().getStartPosition(java.unit(), node),
                        (int) java.positions().getEndPosition(java.unit(), node)));
                }
                return super.visitMethod(node, unused);
            }
        }.scan(java.unit(), null);

        Set<String> failed = new TreeSet<>(failedMethods);
        List<String> names = tests.stream().map(Method::name).distinct().filter(failed::contains).toList();
        if (!java.valid() || failed.isEmpty() || names.size() != failed.size()
                || tests.stream().allMatch(test -> failed.contains(test.name()))) {
            return Optional.empty();
        }
        return Optional.of(new Split(without(java, tests, failed::contains),
            without(java, tests, name -> !failed.contains(name)), names));
    }

    private static String without(JavaSource java, List<Method> tests, Predicate<String> removed) {
        StringBuilder code = new StringBuilder(java.text());
        for (Method test : tests.reversed()) {
            if (removed.test(test.name())) {
                code.delete(startWithComments(java.text(), test.start()), endOfLine(java.text(), test.end()));
            }
        }
        return removeUnusedImports(java, code.toString());
    }

    /** Metodun hemen üstündeki yorum satırları ve bir boş satır da metotla birlikte gider. */
    private static int startWithComments(String text, int start) {
        int line = text.lastIndexOf('\n', start - 1) + 1;
        if (!text.substring(line, start).isBlank()) {
            return start; // metot satır başında başlamıyor
        }
        while (line > 0) {
            int previous = text.lastIndexOf('\n', line - 2) + 1;
            String content = text.substring(previous, line).strip();
            if (content.isEmpty()) {
                return previous;
            }
            if (!content.startsWith("//") && !content.startsWith("/*") && !content.startsWith("*")) {
                return line;
            }
            line = previous;
        }
        return line;
    }

    private static int endOfLine(String text, int end) {
        int newLine = text.indexOf('\n', end);
        return newLine >= 0 && text.substring(end, newLine).isBlank() ? newLine + 1 : end;
    }

    private static String removeUnusedImports(JavaSource java, String code) {
        String result = code;
        String body = code.replaceAll("(?m)^\\s*import\\s.*$", "");
        for (ImportTree statement : java.unit().getImports()) {
            String name = statement.getQualifiedIdentifier().toString();
            String simple = name.substring(name.lastIndexOf('.') + 1);
            if (!simple.equals("*") && !Pattern.compile("\\b" + Pattern.quote(simple) + "\\b").matcher(body).find()) {
                result = result.replaceFirst("(?m)^\\s*?import\\s+(static\\s+)?" + Pattern.quote(name) + "\\s*;[ \\t]*\\R", "");
            }
        }
        return result;
    }
}
