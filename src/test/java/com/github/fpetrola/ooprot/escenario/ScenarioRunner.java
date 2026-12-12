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
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Ejecuta un {@link Escenario} contra el pipeline real: copia el dominio inicial a un proyecto
 * temporal, ejecuta cada pedido con las operaciones del catálogo y compara estado y regla. Todo
 * pedido que no se aplica tiene que dejar {@code src/} byte a byte igual, y una respuesta
 * {@code ok} (una consulta) tampoco puede tocar la bitácora. Si el escenario tiene {@code esperado/},
 * al final el paquete de dominio tiene que coincidir con él byte a byte.
 */
final class ScenarioRunner {

    private static final Path PAQUETE_DE_DOMINIO = Path.of("src/main/java/com/empresa/proyecto/domain");

    private final OperationCatalog catalogo;

    ScenarioRunner(OperationCatalog catalogo) {
        this.catalogo = catalogo;
    }

    /** Un test por escenario del grupo (un directorio de recursos de test), cada uno en un proyecto temporal. */
    Stream<DynamicTest> testsDelGrupo(String recurso) {
        List<Escenario> escenarios = Escenario.delGrupo(recursoDeTest(recurso));
        if (escenarios.isEmpty()) {
            throw new IllegalStateException("El grupo " + recurso + " no tiene escenarios");
        }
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
        escenario.copiarDominioA(proyectoTemporal.resolve(PAQUETE_DE_DOMINIO));
        List<String> diferencias = new ArrayList<>();
        try (Workspace workspace = Workspace.at(proyectoTemporal)) {
            for (Escenario.Paso paso : escenario.pasos()) {
                ejecutarPaso(workspace, proyectoTemporal, paso, diferencias);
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

    private void ejecutarPaso(Workspace workspace, Path proyectoTemporal, Escenario.Paso paso, List<String> diferencias) {
        ArbolDeArchivos antes = ArbolDeArchivos.de(proyectoTemporal.resolve("src"));
        ArbolDeArchivos bitacoraAntes = ArbolDeArchivos.de(workspace.protocolFile("audit.jsonl"));
        Map<String, Object> respuesta = responder(workspace, paso);
        String estado = String.valueOf(respuesta.get("status"));
        if (!"applied".equals(estado) && !ArbolDeArchivos.de(proyectoTemporal.resolve("src")).equals(antes)) {
            diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): no se aplicó pero cambió src/");
        }
        if ("ok".equals(estado) && !ArbolDeArchivos.de(workspace.protocolFile("audit.jsonl")).equals(bitacoraAntes)) {
            diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): respondió ok pero tocó la bitácora");
        }
        Object regla = respuesta.get("rule");
        boolean coincide = paso.estadoEsperado().equals(estado)
                && (paso.reglaEsperada() == null || Objects.equals(paso.reglaEsperada(), regla));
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
