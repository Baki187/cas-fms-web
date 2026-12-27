package com.casfms.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreeScanner;

/**
 * "Olası totoloji" uyarısı: when(mock.x()).thenReturn(V) yazan testte beklenen değerlerin hepsi V'den geliyorsa
 * test, taklidin döndürdüğünü doğruluyor olabilir. Yalnızca uyarır, reddetmez; kararı insan verir.
 *
 * Basit bir sezgiseldir: değişkenleri adlarıyla izler. V'de geçmeyen tek bir beklenen değer, verify, beklenen
 * hata veya tanınmayan bir doğrulama testi temize çıkarır.
 */
final class TautologyCheck {

    private static final Set<String> STUBS = Set.of("thenReturn", "willReturn", "doReturn");
    private static final Set<String> JUNIT_EXPECTED_FIRST = Set.of("assertEquals", "assertSame", "assertArrayEquals",
        "assertIterableEquals", "assertLinesMatch");

    /** Taklidin döndürdüğü değerde geçen değişken/sabit adları ve düz değerler. */
    private static final class Returned {
        final Set<String> names = new HashSet<>();
        final Set<Object> values = new HashSet<>();
    }

    private TautologyCheck() {
    }

    /** Olası totoloji olan @Test metotlarının adları. */
    static List<String> suspects(String code) {
        JavaSource java = JavaSource.parse(code);
        List<String> suspects = new ArrayList<>();
        if (!java.valid()) {
            return suspects;
        }
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitClass(ClassTree type, Void unused) {
                for (Tree member : type.getMembers()) {
                    if (member instanceof MethodTree method && JavaSource.isTest(method) && isSuspect(method, type)) {
                        suspects.add(method.getName().toString());
                    }
                }
                return super.visitClass(type, unused);
            }
        }.scan(java.unit(), null);
        return suspects;
    }

    private static boolean isSuspect(MethodTree test, ClassTree type) {
        Map<String, List<ExpressionTree>> variables = variables(test, type);
        Returned returned = new Returned();
        for (MethodInvocationTree call : calls(test)) {
            if (STUBS.contains(WeakTestCheck.nameOf(call))) {
                call.getArguments().forEach(value -> collect(value, variables, returned));
            }
        }
        if (returned.names.isEmpty() && returned.values.isEmpty()) {
            return false;
        }
        Set<String> assertingHelpers = assertingHelpers(type);
        boolean checksReturned = false;
        for (MethodInvocationTree call : calls(test)) {
            String name = WeakTestCheck.nameOf(call);
            MethodInvocationTree root = WeakTestCheck.rootOf(call);
            String rootName = WeakTestCheck.nameOf(root);
            if (rootName.startsWith("assertThat") && root != call) {
                if (!rootName.equals("assertThat")) {
                    return false; // assertThatThrownBy ...: hata yolu
                }
                if (WeakTestCheck.NAVIGATION.contains(name) || isNeutral(name)) {
                    continue;
                }
                if (!chainExpectsReturned(name, call.getArguments(), variables, returned)) {
                    return false;
                }
                checksReturned = true;
            } else if (JUNIT_EXPECTED_FIRST.contains(name)) {
                if (!isFrom(call.getArguments().getFirst(), variables, returned, new HashSet<>())) {
                    return false;
                }
                checksReturned = true;
            } else if (name.equals("assertTrue") || name.equals("assertFalse")) {
                if (!returned.values.contains(name.equals("assertTrue"))) {
                    return false;
                }
                checksReturned = true;
            } else if (isCheck(name) && !isNeutral(name) && !name.equals("assertAll")
                    && !(name.equals("assertThat") && call.getArguments().size() == 1)
                    || assertingHelpers.contains(name)) {
                return false; // verify, assertThrows, andExpect, yardımcı metottaki doğrulama ...
            }
        }
        return checksReturned;
    }

    private static boolean isNeutral(String name) {
        return WeakTestCheck.NOT_NULL.contains(name) || name.equals("isPresent");
    }

    private static boolean isCheck(String name) {
        return name.startsWith("assert") || name.startsWith("verify") || name.startsWith("andExpect")
            || name.equals("should") || name.equals("fail");
    }

    /** AssertJ halkasının beklediği değer taklidin döndürdüğünden mi geliyor. */
    private static boolean chainExpectsReturned(String name, List<? extends ExpressionTree> expected,
                                                Map<String, List<ExpressionTree>> variables, Returned returned) {
        if (name.equals("isTrue") || name.equals("isFalse")) {
            return returned.values.contains(name.equals("isTrue"));
        }
        return !name.startsWith("doesNot") && !name.startsWith("isNot") && !expected.isEmpty()
            && expected.stream().allMatch(value -> isFrom(value, variables, returned, new HashSet<>()));
    }

    /** Değer, döndürülen değerin kendisi, bir parçası veya yalnızca onun parçalarından kurulmuş bir nesne mi. */
    private static boolean isFrom(ExpressionTree expression, Map<String, List<ExpressionTree>> variables,
                                  Returned returned, Set<String> visited) {
        return switch (expression) {
            case ParenthesizedTree inner -> isFrom(inner.getExpression(), variables, returned, visited);
            case LiteralTree literal -> returned.values.contains(literal.getValue())
                || literal.getValue() instanceof String text && !text.isEmpty() && returned.values.stream()
                    .anyMatch(value -> value instanceof String whole && whole.contains(text));
            case IdentifierTree identifier -> {
                String name = identifier.getName().toString();
                List<ExpressionTree> assigned = variables.getOrDefault(name, List.of());
                yield returned.names.contains(name) || visited.add(name) && !assigned.isEmpty()
                    && assigned.stream().allMatch(value -> isFrom(value, variables, returned, visited));
            }
            case MemberSelectTree select -> returned.names.contains(select.toString())
                || !isTypeName(select.getExpression()) && isFrom(select.getExpression(), variables, returned, visited);
            case NewClassTree created -> allFrom(created.getArguments(), variables, returned, visited);
            case MethodInvocationTree call when call.getMethodSelect() instanceof MemberSelectTree select
                    && !isTypeName(select.getExpression()) ->
                isFrom(select.getExpression(), variables, returned, visited) && (call.getArguments().isEmpty()
                    || select.getIdentifier().contentEquals("get")); // V.name(), V.get(0)
            case MethodInvocationTree call -> allFrom(call.getArguments(), variables, returned, visited); // List.of(...), tuple(...)
            default -> false;
        };
    }

    private static boolean allFrom(List<? extends ExpressionTree> parts, Map<String, List<ExpressionTree>> variables,
                                   Returned returned, Set<String> visited) {
        return !parts.isEmpty() && parts.stream().allMatch(part -> isFrom(part, variables, returned, visited));
    }

    /** Döndürülen ifadedeki adları ve değerleri, değişkenlerin ilk değerlerini de izleyerek toplar. */
    private static void collect(Tree value, Map<String, List<ExpressionTree>> variables, Returned returned) {
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitLiteral(LiteralTree node, Void unused) {
                returned.values.add(node.getValue());
                return null;
            }

            @Override
            public Void visitIdentifier(IdentifierTree node, Void unused) {
                if (!isTypeName(node) && returned.names.add(node.getName().toString())) {
                    scan(variables.get(node.getName().toString()), null);
                }
                return null;
            }

            @Override
            public Void visitMemberSelect(MemberSelectTree node, Void unused) {
                if (isTypeName(node.getExpression())) {
                    returned.names.add(node.toString()); // MissionStatus.DRAFT
                }
                return super.visitMemberSelect(node, unused);
            }

            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
                String name = WeakTestCheck.nameOf(node);
                if (name.equals("of") || name.equals("asList")) {
                    returned.values.add(node.getArguments().size()); // hasSize(1) de V'den türetilir
                }
                return super.visitMethodInvocation(node, unused);
            }
        }.scan(value, null);
    }

    /** Alanlar ve testin değişkenleri: atanan ifadeler ve user.setName(...) ile verilen değerler. */
    private static Map<String, List<ExpressionTree>> variables(MethodTree test, ClassTree type) {
        Map<String, List<ExpressionTree>> variables = new HashMap<>();
        TreeScanner<Void, Void> scanner = new TreeScanner<>() {
            @Override
            public Void visitVariable(VariableTree node, Void unused) {
                if (node.getInitializer() != null) {
                    add(node.getName().toString(), node.getInitializer());
                }
                return super.visitVariable(node, unused);
            }

            @Override
            public Void visitAssignment(AssignmentTree node, Void unused) {
                add(node.getVariable().toString(), node.getExpression());
                return super.visitAssignment(node, unused);
            }

            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
                if (node.getMethodSelect() instanceof MemberSelectTree select
                        && select.getExpression() instanceof IdentifierTree receiver
                        && select.getIdentifier().toString().startsWith("set")) {
                    node.getArguments().forEach(value -> add(receiver.getName().toString(), value));
                }
                return super.visitMethodInvocation(node, unused);
            }

            private void add(String name, ExpressionTree value) {
                variables.computeIfAbsent(name, key -> new ArrayList<>()).add(value);
            }
        };
        type.getMembers().stream().filter(VariableTree.class::isInstance).forEach(field -> scanner.scan(field, null));
        scanner.scan(test, null);
        return variables;
    }

    private static Set<String> assertingHelpers(ClassTree type) {
        Set<String> names = new HashSet<>();
        for (Tree member : type.getMembers()) {
            if (member instanceof MethodTree method && !JavaSource.isTest(method)
                    && calls(method).stream().anyMatch(call -> isCheck(WeakTestCheck.nameOf(call)))) {
                names.add(method.getName().toString());
            }
        }
        return names;
    }

    private static List<MethodInvocationTree> calls(MethodTree method) {
        List<MethodInvocationTree> calls = new ArrayList<>();
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
                calls.add(node);
                return super.visitMethodInvocation(node, unused);
            }
        }.scan(method.getBody(), null);
        return calls;
    }

    /** RouteLegView, RouteLegView.Point → tür; MAX_COUNT ve user → değer. */
    private static boolean isTypeName(ExpressionTree expression) {
        return expression.toString().matches("([\\w]+\\.)*[A-Z]\\w*[a-z]\\w*");
    }
}
