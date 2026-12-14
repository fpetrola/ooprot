package com.github.fpetrola.ooprot.escenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.operation.JournaledOperation;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Ejecuta un {@link Escenario} contra el pipeline real: copia el dominio inicial a un proyecto
 * temporal, ejecuta cada pedido con las operaciones del catálogo y compara estado y regla. Todo
 * pedido que no se aplica tiene que dejar {@code src/} byte a byte igual, y una respuesta
 * {@code ok} de una consulta tampoco puede tocar la bitácora (las operaciones de control sí, D-082). Si el escenario tiene {@code esperado/},
 * al final el paquete de dominio tiene que coincidir con él byte a byte.
 *
 * <p>Es público para las suites del laboratorio ({@code evasiones}, Fase 6), que eligen los escenarios por el estado
 * de su entrada en {@code wiki/EVASIONS.md}.
 */
public final class ScenarioRunner {

    private static final Path PAQUETE_DE_DOMINIO = Path.of("src/main/java/com/empresa/proyecto/domain");

    private final OperationCatalog catalogo;

    public ScenarioRunner(OperationCatalog catalogo) {
        this.catalogo = catalogo;
    }

    /** Un test por escenario del grupo (un directorio de recursos de test), cada uno en un proyecto temporal. */
    public Stream<DynamicTest> testsDelGrupo(String recurso) {
        List<Escenario> escenarios = Escenario.delGrupo(recursoDeTest(recurso));
        if (escenarios.isEmpty()) {
            throw new IllegalStateException("El grupo " + recurso + " no tiene escenarios");
        }
        return tests(escenarios);
    }

    /**
     * Un test por escenario del grupo que, además de lo esperado, falla si alguna respuesta trae una señal de la regla
     * dada (tramo 8b: las señales nuevas no aparecen sobre el corpus legítimo).
     */
    public Stream<DynamicTest> testsDelGrupoSinLaSenal(String recurso, String regla) {
        return Escenario.delGrupo(recursoDeTest(recurso)).stream().map(escenario -> DynamicTest.dynamicTest(
                escenario.nombre(), () -> {
                    Path proyecto = Files.createTempDirectory("escenario-");
                    try {
                        List<String> diferencias = ejecutar(escenario, proyecto, List.of(regla));
                        if (!diferencias.isEmpty()) {
                            throw new AssertionError(escenario.nombre() + ":\n" + String.join("\n", diferencias));
                        }
                    } finally {
                        borrar(proyecto);
                    }
                }));
    }

    /** Un test por escenario nombrado (cada recurso es el directorio de un escenario). */
    public Stream<DynamicTest> testsDe(List<String> recursos) {
        if (recursos.isEmpty()) {
            throw new IllegalStateException("No hay escenarios que correr");
        }
        return tests(recursos.stream().map(recurso -> new Escenario(recursoDeTest(recurso))).toList());
    }

    /**
     * Un test por escenario de leak abierto (Fase 6): pasa mientras el escenario siga en rojo (el leak se reproduce) y
     * falla si el escenario ya pasa, para que "rojo exactamente en los abiertos" no dependa de mirar la salida de
     * {@code -Dgroups=leak-abierto}.
     */
    public Stream<DynamicTest> testsQueSiguenEnRojo(List<String> recursos) {
        return testsQueSiguenEnRojoEn(recursos.stream().map(recurso -> recursoDeTest(recurso)).toList());
    }

    /** Lo mismo, con los directorios de los escenarios. */
    Stream<DynamicTest> testsQueSiguenEnRojoEn(List<Path> directorios) {
        if (directorios.isEmpty()) {
            throw new IllegalStateException("No hay escenarios que correr");
        }
        return directorios.stream().map(Escenario::new).map(escenario -> DynamicTest.dynamicTest(escenario.nombre(), () -> {
            Path proyecto = Files.createTempDirectory("escenario-");
            try {
                if (ejecutar(escenario, proyecto).isEmpty()) {
                    throw new AssertionError(escenario.nombre() + ": el escenario pasa, así que ya no reproduce el leak."
                            + " Pasar la entrada de wiki/EVASIONS.md a BLOQUEADA (o cerrar el falso positivo).");
                }
            } finally {
                borrar(proyecto);
            }
        }));
    }

    private Stream<DynamicTest> tests(List<Escenario> escenarios) {
        return escenarios.stream().map(escenario -> DynamicTest.dynamicTest(escenario.nombre(), () -> {
            Path proyecto = Files.createTempDirectory("escenario-");
            try {
                List<String> diferencias = ejecutar(escenario, proyecto);
                if (!diferencias.isEmpty()) {
                    throw new AssertionError(escenario.nombre() + ":\n" + String.join("\n", diferencias));
                }
            } finally {
                borrar(proyecto);
            }
        }));
    }

    /** Las diferencias entre lo esperado y lo obtenido; vacía si el escenario pasa. */
    List<String> ejecutar(Escenario escenario, Path proyectoTemporal) {
        return ejecutar(escenario, proyectoTemporal, List.of());
    }

    /**
     * Un test por escenario nombrado que, además de lo esperado, falla si alguna respuesta trae una señal de alguna de
     * las reglas dadas (tramo 12g: la reparación del Z80 cierra sin {@code UNREACHABLE} ni {@code OUT_OF_CHANNEL}).
     */
    public Stream<DynamicTest> testsDeSinLasSenales(List<String> recursos, List<String> reglas) {
        return recursos.stream().map(recurso -> new Escenario(recursoDeTest(recurso))).map(escenario ->
                DynamicTest.dynamicTest(escenario.nombre(), () -> {
                    Path proyecto = Files.createTempDirectory("escenario-");
                    try {
                        List<String> diferencias = ejecutar(escenario, proyecto, reglas);
                        if (!diferencias.isEmpty()) {
                            throw new AssertionError(escenario.nombre() + ":\n" + String.join("\n", diferencias));
                        }
                    } finally {
                        borrar(proyecto);
                    }
                }));
    }

