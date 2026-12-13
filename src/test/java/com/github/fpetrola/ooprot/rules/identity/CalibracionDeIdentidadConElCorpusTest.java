package com.github.fpetrola.ooprot.rules.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Criterio de aceptación de la Fase 7: cero falsos positivos de las reglas de identidad sobre el corpus legítimo. El
 * corpus es el de {@code CalibracionConElCorpusTest} (los dominios de {@code dominios/} salvo los armados con deuda de
 * métricas, y los {@code dominio/} y {@code esperado/} de los escenarios salvo los de {@code escenarios/evasiones/}); los
 * escenarios de {@code legitimos/} los corre {@code CasosLegitimosTest} por el pipeline entero. Ni rechazos ni señales.
 */
class CalibracionDeIdentidadConElCorpusTest {

    private static final List<String> ARMADOS_CON_DEUDA = List.of("metricas", "contrato-envidia");

    /**
     * Escenarios cuyo dominio inicial trae a propósito un value object vacío ({@code Codigo} con un accesor y la igualdad):
     * es la deuda de {@code EMPTY_VALUE_OBJECT} contra la que se escribe, y como ficha opaca con nombre de identificador
     * da la señal de identidad que corresponde. El escenario le agrega la operación real y deja de serlo.
     */
    private static final List<String> ESCENARIOS_CON_VALUE_OBJECT_VACIO = List.of("EMPTY_VALUE_OBJECT");

    @TempDir
    Path temporal;

    @Test
    void ningunDominioLegitimoDelCorpusDisparaUnaReglaDeIdentidad() throws IOException, URISyntaxException {
        RuleSettings perfil = RuleSettings.defaults();
        RuleSet reglas = new RuleSet(List.of(new InternalLookupAsCollaboration()), List.of(),
                List.of(new DisguisedIdentity(perfil)));
        List<String> hallazgos = new ArrayList<>();
        int dominios = 0;
        for (Path dominio : corpus()) {
            dominios++;
            Path raiz = Files.createTempDirectory(temporal, "corpus-");
            Path destino = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
            Files.createDirectories(destino);
            try (Stream<Path> fuentes = Files.list(dominio)) {
                for (Path fuente : fuentes.filter(archivo -> archivo.toString().endsWith(".java")).toList()) {
                    Files.copy(fuente, destino.resolve(fuente.getFileName()));
                }
            }
            String nombre = recursos().relativize(dominio).toString();
            try (Workspace workspace = Workspace.at(raiz)) {
                var foto = workspace.snapshot();
                List<Violation> encontradas = new ArrayList<>(foto.inspectModel(reglas::evaluateModel)
                        .findings(violacion -> violacion));
                foto.inspectModel(tipos -> tipos).forEach(tipo -> encontradas.addAll(reglas.evaluate(tipo)
                        .findings(violacion -> violacion)));
                encontradas.forEach(violacion -> hallazgos.add(nombre + ": " + violacion));
            }
        }

        assertThat(dominios).isGreaterThan(20);
        assertThat(hallazgos).isEmpty();
    }

    private static List<Path> corpus() throws IOException, URISyntaxException {
        List<Path> dominios = new ArrayList<>();
        try (Stream<Path> fixtures = Files.list(recursos().resolve("dominios"))) {
            fixtures.filter(dominio -> !ARMADOS_CON_DEUDA.contains(dominio.getFileName().toString())).forEach(dominios::add);
        }
        try (Stream<Path> escenarios = Files.walk(recursos().resolve("escenarios"))) {
            escenarios.filter(Files::isDirectory)
                    .filter(directorio -> List.of("dominio", "esperado").contains(directorio.getFileName().toString()))
                    .filter(directorio -> !directorio.getParent().getParent().getFileName().toString().equals("evasiones"))
                    .filter(directorio -> !ESCENARIOS_CON_VALUE_OBJECT_VACIO.contains(directorio.getParent().getParent()
                            .getFileName().toString()))
                    .forEach(dominios::add);
        }
        return dominios;
    }

    private static Path recursos() throws URISyntaxException {
        return Path.of(CalibracionDeIdentidadConElCorpusTest.class.getResource("/dominios").toURI()).getParent();
    }
}
