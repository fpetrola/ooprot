package com.github.fpetrola.ooprot.escenario;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Ejecuta un {@link Escenario} contra el pipeline real: copia el dominio inicial a un proyecto
 * temporal, ejecuta cada pedido con las operaciones del catálogo y compara estado y regla. Todo
 * pedido que no se aplica tiene que dejar {@code src/} byte a byte igual.
 */
final class ScenarioRunner {

    private static final Path PAQUETE_DE_DOMINIO = Path.of("src/main/java/com/empresa/proyecto/domain");

    private final OperationCatalog catalogo;

    ScenarioRunner(OperationCatalog catalogo) {
        this.catalogo = catalogo;
    }

    /** Las diferencias entre lo esperado y lo obtenido; vacía si el escenario pasa. */
    List<String> ejecutar(Escenario escenario, Path proyectoTemporal) {
        escenario.copiarDominioA(proyectoTemporal.resolve(PAQUETE_DE_DOMINIO));
        Workspace workspace = Workspace.at(proyectoTemporal);
        List<String> diferencias = new ArrayList<>();
        for (Escenario.Paso paso : escenario.pasos()) {
            ArbolDeArchivos antes = ArbolDeArchivos.de(proyectoTemporal.resolve("src"));
            Map<String, Object> respuesta = responder(workspace, paso);
            String estado = String.valueOf(respuesta.get("status"));
            if (!"applied".equals(estado) && !ArbolDeArchivos.de(proyectoTemporal.resolve("src")).equals(antes)) {
                diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): no se aplicó pero cambió src/");
            }
            Object regla = respuesta.get("rule");
            boolean coincide = paso.estadoEsperado().equals(estado)
                    && (paso.reglaEsperada() == null || Objects.equals(paso.reglaEsperada(), regla));
            if (!coincide) {
                diferencias.add("paso " + paso.numero() + " (" + paso.op() + "): se esperaba " + paso.estadoEsperado()
                        + (paso.reglaEsperada() == null ? "" : " " + paso.reglaEsperada()) + " y se obtuvo " + respuesta);
            }
        }
        return diferencias;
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
