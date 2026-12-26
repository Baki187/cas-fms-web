package com.casfms.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.lang.model.element.Modifier;

import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreeScanner;

/**
 * Hedef sınıfın kullandığı proje içi tiplerin imzaları: alan adları/türleri, public kurucu ve metotlar.
 * Metot gövdeleri, alan ve sabit değerleri, enum argümanları, yorumlar ve anotasyon değerleri çıktıya hiç girmez.
 *
 * Kapsam: DTO, entity (domain) ve repository paketleri, record, enum ve exception. Servis, controller ve
 * yapılandırma sınıfları gönderilmez.
 */
final class SignatureExtractor {

    private static final String PROJECT = "com.casfms.";
    private static final Set<String> SENT_PACKAGES = Set.of("com.casfms.dto", "com.casfms.domain", "com.casfms.repository");
    private static final Pattern ANNOTATION = Pattern.compile(
        "@[\\w.]+\\s*(?:\\((?:[^()\"]|\"(?:\\\\.|[^\"\\\\])*\")*\\))?\\s*");
    /** Getter, setter ve kurucuları bu anotasyonlar üretir; adları yazılmazsa üyeler görünmez kalır. */
    private static final Set<String> LOMBOK = Set.of("Getter", "Setter", "Data", "Value", "Builder", "NoArgsConstructor",
        "AllArgsConstructor", "RequiredArgsConstructor");

    private SignatureExtractor() {
    }

    /** @param nested dosyanın içindeki tek bir iç tip kullanılıyorsa adı, yoksa null */
    record Reference(String packageName, String topLevel, String nested) {

        String path() {
            return "backend/src/main/java/" + (packageName + "." + topLevel).replace('.', '/') + ".java";
        }
    }

    /** Kaynakta adı geçen proje tipleri. Aynı paketteki tip adaylarının dosyası olmayabilir; çağıran denetler. */
    static List<Reference> references(String source) {
        JavaSource java = JavaSource.parse(source);
        Set<String> used = new TreeSet<>();
        Set<String> declared = new TreeSet<>();
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitImport(ImportTree node, Void unused) {
                return null;
            }

            @Override
            public Void visitClass(ClassTree node, Void unused) {
                declared.add(node.getSimpleName().toString());
                return super.visitClass(node, unused);
            }

            @Override
            public Void visitIdentifier(IdentifierTree node, Void unused) {
                if (Character.isUpperCase(node.getName().charAt(0))) {
                    used.add(node.getName().toString());
                }
                return null;
            }
        }.scan(java.unit(), null);
        used.removeAll(declared);

