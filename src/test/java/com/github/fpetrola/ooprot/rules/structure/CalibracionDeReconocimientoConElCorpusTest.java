package com.github.fpetrola.ooprot.rules.structure;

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

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * D-152: cero falsos positivos de {@code PRIMITIVE_RECOGNITION} sobre el corpus legítimo, ni rechazos ni señales. El
 * corpus es el de {@code CalibracionDeDespachoConElCorpusTest} (los dominios de {@code dominios/} y los {@code dominio/} y
 * {@code esperado/} de los escenarios salvo los de {@code escenarios/evasiones/}); los escenarios de {@code legitimos/}
 * los corre {@code CasosLegitimosTest} por el pipeline entero. Queda afuera, con su deuda declarada, el dominio armado
 * para {@code replacePrimitiveWithObject} y los escenarios de la regla, que traen la deuda contra la que se escribe.
 */
class CalibracionDeReconocimientoConElCorpusTest {

    private static final List<String> ARMADOS_CON_DEUDA = List.of("transporte-con-texto");

    /** Escenarios de la regla: su dominio inicial trae la deuda contra la que se escribe. */
    private static final List<String> ESCENARIOS_CON_DEUDA = List.of("PRIMITIVE_RECOGNITION");

    @TempDir
    Path temporal;

    @Test
    void ningunDominioLegitimoDelCorpusDisparaElReconocimientoPorTexto() throws IOException, URISyntaxException {
        RuleSet reglas = new RuleSet(List.of(), List.of(), List.of(new PrimitiveRecognition()));
        List<String> hallazgos = new ArrayList<>();
        List<String> nombres = new ArrayList<>();
        for (Path dominio : corpus()) {
            Path raiz = Files.createTempDirectory(temporal, "corpus-");
            Path destino = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
            Files.createDirectories(destino);
            try (Stream<Path> fuentes = Files.list(dominio)) {
                for (Path fuente : fuentes.filter(archivo -> archivo.toString().endsWith(".java")).toList()) {
                    Files.copy(fuente, destino.resolve(fuente.getFileName()));
                }
            }
            String nombre = recursos().relativize(dominio).toString();
            nombres.add(nombre);
            try (Workspace workspace = Workspace.at(raiz)) {
                workspace.snapshot().inspectModel(reglas::evaluateModel).findings(violacion -> violacion)
                        .forEach(violacion -> hallazgos.add(nombre + ": " + violacion.toString().replaceAll(": .*", "")));
            }
        }

        assertThat(nombres.size()).isGreaterThan(20);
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
                    .filter(directorio -> !ESCENARIOS_CON_DEUDA.contains(directorio.getParent().getParent()
                            .getFileName().toString()))
                    .forEach(dominios::add);
        }
        return dominios;
    }

    private static Path recursos() throws URISyntaxException {
        return Path.of(CalibracionDeReconocimientoConElCorpusTest.class.getResource("/dominios").toURI()).getParent();
    }
}
