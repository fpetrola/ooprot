package com.github.fpetrola.ooprot.arquitectura;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/** Reglas de dependencias entre paquetes del servidor (plan, §5.1), verificadas sobre el propio código. */
class DependenciasEntrePaquetesTest {

    private static final String BASE = "com.github.fpetrola.ooprot";
    private static final List<Unidad> UNIDADES = unidadesDe(Path.of("src/main/java"));

    @Test
    void seAnalizaElCodigoDelServidor() {
        assertThat(UNIDADES).hasSizeGreaterThan(40);
    }

    @Test
    void soloProtocolImportaElSdkMcp() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.importa("io.modelcontextprotocol"))
                .allSatisfy(unidad -> assertThat(unidad.paquete()).isEqualTo(BASE + ".protocol"));
    }

    @Test
    void rulesNoImportaOperation() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.estaEn(BASE + ".rules"))
                .noneSatisfy(unidad -> assertThat(unidad.importa(BASE + ".operation")).isTrue());
    }

    @Test
    void operationNoImportaPipeline() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.estaEn(BASE + ".operation"))
                .noneSatisfy(unidad -> assertThat(unidad.importa(BASE + ".pipeline")).isTrue());
    }

    @Test
    void auditSoloImportaOutcomeDelServidor() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.estaEn(BASE + ".audit"))
                .allSatisfy(unidad -> assertThat(unidad.importaDelServidorFueraDe(BASE + ".outcome", BASE + ".audit")).isFalse());
    }

    @Test
    void modelYParserNoImportanWorkspace() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.estaEn(BASE + ".model") || unidad.estaEn(BASE + ".parser"))
                .noneSatisfy(unidad -> assertThat(unidad.importa(BASE + ".workspace")).isTrue());
    }

    @Test
    void workspaceNoImportaOperationNiPipeline() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.estaEn(BASE + ".workspace"))
                .noneSatisfy(unidad -> assertThat(unidad.importa(BASE + ".operation") || unidad.importa(BASE + ".pipeline"))
                        .isTrue());
    }

    @Test
    void outcomeNoDependeDeOtrosPaquetesDelServidor() {
        assertThat(UNIDADES).filteredOn(unidad -> unidad.estaEn(BASE + ".outcome"))
                .allSatisfy(unidad -> assertThat(unidad.importaDelServidorFueraDe(BASE + ".outcome")).isFalse());
    }

    /**
     * Excepción explícita (D-029): {@code config} solo conoce de JavaParser los niveles de lenguaje
     * ({@code ParserConfiguration.LanguageLevel}), para validar {@code languageLevel} al arrancar.
     */
    @Test
    void configSoloUsaDeJavaParserLosNivelesDeLenguaje() {
        List<Unidad> config = UNIDADES.stream().filter(unidad -> unidad.estaEn(BASE + ".config")).toList();
        assertThat(config).isNotEmpty().allSatisfy(unidad -> {
            assertThat(unidad.importacionesDe("com.github.javaparser"))
                    .isSubsetOf("com.github.javaparser.ParserConfiguration");
            assertThat(unidad.usosDe("ParserConfiguration")).allMatch(uso -> uso.equals("ParserConfiguration.LanguageLevel"));
        });
        assertThat(config).anySatisfy(unidad -> assertThat(unidad.usosDe("ParserConfiguration")).isNotEmpty());
    }

    @Test
    void soloCliUsaLaEntradaYLaSalidaEstandar() {
        assertThat(UNIDADES).filteredOn(Unidad::usaEntradaOSalidaEstandar)
                .allSatisfy(unidad -> assertThat(unidad.paquete()).isEqualTo(BASE + ".cli"));
    }

    private record Unidad(Path archivo, CompilationUnit unidad) {

        String paquete() {
            return unidad.getPackageDeclaration().map(declaracion -> declaracion.getNameAsString()).orElse("");
        }

        boolean estaEn(String paquete) {
            return paquete().equals(paquete) || paquete().startsWith(paquete + ".");
        }

        boolean importa(String prefijo) {
            return unidad.getImports().stream().map(ImportDeclaration::getNameAsString)
                    .anyMatch(nombre -> nombre.equals(prefijo) || nombre.startsWith(prefijo + "."));
        }

        boolean importaDelServidorFueraDe(String... paquetes) {
            return unidad.getImports().stream().map(ImportDeclaration::getNameAsString)
                    .anyMatch(nombre -> nombre.startsWith(BASE + ".")
                            && Arrays.stream(paquetes).noneMatch(paquete -> nombre.startsWith(paquete + ".")));
        }

        List<String> importacionesDe(String prefijo) {
            return unidad.getImports().stream().map(ImportDeclaration::getNameAsString)
                    .filter(nombre -> nombre.startsWith(prefijo + ".")).toList();
        }

        /**
         * Cada uso del tipo en el código (fuera de los imports), como tipo o como expresión, con su
         * miembro si lo tiene: {@code Tipo.Miembro}, o solo {@code Tipo}.
         */
        List<String> usosDe(String tipo) {
            List<String> usos = new ArrayList<>();
            unidad.findAll(ClassOrInterfaceType.class, uso -> uso.getNameAsString().equals(tipo)).forEach(uso ->
                    usos.add(uso.getParentNode().filter(ClassOrInterfaceType.class::isInstance)
                            .map(padre -> ((ClassOrInterfaceType) padre).asString()).orElse(tipo)));
            unidad.findAll(NameExpr.class, nombre -> nombre.getNameAsString().equals(tipo)).forEach(nombre ->
                    usos.add(nombre.getParentNode().filter(FieldAccessExpr.class::isInstance)
                            .map(padre -> tipo + "." + ((FieldAccessExpr) padre).getNameAsString()).orElse(tipo)));
            return usos;
        }

        boolean usaEntradaOSalidaEstandar() {
            return unidad.findAll(FieldAccessExpr.class).stream().map(FieldAccessExpr::toString)
                    .anyMatch(acceso -> acceso.equals("System.out") || acceso.equals("System.in"));
        }

        @Override
        public String toString() {
            return archivo.toString();
        }
    }

    private static List<Unidad> unidadesDe(Path raiz) {
        JavaParser parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));
        try (Stream<Path> archivos = Files.walk(raiz)) {
            return archivos.filter(archivo -> archivo.toString().endsWith(".java"))
                    .map(archivo -> new Unidad(archivo, parsear(parser, archivo)))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static CompilationUnit parsear(JavaParser parser, Path archivo) {
        try {
            return parser.parse(archivo).getResult()
                    .orElseThrow(() -> new IllegalStateException("No parsea: " + archivo));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
