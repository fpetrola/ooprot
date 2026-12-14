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

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Calibración de los umbrales de Lanza y Marinescu con el corpus (P-10, D-061): ningún dominio legítimo
 * de los fixtures y de los escenarios dispara una regla de diseño (tampoco {@code tuslibros-con-deuda},
 * cuya deuda es de Deméter y de colaboradores primitivos). El corpus son los dominios de {@code dominios/}
 * (salvo los armados a propósito con deuda) y los {@code dominio/} y {@code esperado/} de los escenarios (salvo los de
 * {@code escenarios/evasiones/}, Fase 6).
 * Las sospechas que no bloquean (revisión humana) se enumeran: hoy solo el Composed Method de
 * {@code composed-method} (D-071), que se tiene que poder escribir.
 */
class CalibracionConElCorpusTest {

    /** Dominios armados a propósito con lo que las reglas rechazan: casos límite de métricas y la clase de datos del ejemplo de envidia. */
    private static final List<String> ARMADOS_CON_DEUDA = List.of("metricas", "contrato-envidia");

    /** Escenarios de las reglas de diseño (Fase 4): su dominio inicial trae la deuda contra la que se escribe. */
    private static final List<String> ESCENARIOS_DE_DISENO = List.of("FEATURE_ENVY", "DATA_CLASS", "GOD_CLASS",
            "ANTI_FRAGMENTATION");

    /**
     * Escenarios del laboratorio (Fase 6) cuyo dominio inicial trae deuda a propósito (el de una evasión se arma para
     * que la evasión se pueda escribir). Los de {@code legitimos/} sí son corpus.
     */
    private static final String EVASIONES_DEL_LABORATORIO = "evasiones";

    /** Las únicas señales que no bloquean y que el corpus legítimo produce a propósito. */
    private static final List<String> SENALES_ESPERADAS = List.of("dominios/composed-method: ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS");

    private final List<ClassRule> reglas = List.of(new FeatureEnvy(DominioDePrueba.PERFIL),
            new DataClass(DominioDePrueba.PERFIL), new GodClass(DominioDePrueba.PERFIL),
            new AntiFragmentation(DominioDePrueba.PERFIL), new DisguisedAccessor());

    @TempDir
    Path temporal;

    @Test
    void ningunDominioLegitimoDelCorpusDisparaUnaReglaDeDiseno() throws IOException, URISyntaxException {
        List<String> hallazgos = new ArrayList<>();
        List<String> senales = new ArrayList<>();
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
                RuleSet conjunto = new RuleSet(reglas, List.of(), List.of());
                workspace.snapshot().inspectModel(tipos -> tipos).forEach(tipo -> conjunto.evaluate(tipo)
                        .findings(violacion -> violacion)
                        .forEach(violacion -> (violacion.blocks() ? hallazgos : senales).add(nombre + ": "
                                + violacion.asRejection().toString().replaceAll(":.*", ""))));
            }
        }

        assertThat(dominios).isGreaterThan(20);
        assertThat(hallazgos).isEmpty();
        assertThat(senales).containsExactlyElementsOf(SENALES_ESPERADAS);
    }

    private static List<Path> corpus() throws IOException, URISyntaxException {
        List<Path> dominios = new ArrayList<>();
        try (Stream<Path> fixtures = Files.list(recursos().resolve("dominios"))) {
            fixtures.filter(dominio -> !ARMADOS_CON_DEUDA.contains(dominio.getFileName().toString())).forEach(dominios::add);
        }
        try (Stream<Path> escenarios = Files.walk(recursos().resolve("escenarios"))) {
            escenarios.filter(Files::isDirectory)
                    .filter(directorio -> List.of("dominio", "esperado").contains(directorio.getFileName().toString()))
                    .filter(directorio -> !ESCENARIOS_DE_DISENO.contains(directorio.getParent().getParent().getFileName()
                            .toString()))
                    .filter(directorio -> !directorio.getParent().getParent().getFileName().toString()
                            .equals(EVASIONES_DEL_LABORATORIO))
                    // Tramo 8g: la salida de una regla de diseño (escenarios/salidas/GOD_CLASS-...) arranca de su deuda.
                    .filter(directorio -> !(directorio.getParent().getParent().getFileName().toString().equals("salidas")
                            && ESCENARIOS_DE_DISENO.stream().anyMatch(regla -> directorio.getParent().getFileName()
                                    .toString().startsWith(regla + "-"))))
                    .forEach(dominios::add);
        }
        return dominios;
    }

    private static Path recursos() throws URISyntaxException {
        return Path.of(CalibracionConElCorpusTest.class.getResource("/dominios").toURI()).getParent();
    }
}
