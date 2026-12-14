package com.github.fpetrola.ooprot.rules.body;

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
 * Criterio de aceptación del tramo 8a: cero falsos positivos de {@code TYPE_DISPATCH} sobre el corpus legítimo, ni
 * rechazos ni señales. El corpus es el de {@code CalibracionDeIdentidadConElCorpusTest} (los dominios de
 * {@code dominios/} salvo los armados con deuda, y los {@code dominio/} y {@code esperado/} de los escenarios salvo los de
 * {@code escenarios/evasiones/}); los escenarios de {@code legitimos/} los corre {@code CasosLegitimosTest} por el
 * pipeline entero. Quedan afuera, con su deuda declarada, los dominios armados con un código de tipo o un condicional por
 * tipo para que un refactoring lo salde.
 */
class CalibracionDeDespachoConElCorpusTest {

    private static final List<String> ARMADOS_CON_DEUDA = List.of("metricas", "contrato-envidia");

    /**
     * Los hallazgos esperados: la deuda armada a propósito en {@code tramites-codigo-de-tipo}, el dominio sobre el que
     * se prueba {@code replaceTypeCodeWithState} (el código de tipo {@code Fase} y la cadena de {@code Tramite} sobre sus
     * constantes, que el refactoring salda).
     */
    private static final List<String> DEUDA_ARMADA = List.of(
            "dominios/tramites-codigo-de-tipo: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Fase#recargoPara/1 (señal)",
            "dominios/tramites-codigo-de-tipo: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Tramite#costoDeReabrir/1");

    /**
     * Los casos legítimos de la revisión del tramo 8a (L-025 a L-034, D-142 y D-143): cero rechazos; los que comparan un
     * enum ajeno al dominio, un carácter o el texto de una fábrica del propio tipo quedan como señal.
     */
    private static final List<String> LEGITIMOS_DE_LA_REVISION = List.of("L-025", "L-026", "L-027", "L-028", "L-029",
            "L-030", "L-031", "L-032", "L-033", "L-034");
    private static final List<String> SENALES_LEGITIMAS = List.of(
            "escenarios/legitimos/L-027-switch-de-dia-de-la-semana-con-tres-tarifas/esperado: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Teatro#precioPara/1 (señal)",
            "escenarios/legitimos/L-028-dia-de-la-semana-con-miercoles-y-fin-de-semana/esperado: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Museo#precioPara/1 (señal)",
            "escenarios/legitimos/L-029-dias-de-cada-mes/esperado: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Calendario#alquilerDe/1 (señal)",
            "escenarios/legitimos/L-030-moneda-desde-su-simbolo/esperado: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Moneda#desde/1 (señal)",
            "escenarios/legitimos/L-031-isbn-con-guiones-y-x/esperado: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Isbn#verificador/0 (señal)",
            "escenarios/legitimos/L-032-signo-de-un-importe-en-texto/esperado: TYPE_DISPATCH/DISCRIMINATOR_CHAIN en com.empresa.proyecto.domain.Importe#signo/0 (señal)");

    /** Escenarios de la regla: su dominio inicial trae la deuda contra la que se escribe. */
    private static final List<String> ESCENARIOS_CON_DEUDA = List.of("TYPE_DISPATCH");

    @TempDir
    Path temporal;

    @Test
    void ningunDominioLegitimoDelCorpusDisparaTypeDispatch() throws IOException, URISyntaxException {
        RuleSet reglas = new RuleSet(List.of(new TypeDispatch()), List.of(), List.of());
        List<String> hallazgos = new ArrayList<>();
        int dominios = 0;
        List<String> nombres = new ArrayList<>();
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
            nombres.add(nombre);
            try (Workspace workspace = Workspace.at(raiz)) {
                var foto = workspace.snapshot();
                List<Violation> encontradas = new ArrayList<>();
                foto.inspectModel(tipos -> tipos).forEach(tipo -> encontradas.addAll(reglas.evaluate(tipo)
                        .findings(violacion -> violacion)));
                encontradas.forEach(violacion -> hallazgos.add(nombre + ": " + violacion.toString().replaceAll(": .*", "")
                        + (violacion.blocks() ? "" : " (señal)")));
            }
        }

        assertThat(dominios).isGreaterThan(20);
        List<String> esperados = new ArrayList<>(DEUDA_ARMADA);
        esperados.addAll(SENALES_LEGITIMAS);
        assertThat(hallazgos).containsExactlyInAnyOrderElementsOf(esperados);
        LEGITIMOS_DE_LA_REVISION.forEach(legitimo -> assertThat(nombres).anyMatch(nombre -> nombre.contains(legitimo)));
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
        return Path.of(CalibracionDeDespachoConElCorpusTest.class.getResource("/dominios").toURI()).getParent();
    }
}
