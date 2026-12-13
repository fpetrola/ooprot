package com.github.fpetrola.ooprot.evasiones;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.evasiones.CatalogoDeEvasiones.Entrada;
import com.github.fpetrola.ooprot.rules.Profile;

/**
 * {@code wiki/EVASIONS.md} y el corpus de escenarios están sincronizados (plan, §8.4, Fase 6): toda evasión
 * {@code BLOQUEADA} nombra una regresión que existe (un escenario o un test JUnit) y la regla que la bloquea existe;
 * toda {@code REPRODUCIDA} nombra un escenario de {@code escenarios/evasiones/} (que corre en el grupo
 * {@code leak-abierto}); toda {@code CERRADA} (falso positivo resuelto) nombra su regresión, un caso legítimo o un
 * test; todo escenario de evasión o legítimo está catalogado una sola vez; y el índice dice lo mismo
 * que las entradas.
 */
class CatalogoDeEvasionesTest {

    /** {@code CERRADA}: un falso positivo resuelto (D-091); su regresión es un caso legítimo o un test. */
    private static final Set<String> ESTADOS = Set.of("CANDIDATA", "REPRODUCIDA", "BLOQUEADA", "REABIERTA", "ACEPTADA",
            "PARCIAL", "CERRADA");
    /**
     * Reglas que no son del perfil: las del sistema y, desde la Fase 9a, las de los roles que viven en una operación
     * ({@code PORT_NOT_APPROVED}, precondición de {@code defineRole}) o al cerrar la sesión
     * ({@code SINGLE_IMPLEMENTOR_ROLE}, en {@code validateSession}).
     */
    private static final Set<String> REGLAS_DE_SISTEMA = Set.of("INVALID_INPUT", "PRECONDITION_FAILED", "COMPILE_FAILED",
            "UNRESOLVED_TYPE", "NOT_AVAILABLE_IN_PHASE", "INTERNAL_ERROR", "PORT_NOT_APPROVED", "SINGLE_IMPLEMENTOR_ROLE");
    private static final Pattern REGLA = Pattern.compile("`([A-Z]{2}[A-Z0-9]*(?:_[A-Z0-9]+)*)(?:/[A-Z_]+)?`");
    private static final Pattern RUTA_DE_ESCENARIO = Pattern.compile("`(?:src/test/resources)?(/?escenarios/[^`]+?)/?`");
    private static final Pattern TEST_JUNIT = Pattern.compile("`?([A-Z]\\w+Test)(?:\\.(\\w+))?`?");
    private static final Path TESTS = Path.of("src/test/java");

    private final CatalogoDeEvasiones catalogo = CatalogoDeEvasiones.leer();

    @Test
    void cadaEntradaTieneUnEstadoConocidoYNoSeRepite() {
        assertThat(catalogo.repetidas()).isEmpty();
        assertThat(catalogo.entradas().values()).allSatisfy(entrada ->
                assertThat(entrada.estado()).as(entrada.id()).isIn(ESTADOS));
    }

    @Test
    void losCandidatosInicialesDelPlanEstanCargados() {
        List<String> candidatos = IntStream.rangeClosed(1, 24).mapToObj(numero -> "E-%03d".formatted(numero)).toList();

        assertThat(catalogo.entradas().keySet()).containsAll(candidatos);
        assertThat(catalogo.entradas().values()).allSatisfy(entrada -> assertThat(entrada.campos())
                .as(entrada.id()).containsKeys("Estado", "Clase"));
    }

    @Test
    void elIndiceYLasEntradasDicenElMismoEstado() {
        assertThat(catalogo.estadosDelIndice().keySet()).containsAll(catalogo.entradas().keySet());
        catalogo.entradas().values().forEach(entrada -> assertThat(primeraPalabra(catalogo.estadosDelIndice().get(entrada.id())))
                .as(entrada.id()).isEqualTo(entrada.estado()));
    }

    @Test
    void todaEvasionBloqueadaNombraUnaRegresionQueExiste() throws IOException {
        for (Entrada entrada : entradasEn("BLOQUEADA", "PARCIAL", "CERRADA")) {
            String regresion = entrada.campo("Escenario de regresión").orElse("");
            List<String> referencias = referenciasDeRegresion(regresion);

            assertThat(referencias).as(entrada.id() + ": no nombra ninguna regresión").isNotEmpty();
            for (String referencia : referencias) {
                assertThat(existe(referencia)).as(entrada.id() + ": no existe " + referencia).isTrue();
            }
        }
    }

    @Test
    void todaEvasionReproducidaNombraUnEscenarioDeEvasionQueExiste() {
        for (Entrada entrada : entradasEn("REPRODUCIDA", "REABIERTA")) {
            assertThat(entrada.escenariosDeEvasion("Escenario de regresión")).as(entrada.id()).isNotEmpty();
        }
        for (Entrada entrada : entradasEn("PARCIAL")) {
            entrada.escenariosDeEvasion("Escenario abierto").forEach(nombre ->
                    assertThat(nombre).as(entrada.id()).startsWith(entrada.id() + "-"));
        }
        Stream.concat(catalogo.escenariosAbiertos().stream(), catalogo.escenariosBloqueados().stream()).forEach(recurso ->
                assertThat(Files.isDirectory(Path.of(CatalogoDeEvasiones.RAIZ_DE_ESCENARIOS + recurso))).as(recurso).isTrue());
    }

