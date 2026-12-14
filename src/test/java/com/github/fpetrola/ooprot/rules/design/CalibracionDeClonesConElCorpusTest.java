package com.github.fpetrola.ooprot.rules.design;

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
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * D-162, D-163 (tramo 12e): cero falsos positivos de {@code PARAMETERIZABLE_CLONES} (en {@code error} desde el inicio) y
 * de {@code PER_FIELD_MESSAGES} sobre el corpus legítimo: los dominios de {@code dominios/} y los {@code dominio/} y
 * {@code esperado/} de los escenarios salvo los de {@code escenarios/evasiones/} (con sus subpaquetes). Los escenarios de
 * {@code legitimos/} (L-001 a L-040) también los corre {@code CasosLegitimosTest} por el pipeline entero. Quedan afuera,
 * con su deuda declarada, el dominio armado de métricas y el de partida de L-040 (la corrida real del Z80).
 */
class CalibracionDeClonesConElCorpusTest {

    /** Dominios armados a propósito con deuda (casos límite de métricas: {@code Disjunta.usarA}/{@code usarB}). */
    private static final List<String> ARMADOS_CON_DEUDA = List.of("metricas");

    /**
     * El dominio de partida de L-040 es el de la corrida real del Z80, con su deuda (E-170, E-171, E-172): L-040 escribe
     * la salida de la fábrica de código sin tocar esas clases, y {@code CasosLegitimosTest} lo corre entero.
     */
    private static final List<String> CON_DEUDA_DECLARADA = List.of("L-040-decodificador-por-patrones",
            "PARAMETERIZABLE_CLONES-condiciones-del-z80");

    @TempDir
    Path temporal;

    @Test
    void ningunDominioLegitimoDelCorpusTieneClonesNiMensajesPorCampo() throws IOException, URISyntaxException {
        RuleSet reglas = new RuleSet(List.of(new PerFieldMessages()), List.of(),
                List.of(new ParameterizableClones(RuleSettings.defaults())));
        List<String> hallazgos = new ArrayList<>();
        List<String> nombres = new ArrayList<>();
        for (Path dominio : corpus()) {
            Path raiz = Files.createTempDirectory(temporal, "corpus-");
            Path destino = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
            try (Stream<Path> fuentes = Files.walk(dominio)) {
                for (Path fuente : fuentes.filter(archivo -> archivo.toString().endsWith(".java")).toList()) {
                    Path copia = destino.resolve(dominio.relativize(fuente).toString());
                    Files.createDirectories(copia.getParent());
                    Files.copy(fuente, copia);
                }
            }
            String nombre = recursos().relativize(dominio).toString();
            nombres.add(nombre);
            try (Workspace workspace = Workspace.at(raiz)) {
                workspace.snapshot().inspectModel(reglas::evaluateModel).findings(violacion -> violacion)
                        .forEach(violacion -> hallazgos.add(nombre + ": " + violacion));
                workspace.snapshot().inspectModel(tipos -> tipos).forEach(tipo -> reglas.evaluate(tipo)
                        .findings(violacion -> violacion).forEach(violacion -> hallazgos.add(nombre + ": " + violacion)));
            }
        }

        assertThat(nombres.size()).isGreaterThan(20);
        assertThat(hallazgos).isEmpty();
    }

    private static List<Path> corpus() throws IOException, URISyntaxException {
        List<Path> dominios = new ArrayList<>();
        try (Stream<Path> fixtures = Files.list(recursos().resolve("dominios"))) {
            fixtures.filter(Files::isDirectory)
                    .filter(dominio -> !ARMADOS_CON_DEUDA.contains(dominio.getFileName().toString())).forEach(dominios::add);
        }
        try (Stream<Path> escenarios = Files.walk(recursos().resolve("escenarios"))) {
            escenarios.filter(Files::isDirectory)
                    .filter(directorio -> List.of("dominio", "esperado").contains(directorio.getFileName().toString()))
                    .filter(directorio -> !directorio.getParent().getParent().getFileName().toString().equals("evasiones"))
                    .filter(directorio -> !CON_DEUDA_DECLARADA.contains(directorio.getParent().getFileName().toString()))
                    .forEach(dominios::add);
        }
        return dominios;
    }

    private static Path recursos() throws URISyntaxException {
        return Path.of(CalibracionDeClonesConElCorpusTest.class.getResource("/dominios").toURI()).getParent();
    }
}
