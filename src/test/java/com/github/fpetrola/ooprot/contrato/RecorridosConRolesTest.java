package com.github.fpetrola.ooprot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test de contrato de la Fase 9a: los dos recorridos que la primera corrida real no pudo hacer (fricción F1, E-095)
 * se hacen con las operaciones del catálogo de producción, sin el refactoring automático, y el código que queda es el
 * patrón esperado. El patrón State de envíos (L-017) y el polimorfismo simple de R-06 (L-018) corren desde sus
 * escenarios legítimos y se mira el fuente generado.
 */
class RecorridosConRolesTest {

    private static final Path LEGITIMOS = Path.of("src/test/resources/escenarios/legitimos");
    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());

    private final JsonMapper json = JsonMapper.builder().build();
    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void dominioVacio() throws IOException {
        Files.createDirectories(dominio());
        workspace = Workspace.at(raiz);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void elPatronStateDeEnviosSeEscribeConRolesYCierraLaSesion() throws IOException {
        List<Map<String, Object>> respuestas = recorrer("L-017-envio-con-patron-state");

        assertThat(respuestas.getLast()).containsEntry("op", "validateSession").containsEntry("status", "ok");
        assertThat(fuente("EstadoEnvio")).contains("public interface EstadoEnvio", "EstadoEnvio siguiente();",
                "Dinero penalidadPorCancelar(Dinero costo);");
        for (String estado : List.of("Asignado", "Retirado", "EnCamino", "Entregado")) {
            assertThat(fuente(estado)).as(estado).contains("implements EstadoEnvio", "@Override",
                    "public EstadoEnvio siguiente()");
        }
        assertThat(fuente("Asignado")).contains("return new Retirado();");
        assertThat(fuente("Entregado")).contains("throw new IllegalStateException");
        String envio = fuente("Envio");
        assertThat(envio).containsPattern("private EstadoEnvio estado = new Asignado\\(\\);")
                .doesNotContain("final EstadoEnvio estado")
                .contains("estado = estado.siguiente();")
                .doesNotContain("instanceof", "switch");
    }

    @Test
    void losMediosDePagoDeR06SonPolimorficosYElClienteQuedaGeneralizado() throws IOException {
        List<Map<String, Object>> respuestas = recorrer("L-018-medios-de-pago-polimorficos");

        assertThat(respuestas.getLast()).containsEntry("op", "validateSession").containsEntry("status", "ok");
        for (String medio : List.of("Tarjeta", "ValeDeRegalo", "SaldoAFavor")) {
            assertThat(fuente(medio)).as(medio).contains("implements MedioDePago", "@Override",
                    "public boolean admite(Dinero importe)", "public void pagar(Dinero importe)");
        }
        assertThat(fuente("Cliente")).contains("MedioDePago medioPreferido").doesNotContain("Tarjeta");
    }

    /** Ejecuta cada paso del escenario con el catálogo de producción; cada uno tiene que aplicarse (o cerrar). */
    private List<Map<String, Object>> recorrer(String escenario) throws IOException {
        List<Map<String, Object>> respuestas = new java.util.ArrayList<>();
        for (String linea : Files.readAllLines(LEGITIMOS.resolve(escenario).resolve("operaciones.jsonl"))) {
            if (linea.isBlank()) {
                continue;
            }
            JsonNode paso = json.readTree(linea);
            @SuppressWarnings("unchecked")
            Map<String, Object> argumentos = json.convertValue(paso.path("args"), Map.class);
            String operacion = paso.path("op").asString();
            Respuesta respuesta = Respuesta.de(catalogo.named(new OperationId(operacion)).orElseThrow()
                    .execute(workspace, new OperationRequest(argumentos)));
            assertThat(respuesta.exito()).as(operacion + ": " + respuesta.campos()).isTrue();
            respuestas.add(respuesta.campos());
        }
        return respuestas;
    }

    private Path dominio() {
        return raiz.resolve("src/main/java/com/empresa/proyecto/domain");
    }

    private String fuente(String clase) throws IOException {
        return Files.readString(dominio().resolve(clase + ".java"));
    }
}