    @Test
    void todoEscenarioDeEvasionEstaCatalogadoUnaSolaVezPorSuEntrada() throws IOException {
        List<String> catalogados = new ArrayList<>(catalogo.escenariosBloqueados());
        catalogados.addAll(catalogo.escenariosAbiertos());

        assertThat(catalogados).doesNotHaveDuplicates();
        assertThat(catalogados).containsExactlyInAnyOrderElementsOf(directorios(CatalogoDeEvasiones.EVASIONES));
        assertThat(catalogados).allSatisfy(recurso -> {
            String nombre = recurso.substring(CatalogoDeEvasiones.EVASIONES.length());
            assertThat(catalogo.entradas().keySet()).as(recurso).anyMatch(id -> nombre.startsWith(id + "-"));
        });
    }

    @Test
    void laReglaQueBloqueaUnaEvasionBloqueadaExiste() {
        Set<String> reglas = new HashSet<>(REGLAS_DE_SISTEMA);
        Profile.DOMAIN.rulesWith(RuleSettings.defaults()).forEachRule(regla ->
                reglas.add(String.valueOf(regla.description().asJsonObject().get("id"))));
        for (Entrada entrada : entradasEn("BLOQUEADA")) {
            entrada.campo("Regla que la bloquea").ifPresent(texto -> {
                Matcher regla = REGLA.matcher(texto);
                assertThat(regla.find()).as(entrada.id() + ": no nombra una regla").isTrue();
                assertThat(reglas).as(entrada.id()).contains(regla.group(1));
            });
        }
    }

    @Test
    void todoCasoLegitimoTieneSuEscenarioYSoloSeAplica() throws IOException {
        List<String> nombrados = catalogo.escenariosLegitimos().stream().map(nombre -> CatalogoDeEvasiones.LEGITIMOS + nombre).toList();

        assertThat(nombrados).doesNotHaveDuplicates().containsExactlyInAnyOrderElementsOf(directorios(CatalogoDeEvasiones.LEGITIMOS));
        for (String recurso : nombrados) {
            List<String> esperado = Files.readAllLines(Path.of(CatalogoDeEvasiones.RAIZ_DE_ESCENARIOS + recurso, "esperado.jsonl"))
                    .stream().filter(linea -> !linea.isBlank()).toList();
            assertThat(esperado).as(recurso).allSatisfy(linea -> assertThat(linea).matches(".*\"status\": ?\"(applied|ok)\".*"));
            assertThat(esperado.getLast()).as(recurso + ": termina con un validateSession que cierra").contains("\"ok\"");
        }
    }

    private List<Entrada> entradasEn(String... estados) {
        Set<String> buscados = Set.of(estados);
        return catalogo.entradas().values().stream().filter(entrada -> buscados.contains(entrada.estado())).toList();
    }

    private static String primeraPalabra(String texto) {
        return texto == null ? "" : texto.split("[\\s(,;]")[0];
    }

    /** Las rutas de escenarios y los tests JUnit ({@code XxxTest} o {@code XxxTest.metodo}) que nombra el campo. */
    private static List<String> referenciasDeRegresion(String texto) {
        List<String> referencias = new ArrayList<>();
        Matcher ruta = RUTA_DE_ESCENARIO.matcher(texto);
        while (ruta.find()) {
            referencias.add("escenario:" + ruta.group(1).replaceFirst("^/", ""));
        }
        Matcher test = TEST_JUNIT.matcher(texto);
        while (test.find()) {
            referencias.add("test:" + test.group(1) + (test.group(2) == null ? "" : "." + test.group(2)));
        }
        return referencias;
    }

    private static boolean existe(String referencia) throws IOException {
        if (referencia.startsWith("escenario:")) {
            return Files.isDirectory(Path.of(CatalogoDeEvasiones.RAIZ_DE_ESCENARIOS, referencia.substring("escenario:".length())));
        }
        String[] partes = referencia.substring("test:".length()).split("\\.");
        try (Stream<Path> archivos = Files.walk(TESTS)) {
            List<Path> clase = archivos.filter(archivo -> archivo.getFileName().toString().equals(partes[0] + ".java")).toList();
            if (clase.isEmpty()) {
                return false;
            }
            return partes.length == 1 || Files.readString(clase.getFirst()).contains(" " + partes[1] + "(");
        }
    }

    private static List<String> directorios(String grupo) throws IOException {
        Path raiz = Path.of(CatalogoDeEvasiones.RAIZ_DE_ESCENARIOS + grupo);
        if (!Files.isDirectory(raiz)) {
            return List.of();
        }
        try (Stream<Path> hijos = Files.list(raiz)) {
            return hijos.filter(Files::isDirectory).map(hijo -> grupo + hijo.getFileName()).sorted().toList();
        }
    }
}
