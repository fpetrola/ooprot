package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;

/**
 * Los fuentes del proyecto fuera del paquete de dominio (la aplicación, los tests), solo para leer (D-070):
 * el servidor no los escribe, así que una operación que cambia cómo se construye una clase del dominio
 * tiene que saber si la construyen. Se comparan por nombre simple, sin resolver: ante la duda, se listan.
 * Un archivo que no se puede parsear se lista entero.
 */
final class OutsideSources {

    private final Map<Path, String> sources;
    private final int javaRelease;

    OutsideSources(Map<Path, String> sources, int javaRelease) {
        this.sources = new TreeMap<>(sources);
        this.javaRelease = javaRelease;
    }

    /**
     * {@code archivo:línea} de cada clase, enum, record o clase anónima que implementa el rol o una interfaz que lo extiende
     * (también fuera del dominio, con la cadena transitiva; por nombre simple), de cada interfaz que lo extiende, y de
     * cada lambda o referencia a método en un archivo que nombra el rol si el rol tiene un solo mensaje (una lambda lo
     * puede implementar): un mensaje nuevo del rol los dejaría sin
     * compilar (Fase 9b, {@code replaceConditionalWithPolymorphism}). Sin resolver tipos: ante la duda, se listan.
     */
    List<String> implementorsOf(java.util.Set<String> roles, boolean functional) {
        List<String> sites = new ArrayList<>();
        JavaParser parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + javaRelease)));
        Map<Path, CompilationUnit> units = new TreeMap<>();
        sources.forEach((file, source) -> {
            ParseResult<CompilationUnit> parsed = parser.parse(source);
            if (parsed.getResult().isEmpty()) {
                if (roles.stream().anyMatch(source::contains)) {
                    sites.add(file.toString().replace('\\', '/'));
                }
                return;
            }
            units.put(file, parsed.getResult().get());
        });
        java.util.Set<String> names = new java.util.LinkedHashSet<>(roles);
        boolean grew = true;
        while (grew) {
            grew = false;
            for (CompilationUnit unit : units.values()) {
                for (var found : unit.findAll(com.github.javaparser.ast.body.ClassOrInterfaceDeclaration.class,
                        com.github.javaparser.ast.body.ClassOrInterfaceDeclaration::isInterface)) {
                    if (!names.contains(found.getNameAsString()) && found.getExtendedTypes().stream()
                            .anyMatch(extended -> names.contains(extended.getNameAsString()))) {
                        grew = names.add(found.getNameAsString());
                    }
                }
            }
        }
        units.forEach((file, unit) -> {
            String source = sources.get(file);
            if (names.stream().noneMatch(source::contains)) {
                return;
            }
            unit.findAll(com.github.javaparser.ast.type.ClassOrInterfaceType.class,
                            type -> names.contains(type.getNameAsString())
                                    && type.getParentNode().filter(parent -> parent instanceof com.github.javaparser.ast.nodeTypes.NodeWithImplements<?> implementing
                                            && implementing.getImplementedTypes().contains(type)
                                            || parent instanceof com.github.javaparser.ast.body.ClassOrInterfaceDeclaration declaration
                                                    && declaration.getExtendedTypes().contains(type)).isPresent())
                    .forEach(type -> sites.add(siteOf(file, type)));
            unit.findAll(ObjectCreationExpr.class, creation -> names.contains(creation.getType().getNameAsString())
                    && creation.getAnonymousClassBody().isPresent()).forEach(creation -> sites.add(siteOf(file, creation)));
            if (functional) {
                unit.findAll(com.github.javaparser.ast.expr.LambdaExpr.class).forEach(lambda -> sites.add(siteOf(file, lambda)));
                unit.findAll(MethodReferenceExpr.class).forEach(reference -> sites.add(siteOf(file, reference)));
            }
        });
        return sites;
    }

    /** {@code archivo:línea} de cada {@code new Clase(} o {@code Clase::new}. */
    List<String> constructionSitesOf(String simpleName) {
        List<String> sites = new ArrayList<>();
        JavaParser parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + javaRelease)));
        sources.forEach((file, source) -> {
            if (!source.contains(simpleName)) {
                return;
            }
            ParseResult<CompilationUnit> parsed = parser.parse(source);
            if (parsed.getResult().isEmpty()) {
                sites.add(file.toString().replace('\\', '/'));
                return;
            }
            CompilationUnit unit = parsed.getResult().get();
            unit.findAll(ObjectCreationExpr.class, creation -> creation.getType().getNameAsString().equals(simpleName))
                    .forEach(creation -> sites.add(siteOf(file, creation)));
            unit.findAll(MethodReferenceExpr.class, reference -> reference.getIdentifier().equals("new")
                            && reference.getScope().toString().replaceAll(".*\\.", "").equals(simpleName))
                    .forEach(reference -> sites.add(siteOf(file, reference)));
        });
        return sites;
    }

    /**
     * {@code archivo:línea} de cada llamada {@code .selector(...)} (con esa aridad, si se da) y de cada referencia
     * {@code ::selector} en cualquier archivo de fuera del dominio. Sin resolver tipos: ante la duda, se listan (falla
     * cerrado, D-101). No se filtra por el nombre de la clase: un emisor puede recibir el objeto sin nombrarlo
     * ({@code fabrica.crear().vacia()}, revisión de la Fase 9a), así que {@code simpleName} no filtra.
     */
    List<String> sendSitesOf(String simpleName, String selector, java.util.OptionalInt arity) {
        List<String> sites = new ArrayList<>();
        JavaParser parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + javaRelease)));
        sources.forEach((file, source) -> {
            if (!source.contains(selector)) {
                return;
            }
            ParseResult<CompilationUnit> parsed = parser.parse(source);
            if (parsed.getResult().isEmpty()) {
                sites.add(file.toString().replace('\\', '/'));
                return;
            }
            CompilationUnit unit = parsed.getResult().get();
            unit.findAll(com.github.javaparser.ast.expr.MethodCallExpr.class, call -> call.getNameAsString().equals(selector)
                            && (arity.isEmpty() || call.getArguments().size() == arity.getAsInt()))
                    .forEach(call -> sites.add(siteOf(file, call)));
            unit.findAll(MethodReferenceExpr.class, reference -> reference.getIdentifier().equals(selector))
                    .forEach(reference -> sites.add(siteOf(file, reference)));
        });
        return sites;
    }

    /**
     * {@code archivo:línea} de cada uso de la clase que dejaría de compilar o cambiaría de significado si la clase pasa a
     * ser un rol con otros mensajes y otra igualdad: sus miembros estáticos, su construcción, los selectores dados, los
     * imports (también los estáticos, uno por uno o con {@code *}) y cualquier referencia al tipo. Fuera del dominio no se
     * resuelven tipos: todo archivo que nombra el tipo cuenta (falla cerrado, revisión de los pasos 1 a 7 de la 9b).
     */
    List<String> usesOf(String simpleName, java.util.Set<String> selectors) {
        List<String> sites = new ArrayList<>();
        JavaParser parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + javaRelease)));
        sources.forEach((file, source) -> {
            if (!source.contains(simpleName) && selectors.stream().noneMatch(source::contains)) {
                return;
            }
            ParseResult<CompilationUnit> parsed = parser.parse(source);
            if (parsed.getResult().isEmpty() || !parsed.isSuccessful()) {
                sites.add(file.toString().replace('\\', '/'));
                return;
            }
            java.util.Set<Integer> lines = new java.util.TreeSet<>();
            CompilationUnit unit = parsed.getResult().get();
            unit.findAll(com.github.javaparser.ast.expr.FieldAccessExpr.class, access -> named(access.getScope(), simpleName))
                    .forEach(access -> lines.add(lineOf(access)));
            unit.findAll(com.github.javaparser.ast.expr.MethodCallExpr.class, call -> call.getScope()
                            .filter(scope -> named(scope, simpleName)).isPresent()
                            || selectors.contains(call.getNameAsString()))
                    .forEach(call -> lines.add(lineOf(call)));
            unit.findAll(ObjectCreationExpr.class, creation -> creation.getType().getNameAsString().equals(simpleName))
                    .forEach(creation -> lines.add(lineOf(creation)));
            unit.findAll(MethodReferenceExpr.class, reference -> reference.getScope().toString().replaceAll(".*\\.", "")
                            .equals(simpleName) || selectors.contains(reference.getIdentifier()))
                    .forEach(reference -> lines.add(lineOf(reference)));
            unit.findAll(com.github.javaparser.ast.type.ClassOrInterfaceType.class, type -> type.getNameAsString()
                            .equals(simpleName))
                    .forEach(type -> lines.add(lineOf(type)));
            unit.getImports().stream().filter(imported -> java.util.Arrays.asList(imported.getNameAsString().split("\\."))
                            .contains(simpleName))
                    .forEach(imported -> lines.add(lineOf(imported)));
            lines.forEach(line -> sites.add(file.toString().replace('\\', '/') + ":" + line));
        });
        return sites;
    }

    private static boolean named(com.github.javaparser.ast.expr.Expression scope, String simpleName) {
        return scope.toString().replaceAll(".*\\.", "").equals(simpleName)
                && (scope.isNameExpr() || scope.isFieldAccessExpr());
    }

    private static int lineOf(Node node) {
        return node.getBegin().map(position -> position.line).orElse(0);
    }

    private static String siteOf(Path file, Node node) {
        return file.toString().replace('\\', '/') + ":" + node.getBegin().map(position -> position.line).orElse(0);
    }
}
