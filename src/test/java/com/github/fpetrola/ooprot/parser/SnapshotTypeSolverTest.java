package com.github.fpetrola.ooprot.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.ref.WeakReference;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.MethodCallExpr;

class SnapshotTypeSolverTest {

    private static final String CATALOGO = """
            package com.empresa.proyecto.domain;
            public class Catalogo { public Dinero precioDe(Libro libro) { return null; } }
            """;
    private static final String DINERO = "package com.empresa.proyecto.domain; public class Dinero { }";
    private static final String LIBRO = "package com.empresa.proyecto.domain; public class Libro { }";
    private static final String CARRITO = """
            package com.empresa.proyecto.domain;
            import java.util.*;
            public class Carrito {
                private final Catalogo catalogo = new Catalogo();
                private final Map<Libro, Dinero> precios = new HashMap<>();
                Dinero total(List<Libro> libros) {
                    var primero = libros.get(0);
                    return libros.stream().map(libro -> catalogo.precioDe(libro)).findFirst().orElse(precios.get(primero));
                }
            }
            """;

    @Test
    void resuelveLlamadasEntreUnidadesEnMemoriaConGenericosLambdasYVar() {
        List<CompilationUnit> unidades = unidades();
        SnapshotTypeSolver.connect(unidades);

        List<String> firmas = unidades.getLast().findAll(MethodCallExpr.class).stream()
                .map(llamada -> llamada.resolve().getQualifiedSignature()).toList();

        assertThat(firmas).contains("com.empresa.proyecto.domain.Catalogo.precioDe(com.empresa.proyecto.domain.Libro)",
                "java.util.Map.get(java.lang.Object)");
    }

    @Test
    void lasUnidadesDeUnaFotoDescartadaNoQuedanRetenidasPorElResolvedor() throws InterruptedException {
        WeakReference<CompilationUnit> descartada = new WeakReference<>(resolverYDescartar());

        for (int intento = 0; intento < 50 && descartada.get() != null; intento++) {
            resolverYDescartar();
            System.gc();
            Thread.sleep(20);
        }

        assertThat(descartada.get()).isNull();
    }

    private static CompilationUnit resolverYDescartar() {
        List<CompilationUnit> unidades = unidades();
        SnapshotTypeSolver.connect(unidades);
        unidades.getLast().findAll(MethodCallExpr.class).forEach(MethodCallExpr::resolve);
        return unidades.getLast();
    }

    private static List<CompilationUnit> unidades() {
        return List.of(StaticJavaParser.parse(CATALOGO), StaticJavaParser.parse(DINERO), StaticJavaParser.parse(LIBRO),
                StaticJavaParser.parse(CARRITO));
    }
}