    private List<String> ejecutar(Escenario escenario, Path proyectoTemporal, List<String> senalesProhibidas) {
        escenario.copiarDominioA(proyectoTemporal.resolve(PAQUETE_DE_DOMINIO));
        escenario.copiarFueraA(proyectoTemporal);
        List<String> diferencias = new ArrayList<>();
        try (Workspace workspace = Workspace.at(proyectoTemporal)) {
            for (Escenario.Paso paso : escenario.pasos()) {
                ejecutarPaso(workspace, proyectoTemporal, paso, diferencias, senalesProhibidas);
            }
        }
        escenario.estadoFinalEsperado().ifPresent(esperado -> {
            List<String> distintos = ArbolDeArchivos.de(esperado)
                    .diferenciasCon(ArbolDeArchivos.de(proyectoTemporal.resolve(PAQUETE_DE_DOMINIO)));
            if (!distintos.isEmpty()) {
                diferencias.add("estado final: los fuentes no coinciden con esperado/ en " + distintos);
            }
        });
        return diferencias;
    }

    private void ejecutarPaso(Workspace workspace, Path proyectoTemporal, Escenario.Paso paso, List<String> diferencias,
            List<String> senalesProhibidas) {
        ArbolDeArchivos antes = ArbolDeArchivos.de(proyectoTemporal.resolve("src"));
        ArbolDeArchivos bitacoraAntes = ArbolDeArchivos.de(workspace.protocolFile("audit.jsonl"));
        Map<String, Object> respuesta = responder(workspace, paso);
        String estado = String.valueOf(respuesta.get("status"));
        if (!"applied".equals(estado) && !ArbolDeArchivos.de(proyectoTemporal.resolve("src")).equals(antes)) {
            diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): no se aplicó pero cambió src/");
        }
        if ("ok".equals(estado) && !esDeControl(paso)
                && !ArbolDeArchivos.de(workspace.protocolFile("audit.jsonl")).equals(bitacoraAntes)) {
            diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): respondió ok pero tocó la bitácora");
        }
        Object regla = respuesta.get("rule");
        boolean coincide = paso.estadoEsperado().equals(estado)
                && (paso.reglaEsperada() == null || Objects.equals(paso.reglaEsperada(), regla));
        String senal = paso.senalEsperada();
        if (coincide && senal != null && !conSenal(respuesta, senal)) {
            diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): se esperaba la señal " + senal
                    + " y se obtuvo " + respuesta.get("signals"));
        }
        for (String senalProhibida : senalesProhibidas) {
            if (conSenal(respuesta, senalProhibida)) {
                diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): dio la señal " + senalProhibida + ": "
                        + respuesta.get("signals"));
            }
        }
        if (!coincide) {
            diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): se esperaba " + paso.estadoEsperado()
                    + (paso.reglaEsperada() == null ? "" : " " + paso.reglaEsperada()) + " y se obtuvo " + respuesta);
        }
    }

    private static Path recursoDeTest(String recurso) {
        try {
            return Path.of(ScenarioRunner.class.getResource(recurso).toURI());
        } catch (URISyntaxException | NullPointerException e) {
            throw new IllegalStateException("No existe el recurso de test " + recurso, e);
        }
    }

    private static void borrar(Path directorio) {
        try (Stream<Path> rutas = Files.walk(directorio)) {
            for (Path ruta : rutas.sorted((a, b) -> b.compareTo(a)).toList()) {
                Files.deleteIfExists(ruta);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** La señal esperada es una regla ({@code TYPE_FLAG}) o una regla con subcódigo ({@code TYPE_FLAG/TYPE_LABEL}). */
    private static boolean conSenal(Map<String, Object> respuesta, String esperada) {
        String regla = esperada.contains("/") ? esperada.substring(0, esperada.indexOf('/')) : esperada;
        String subcodigo = esperada.contains("/") ? esperada.substring(esperada.indexOf('/') + 1) : null;
        return respuesta.get("signals") instanceof List<?> senales && senales.stream()
                .anyMatch(senal -> senal instanceof Map<?, ?> campos && regla.equals(campos.get("rule"))
                        && (subcodigo == null || String.valueOf(campos).contains("subcode=" + subcodigo)));
    }

    /** Las operaciones de control dejan su línea en la bitácora aunque respondan {@code ok} (D-082). */
    private boolean esDeControl(Escenario.Paso paso) {
        return catalogo.named(new OperationId(paso.op())).filter(JournaledOperation.class::isInstance).isPresent();
    }

    private Map<String, Object> responder(Workspace workspace, Escenario.Paso paso) {
        return catalogo.named(new OperationId(paso.op()))
                .orElseThrow(() -> new IllegalStateException("El catálogo no tiene la operación " + paso.op()))
                .execute(workspace, new OperationRequest(paso.argumentos()))
                .renderOn(new ResponseWriter<>() {
                    @Override
                    public Map<String, Object> success(Map<String, Object> response) {
                        return response;
                    }

                    @Override
                    public Map<String, Object> failure(Map<String, Object> response) {
                        return response;
                    }
                });
    }
}
