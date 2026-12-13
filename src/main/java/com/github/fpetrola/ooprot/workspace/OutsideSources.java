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

    private static String siteOf(Path file, Node node) {
        return file.toString().replace('\\', '/') + ":" + node.getBegin().map(position -> position.line).orElse(0);
    }
}
