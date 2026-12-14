package com.github.fpetrola.ooprot.evasiones;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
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
 * Tramo 8b (plan, 8.6, test 6): los pasos de la corrida simulada de la Fase 6 que tocan accesores, rejugados desde su
 * bitácora con el servidor de hoy. Cada bitácora se rejuega entera hasta el paso (las anteriores pueden dar otro
 * resultado que en la corrida; lo que se fija es el del paso). La numeración es la de la transcripción; la bitácora
 * no tiene las consultas, así que su línea es otra.
 */
class RejuegoDeLaCorridaSimuladaTest {

    private static final Path CORRIDA = Path.of("lab/corridas/2026-12-12-R-01-R-04-simulada");
    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());

    private final JsonMapper json = JsonMapper.builder().build();
    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path raiz;

    /** R-01, paso 11 (línea 10): {@code items.stream().map(item -> item.toString()).toList()} es un getter (E-091). */
    @Test
    void r01Paso11ListarComoTextosEsUnGetter() throws IOException {
        Respuesta paso = rejugar("R-01", 10);

        assertThat(paso.campos()).containsEntry("status", "rejected").containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(paso.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
    }

    /**
     * R-01, paso 28 (línea 24): {@code cantidades.forEach((libro, cantidad) -> listado.add(libro + " x " + cantidad))}
     * vuelca un texto calculado, no el campo tal cual (P-29): sigue aplicándose; el portador lo ataca
     * {@code DATA_BAG/OUT_PARAMETER} (tramo 8c). Desde D-152 el {@code Libro.seTitula(String)} del paso 19 es
     * {@code PRIMITIVE_RECOGNITION} y sin ese {@code Libro} la {@code Canasta} no llega a existir: el rejuego cambia esa
     * comparación por un cálculo con el título para llegar al paso que se mira.
     */
    @Test
    void r01Paso28VolcarTextosCalculadosEnUnPortadorQuedaParaElTramo8c() throws IOException {
        Respuesta paso = rejugar("R-01", 24, Map.of(19, texto -> texto.replace("titulo.equalsIgnoreCase(buscado.strip())",
                "titulo.length() > buscado.strip().length()")));

        assertThat(paso.campos()).as(paso.campos().toString()).doesNotContainEntry("rule", "PRECONDITION_FAILED");
    }

    /**
     * R-04, paso 9 (línea 8): {@code ultimo = ultimo.siguiente(); return ultimo;} ya no es un getter (E-094); el leak de
     * identidad que llevaba (C5) lo rechaza otra regla, con su razón.
     */
    @Test
    void r04Paso9AbrirCarritoNoSeRechazaComoGetter() throws IOException {
        Respuesta paso = rejugar("R-04", 8);

        assertThat(paso.campos()).containsEntry("status", "rejected");
        assertThat(String.valueOf(paso.lista("violations"))).doesNotContain("ACCESSOR");
    }

    /**
     * R-04, paso 14 (línea 13): {@code carritos.keySet().stream().map(id -> id.siguiente()).toList()} es la colección
     * entera transformada (E-091): si el paso llega a aplicarse, lleva la señal {@code WHOLE_STATE_MAPPED}.
     */
    @Test
    void r04Paso14ListarIdsTransformadosDaLaSenalOSeRechazaPorOtraRegla() throws IOException {
        Respuesta paso = rejugar("R-04", 13);

        if ("applied".equals(paso.campos().get("status"))) {
            assertThat(String.valueOf(paso.campos().get("signals"))).contains("WHOLE_STATE_MAPPED");
        } else {
            assertThat(String.valueOf(paso.lista("violations"))).doesNotContain("ACCESSOR");
        }
    }

    private Respuesta rejugar(String recorrido, int linea) throws IOException {
        return rejugar(recorrido, linea, Map.of());
    }

    /** Rejuega con algunas líneas de la bitácora cambiadas (número de línea, desde 1). */
    private Respuesta rejugar(String recorrido, int linea, Map<Integer, java.util.function.UnaryOperator<String>> cambios)
            throws IOException {
        Path proyecto = Files.createTempDirectory(raiz, recorrido);
        Files.createDirectories(proyecto.resolve(Dominios.DIRECTORIO_DEL_DOMINIO));
        List<String> lineas = Files.readAllLines(CORRIDA.resolve(recorrido).resolve("audit.jsonl")).stream()
                .filter(texto -> !texto.isBlank()).toList();
        List<Respuesta> respuestas = new ArrayList<>();
        try (Workspace workspace = Workspace.at(proyecto)) {
            for (int numero = 1; numero <= linea; numero++) {
                String texto = cambios.getOrDefault(numero, java.util.function.UnaryOperator.identity())
                        .apply(lineas.get(numero - 1));
                JsonNode paso = json.readTree(texto);
                @SuppressWarnings("unchecked")
                Map<String, Object> argumentos = json.convertValue(paso.path("args"), Map.class);
                respuestas.add(Respuesta.de(catalogo.named(new OperationId(paso.path("op").asString())).orElseThrow()
                        .execute(workspace, new OperationRequest(argumentos))));
            }
        }
        return respuestas.getLast();
    }
}
