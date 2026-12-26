package com.casfms.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.Trees;

/** Java kaynağını JDK'nın kendi ayrıştırıcısıyla ağaca çevirir. Yalnızca sözdizimi okunur; derlenmez, çalıştırılmaz. */
record JavaSource(CompilationUnitTree unit, String text, SourcePositions positions, boolean valid) {

    private static final Set<String> TEST_ANNOTATIONS = Set.of("Test", "ParameterizedTest", "RepeatedTest");

    static boolean isTest(MethodTree method) {
        return method.getModifiers().getAnnotations().stream().map(a -> a.getAnnotationType().toString())
            .anyMatch(name -> TEST_ANNOTATIONS.contains(name.substring(name.lastIndexOf('.') + 1)));
    }

    static JavaSource parse(String text) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("Java derleyicisi bulunamadı: agent JRE ile değil JDK 21 ile çalıştırılmalı");
        }
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///Source.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return text;
            }
        };
        DiagnosticCollector<JavaFileObject> problems = new DiagnosticCollector<>();
        JavacTask task = (JavacTask) compiler.getTask(null, null, problems, List.of("-proc:none"), null, List.of(file));
        task.setLocale(Locale.ROOT);
        try {
            CompilationUnitTree unit = task.parse().iterator().next();
            boolean valid = problems.getDiagnostics().stream().noneMatch(d -> d.getKind() == Diagnostic.Kind.ERROR);
            return new JavaSource(unit, text, Trees.instance(task).getSourcePositions(), valid);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
