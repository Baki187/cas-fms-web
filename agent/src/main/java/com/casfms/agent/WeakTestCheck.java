package com.casfms.agent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreeScanner;

/**
 * Derlenip geçen ama az şey doğrulayan testleri bulur. Zayıf test: hiçbir içerik doğrulaması olmayan (yalnızca
 * null değil / HTTP durum kodu kontrolü) @Test metodu veya düzeltmede doğrulama sayısı azalmış sınıf.
 *
 * Doğrulama = AssertJ zincirindeki her kontrol, JUnit assertX, MockMvc andExpect, Mockito verify. Sınıfın kendi
 * yardımcı metotlarındaki doğrulamalar onları çağıran teste sayılır. Reddetmeyen totoloji uyarısı: {@link TautologyCheck}.
 */
final class WeakTestCheck {

    /** AssertJ'de kendisi bir şey doğrulamayan halkalar. */
    static final Set<String> NAVIGATION = Set.of("as", "describedAs", "withFailMessage", "overridingErrorMessage",
        "extracting", "asInstanceOf", "asString", "first", "last", "element", "singleElement", "size", "satisfies",
        "usingRecursiveComparison", "usingComparator", "ignoringFields", "withStrictTypeChecking", "and");
    static final Set<String> NOT_NULL = Set.of("isNotNull", "assertNotNull", "exists", "isNotEmpty", "notNullValue");

    /** Metot başına: toplam ve içerik doğrulaması sayısı, sınıf içinde çağırdığı metotlar. */
    private static final class Checks {
        boolean isTest;
        int total;
        int content;
        final Set<String> calls = new HashSet<>();
    }

    private WeakTestCheck() {
    }

    /** Sınıftaki toplam doğrulama sayısı; kod ayrıştırılamıyorsa 0. */
    static int assertionCount(String code) {
        return analyze(code).values().stream().mapToInt(checks -> checks.total).sum();
    }

    /** @param previousCount önceki denemelerdeki en yüksek doğrulama sayısı; ilk denemede 0 */
    static List<String> problems(String code, int previousCount) {
        Map<String, Checks> methods = analyze(code);
        List<String> problems = new ArrayList<>();
        methods.forEach((name, checks) -> {
            if (checks.isTest && !hasContent(name, methods, new HashSet<>())) {
                problems.add(name + "(): içerik doğrulaması yok (yalnızca null değil veya HTTP durum kodu kontrolü yeterli "
                    + "değil; adının söylediği sonucu, ör. hata mesajını da doğrula)");
            }
        });
        int count = assertionCount(code);
        if (count < previousCount) {
            problems.add("doğrulama sayısı azaldı: önceki denemede " + previousCount + ", şimdi " + count
                + " (derlenmeyen doğrulamayı silme, doğru üye adıyla düzelt)");
        }
        return problems;
    }

    private static boolean hasContent(String name, Map<String, Checks> methods, Set<String> visited) {
        Checks checks = methods.get(name);
        return checks != null && visited.add(name)
            && (checks.content > 0 || checks.calls.stream().anyMatch(call -> hasContent(call, methods, visited)));
    }

    private static Map<String, Checks> analyze(String code) {
        JavaSource java = JavaSource.parse(code);
        Map<String, Checks> methods = new LinkedHashMap<>();
        if (!java.valid()) {
            return methods;
        }
        Set<String> statusVariables = new HashSet<>();
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitMethod(MethodTree node, Void unused) {
                methods.putIfAbsent(node.getName().toString(), new Checks());
                return super.visitMethod(node, unused);
            }

            @Override
            public Void visitVariable(VariableTree node, Void unused) {
                if (node.getInitializer() != null && isStatus(node.getInitializer(), statusVariables)) {
                    statusVariables.add(node.getName().toString());
                }
                return super.visitVariable(node, unused);
            }
        }.scan(java.unit(), null);

        new TreeScanner<Void, Checks>() {
            @Override
            public Void visitMethod(MethodTree node, Checks outer) {
                Checks checks = methods.get(node.getName().toString());
                checks.isTest |= JavaSource.isTest(node);
                return super.visitMethod(node, checks);
            }

            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Checks checks) {
                if (checks != null) {
                    count(node, checks);
                }
                return super.visitMethodInvocation(node, checks);
            }

