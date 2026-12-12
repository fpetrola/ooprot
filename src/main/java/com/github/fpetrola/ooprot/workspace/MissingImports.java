package com.github.fpetrola.ooprot.workspace;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.TypeParameter;

/**
 * Los imports que le faltan a un archivo que escribe el servidor (D-057). Las operaciones reciben tipos
 * y cuerpos con nombres simples ({@code Map}, {@code BigDecimal}, {@code Libro}); antes de imprimir, cada
 * nombre simple que no declara el archivo, que no está importado y que no es de {@code java.lang} se
 * busca primero entre los tipos del dominio (si están en otro paquete) y después, en orden, en
 * {@code java.util}, {@code java.math}, {@code java.time}, {@code java.util.function} y
 * {@code java.util.stream}. Lo que no se encuentra queda como está: lo juzga javac.
 */
final class MissingImports {

    private static final List<String> JDK_PACKAGES = List.of("java.util", "java.math", "java.time", "java.util.function",
            "java.util.stream");

    private final Map<String, String> domainTypes;

    /** @param domainTypes nombre simple → nombre calificado de cada tipo del dominio */
    MissingImports(Map<String, String> domainTypes) {
        this.domainTypes = Map.copyOf(domainTypes);
    }

    void completeIn(CompilationUnit unit) {
        String ownPackage = unit.getPackageDeclaration().map(declaration -> declaration.getNameAsString()).orElse("");
        Set<String> declared = new LinkedHashSet<>();
        unit.findAll(TypeDeclaration.class).forEach(type -> declared.add(type.getNameAsString()));
        unit.findAll(TypeParameter.class).forEach(parameter -> declared.add(parameter.getNameAsString()));
        for (String simple : referencedSimpleNames(unit)) {
            if (!declared.contains(simple) && !isImported(unit, simple) && !isInJavaLang(simple)) {
                qualifiedNameOf(simple, ownPackage).ifPresent(qualified -> unit.addImport(qualified));
            }
        }
    }

    private static Set<String> referencedSimpleNames(CompilationUnit unit) {
        Set<String> names = new LinkedHashSet<>();
        unit.findAll(ClassOrInterfaceType.class, type -> type.getScope().isEmpty())
                .forEach(type -> names.add(type.getNameAsString()));
        unit.findAll(NameExpr.class, name -> Character.isUpperCase(name.getNameAsString().charAt(0)) && isScope(name))
                .forEach(name -> names.add(name.getNameAsString()));
        return names;
    }

    private static boolean isScope(NameExpr name) {
        Optional<Node> parent = name.getParentNode();
        return parent.filter(node -> node instanceof FieldAccessExpr access && access.getScope() == name
                || node instanceof MethodCallExpr call && call.getScope().filter(scope -> scope == name).isPresent()
                || node instanceof MethodReferenceExpr reference && reference.getScope() == name).isPresent();
    }

    private static boolean isImported(CompilationUnit unit, String simple) {
        for (ImportDeclaration declaration : unit.getImports()) {
            if (declaration.isStatic()) {
                continue;
            }
            String name = declaration.getNameAsString();
            if (declaration.isAsterisk() ? exists(name + "." + simple) : name.endsWith("." + simple)) {
                return true;
            }
        }
        return false;
    }

    private Optional<String> qualifiedNameOf(String simple, String ownPackage) {
        if (domainTypes.containsKey(simple)) {
            String qualified = domainTypes.get(simple);
            return qualified.equals(ownPackage + "." + simple) ? Optional.empty() : Optional.of(qualified);
        }
        return JDK_PACKAGES.stream().map(jdkPackage -> jdkPackage + "." + simple).filter(MissingImports::exists).findFirst();
    }

    private static boolean isInJavaLang(String simple) {
        return exists("java.lang." + simple);
    }

    private static boolean exists(String qualified) {
        try {
            Class.forName(qualified, false, ClassLoader.getPlatformClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