        String ownPackage = java.unit().getPackageName() == null ? "" : java.unit().getPackageName().toString();
        Map<String, Reference> found = new LinkedHashMap<>();
        for (ImportTree statement : java.unit().getImports()) {
            String name = statement.getQualifiedIdentifier().toString();
            String simple = name.substring(name.lastIndexOf('.') + 1);
            boolean usedHere = !statement.isStatic() && used.remove(simple);
            if (usedHere && name.startsWith(PROJECT)) {
                String[] parts = name.split("\\.");
                int type = 0;
                while (!Character.isUpperCase(parts[type].charAt(0))) {
                    type++;
                }
                found.put(simple, new Reference(String.join(".", List.of(parts).subList(0, type)), parts[type],
                    type == parts.length - 1 ? null : simple));
            }
        }
        if (ownPackage.startsWith(PROJECT)) {
            used.forEach(name -> found.put(name, new Reference(ownPackage, name, null)));
        }
        return List.copyOf(found.values());
    }

    /** @param name rapordaki ad: dosya yolu, yalnızca iç tip gönderiliyorsa ayrıca onun adı */
    record Signature(String name, String text) {
    }

    /** Tipin imzası; tip gönderilecek türden değilse boş. */
    static Optional<Signature> signature(String source, Reference reference) {
        JavaSource java = JavaSource.parse(source);
        for (Tree tree : java.unit().getTypeDecls()) {
            if (tree instanceof ClassTree type && type.getSimpleName().contentEquals(reference.topLevel())) {
                String header = "// " + reference.packageName() + "." + reference.topLevel();
                if (eligible(type, reference.packageName())) {
                    return Optional.of(new Signature(reference.path(), header + "\n" + print(java, type, false, "")));
                }
                return type.getMembers().stream().filter(ClassTree.class::isInstance).map(ClassTree.class::cast)
                    .filter(inner -> inner.getSimpleName().contentEquals(String.valueOf(reference.nested())))
                    .filter(inner -> eligible(inner, reference.packageName())).findFirst()
                    .map(inner -> new Signature(reference.path() + " → " + reference.nested(), header + "." + reference.nested()
                        + "\n" + print(java, inner, type.getKind() == Tree.Kind.INTERFACE, "")));
            }
        }
        return Optional.empty();
    }

    private static boolean eligible(ClassTree type, String packageName) {
        return switch (type.getKind()) {
            case RECORD, ENUM -> true;
            case CLASS, INTERFACE -> SENT_PACKAGES.contains(packageName)
                || type.getSimpleName().toString().endsWith("Exception");
            default -> false;
        };
    }

    private static String print(JavaSource java, ClassTree type, boolean inInterface, String indent) {
        boolean isInterface = type.getKind() == Tree.Kind.INTERFACE;
        boolean isRecord = type.getKind() == Tree.Kind.RECORD;
        String inner = indent + "    ";
        List<String> constants = new ArrayList<>();
        List<String> components = new ArrayList<>();
        List<String> members = new ArrayList<>();
        for (Tree member : type.getMembers()) {
            if (member instanceof VariableTree field) {
                Set<Modifier> flags = field.getModifiers().getFlags();
                String declaration = type(field.getType()) + " " + field.getName();
                if (type.getKind() == Tree.Kind.ENUM && isConstant(type, field)) {
                    constants.add(field.getName().toString());
                } else if (isRecord && !flags.contains(Modifier.STATIC)) {
                    components.add(declaration);
                } else if (isInterface || !flags.contains(Modifier.STATIC) || flags.contains(Modifier.PUBLIC)) {
                    members.add(inner + modifiers(field.getModifiers()) + declaration + ";");
                }
            } else if (member instanceof MethodTree method && (isInterface
                    ? !method.getModifiers().getFlags().contains(Modifier.PRIVATE)
                    : method.getModifiers().getFlags().contains(Modifier.PUBLIC))
                    && !(isRecord && isCompactConstructor(java, type, method))) {
                members.add(inner + method(type, method));
            } else if (member instanceof ClassTree nested && (isInterface
                    || nested.getModifiers().getFlags().contains(Modifier.PUBLIC))
                    && nested.getKind() != Tree.Kind.ANNOTATION_TYPE) {
                members.add(print(java, nested, isInterface, inner).stripTrailing());
            }
        }

        StringBuilder text = new StringBuilder(indent)
            .append(inInterface && !type.getModifiers().getFlags().contains(Modifier.PUBLIC) ? "public " : "")
            .append(modifiers(type.getModifiers()))
            .append(switch (type.getKind()) {
                case RECORD -> "record ";
                case ENUM -> "enum ";
                case INTERFACE -> "interface ";
                default -> "class ";
            }).append(type.getSimpleName()).append(typeParameters(type.getTypeParameters()));
        if (isRecord) {
            text.append('(').append(String.join(", ", components)).append(')');
        }
        if (type.getExtendsClause() != null) {
            text.append(" extends ").append(type(type.getExtendsClause()));
        }
        if (!type.getImplementsClause().isEmpty()) {
            text.append(isInterface ? " extends " : " implements ").append(types(type.getImplementsClause()));
        }
        text.append(" {\n");
        if (!constants.isEmpty()) {
            text.append(inner).append(String.join(", ", constants)).append(";\n");
        }
        members.forEach(member -> text.append(member).append('\n'));
        return text.append(indent).append("}\n").toString();
    }

    private static boolean isConstant(ClassTree type, VariableTree field) {
        return field.getModifiers().getFlags().containsAll(Set.of(Modifier.PUBLIC, Modifier.STATIC, Modifier.FINAL))
            && field.getInitializer() != null && field.getInitializer().getKind() == Tree.Kind.NEW_CLASS
            && type(field.getType()).equals(type.getSimpleName().toString());
    }

    /** "public Ad { ... }": parametreleri record başlığındakiyle aynıdır, ayrıca yazılmaz. */
    private static boolean isCompactConstructor(JavaSource java, ClassTree type, MethodTree method) {
        if (method.getReturnType() != null) {
            return false;
        }
        int start = (int) java.positions().getStartPosition(java.unit(), method);
        int body = (int) java.positions().getStartPosition(java.unit(), method.getBody());
        return !Pattern.compile("\\b" + type.getSimpleName() + "\\s*\\(").matcher(java.text().substring(start, body)).find();
    }

    private static String method(ClassTree type, MethodTree method) {
        String parameters = method.getParameters().stream()
            .map(p -> type(p.getType()) + " " + p.getName()).collect(Collectors.joining(", "));
        String generics = typeParameters(method.getTypeParameters());
        return modifiers(method.getModifiers()) + (generics.isEmpty() ? "" : generics + " ")
            + (method.getReturnType() == null ? type.getSimpleName() : type(method.getReturnType()) + " " + method.getName())
            + "(" + parameters + ")"
            + (method.getThrows().isEmpty() ? "" : " throws " + types(method.getThrows())) + ";";
    }

    private static String modifiers(ModifiersTree modifiers) {
        String lombok = modifiers.getAnnotations().stream().map(AnnotationTree::getAnnotationType).map(Object::toString)
            .filter(LOMBOK::contains).map(name -> "@" + name + " ").collect(Collectors.joining());
        return lombok + modifiers.getFlags().stream().map(flag -> flag + " ").collect(Collectors.joining());
    }

    private static String typeParameters(List<? extends Tree> parameters) {
        return parameters.isEmpty() ? "" : "<" + types(parameters) + ">";
    }

    private static String types(List<? extends Tree> types) {
        return types.stream().map(SignatureExtractor::type).collect(Collectors.joining(", "));
    }

    /** Tür adı; List&lt;@NotBlank(message = "...") String&gt; gibi yazımlardaki anotasyonlar çıkarılır. */
    private static String type(Tree type) {
        return ANNOTATION.matcher(type.toString()).replaceAll("");
    }
}