            private void count(MethodInvocationTree node, Checks checks) {
                String name = nameOf(node);
                if (methods.containsKey(name) && !(node.getMethodSelect() instanceof MemberSelectTree select
                        && !select.getExpression().toString().equals("this"))) {
                    checks.calls.add(name);
                    return;
                }
                MethodInvocationTree root = rootOf(node);
                if (root != node && nameOf(root).startsWith("assertThat")) {
                    if (!NAVIGATION.contains(name)) {
                        boolean weak = NOT_NULL.contains(name) || name.startsWith("hasStatus")
                            || anyWeak(root.getArguments()) || anyWeak(node.getArguments());
                        add(checks, weak);
                    }
                } else if (name.equals("andExpect") || name.equals("andExpectAll")) {
                    node.getArguments().forEach(matcher -> add(checks, isWeakMatcher(matcher)));
                } else if (name.startsWith("verify") || name.equals("should")) {
                    add(checks, false);
                } else if (name.startsWith("assert") && !name.equals("assertAll")
                        && !(name.startsWith("assertThat") && node.getArguments().size() < 2)) {
                    add(checks, NOT_NULL.contains(name) || anyWeak(node.getArguments()));
                }
            }

            private void add(Checks checks, boolean weak) {
                checks.total++;
                checks.content += weak ? 0 : 1;
            }

            private boolean anyWeak(List<? extends ExpressionTree> arguments) {
                return arguments.stream().anyMatch(argument -> isStatus(argument, statusVariables)
                    || isNotNullExpression(argument));
            }
        }.scan(java.unit(), null);
        return methods;
    }

    /** status().isConflict(), jsonPath("$.x").exists(), content().contentType(...) gibi içerik söylemeyen MockMvc kontrolleri. */
    private static boolean isWeakMatcher(ExpressionTree matcher) {
        if (!(matcher instanceof MethodInvocationTree call)) {
            return false;
        }
        String name = nameOf(call);
        return nameOf(rootOf(call)).equals("status") || NOT_NULL.contains(name) || name.startsWith("contentType");
    }

    private static boolean isNotNullExpression(ExpressionTree expression) {
        return expression instanceof BinaryTree binary && binary.getKind() == Tree.Kind.NOT_EQUAL_TO
            && (isNull(binary.getLeftOperand()) || isNull(binary.getRightOperand()));
    }

    private static boolean isNull(ExpressionTree expression) {
        return expression instanceof LiteralTree literal && literal.getKind() == Tree.Kind.NULL_LITERAL;
    }

    /**
     * İfadenin kendisi HTTP durum kodu mu: response.getStatusCode()[.value()], HttpStatus.CONFLICT,
     * result.getResponse().getStatus(). Hata gövdesindeki body.status() içeriktir, buraya girmez.
     */
    private static boolean isStatus(ExpressionTree expression, Set<String> statusVariables) {
        return switch (expression) {
            case ParenthesizedTree inner -> isStatus(inner.getExpression(), statusVariables);
            case IdentifierTree identifier -> statusVariables.contains(identifier.getName().toString());
            case MemberReferenceTree reference -> reference.getName().contentEquals("getStatusCode");
            case MemberSelectTree select -> isHttpStatusType(select.getExpression())
                || select.getExpression().toString().endsWith("HttpServletResponse");
            case MethodInvocationTree call when call.getMethodSelect() instanceof MemberSelectTree select -> {
                String name = select.getIdentifier().toString();
                ExpressionTree receiver = select.getExpression();
                yield name.equals("getStatusCode") || name.equals("getStatusCodeValue") || isHttpStatusType(receiver)
                    || name.equals("getStatus") && receiver.toString().matches("(?s).*[rR]esponse(\\(\\))?")
                    || isStatus(receiver, statusVariables);
            }
            default -> false;
        };
    }

    private static boolean isHttpStatusType(ExpressionTree type) {
        return type.toString().matches("([\\w.]+\\.)?HttpStatus(Code)?");
    }

    static String nameOf(MethodInvocationTree call) {
        return call.getMethodSelect() instanceof MemberSelectTree select ? select.getIdentifier().toString()
            : call.getMethodSelect().toString();
    }

    /** a(x).b().c() → a(x) */
    static MethodInvocationTree rootOf(MethodInvocationTree call) {
        MethodInvocationTree root = call;
        while (root.getMethodSelect() instanceof MemberSelectTree select
                && select.getExpression() instanceof MethodInvocationTree receiver) {
            root = receiver;
        }
        return root;
    }
}
