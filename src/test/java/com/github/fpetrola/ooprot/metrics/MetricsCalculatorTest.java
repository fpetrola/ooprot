package com.github.fpetrola.ooprot.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Métricas sobre el dominio de fixture {@code dominios/metricas}: cada clase documenta en su Javadoc
 * los valores calculados a mano según las definiciones de DECISIONS D-036.
 */
class MetricsCalculatorTest {

    private static final String DOMINIO = "com.empresa.proyecto.domain.";

    @TempDir
    static Path raiz;

    private static DomainSnapshot foto;

    private final MetricsCalculator calculadora = new MetricsCalculator();

    @BeforeAll
    static void dominioDeMetricas() {
        try (Workspace workspace = Workspace.at(new Dominios(raiz).con("metricas"))) {
            foto = workspace.snapshot();
        }
    }

    // --- WMC ---

    @Test
    void wmcEsCeroSinOperaciones() {
        assertThat(deClase("Vacia")).containsEntry("wmc", 0);
    }

    @Test
    void wmcSumaLaComplejidadCiclomaticaContandoLambdasTernariosYPrivados() {
        assertThat(deClase("Complejidad")).containsEntry("wmc", 23);
        assertThat(metodo("Complejidad", "signo/0")).containsEntry("cyclo", 3);
        assertThat(metodo("Complejidad", "esPar/0")).containsEntry("cyclo", 3);
        assertThat(metodo("Complejidad", "sumarHasta/0")).containsEntry("cyclo", 4);
        assertThat(metodo("Complejidad", "nombre/0")).containsEntry("cyclo", 4);
        assertThat(metodo("Complejidad", "intentar/0")).containsEntry("cyclo", 3);
        assertThat(metodo("Complejidad", "bucles/0")).containsEntry("cyclo", 4);
        assertThat(metodo("Complejidad", "conClaseLocal/0")).containsEntry("cyclo", 1);
    }

    @Test
    void wmcDeUnaInterfazSinCuerposEsCero() {
        assertThat(deClase("Medio")).containsEntry("wmc", 0);
    }

    // --- TCC ---

    @Test
    void tccEsCeroSiNingunParDeMetodosComparteAtributos() {
        assertThat(ratio(deClase("Disjunta"), "tcc")).isEqualTo(0.0);
    }

    @Test
    void tccIntermedioIgnoraVariablesLocalesQueTapanUnAtributo() {
        assertThat(ratio(deClase("Tercio"), "tcc")).isCloseTo(1.0 / 3, within(1e-9));
    }

    @Test
    void tccEsUnoSiTodosLosParesEstanConectadosTambienAtravesDeUnPrivado() {
        assertThat(ratio(deClase("Cohesiva"), "tcc")).isEqualTo(1.0);
    }

    @Test
    void tccNoAplicaConMenosDeDosMetodosVisibles() {
        assertThat(deClase("SoloUno")).containsEntry("tcc", null);
        assertThat(deClase("Vacia")).containsEntry("tcc", null);
        assertThat(deClase("Medio")).containsEntry("tcc", null);
    }

    // --- WOC ---

    @Test
    void wocEsCeroSiTodosLosMiembrosPublicosSonAccesoresOCampos() {
        assertThat(ratio(deClase("Bolsa"), "woc")).isEqualTo(0.0);
    }

    @Test
    void wocIntermedio() {
        assertThat(ratio(deClase("Mixta"), "woc")).isCloseTo(1.0 / 3, within(1e-9));
    }

    @Test
    void wocEsUnoSiTodosLosMiembrosPublicosSonFuncionales() {
        assertThat(ratio(deClase("Funcional"), "woc")).isEqualTo(1.0);
        assertThat(ratio(deClase("Medio"), "woc")).isEqualTo(1.0);
    }

    @Test
    void wocNoAplicaSinMiembrosPublicos() {
        assertThat(deClase("Cerrada")).containsEntry("woc", null);
        assertThat(deClase("Vacia")).containsEntry("woc", null);
    }

    // --- ATFD, LAA y FDP ---

    @Test
    void atfdDeLaClaseCuentaLosAtributosAjenosDistintos() {
        assertThat(deClase("Envidioso")).containsEntry("atfd", 3);
        assertThat(deClase("Vacia")).containsEntry("atfd", 0);
    }

    @Test
    void sinAccesosLaaNoAplicaYAtfdYFdpSonCero() {
        assertThat(metodo("Envidioso", "nada/0")).containsEntry("atfd", 0).containsEntry("fdp", 0).containsEntry("laa", null);
        assertThat(metodo("Envidioso", "conJdk/0")).containsEntry("atfd", 0).containsEntry("fdp", 0).containsEntry("laa", null);
    }

    @Test
    void soloDatosPropiosEsLaaUno() {
        assertThat(metodo("Envidioso", "propio/0")).containsEntry("atfd", 0).containsEntry("laa", 1.0);
        assertThat(metodo("Envidioso", "noEsDato/0")).containsEntry("atfd", 0).containsEntry("laa", 1.0);
    }

    @Test
    void datosAjenosDirectosYPorAccesoresSeCuentanUnaVezPorAtributo() {
        Map<String, Object> envidia = metodo("Envidioso", "envidia/0");

        assertThat(envidia).containsEntry("atfd", 2).containsEntry("fdp", 1).containsEntry("laa", 0.5);
        assertThat(envidia.get("foreignData")).isEqualTo(List.of(
                Map.of("class", DOMINIO + "Punto", "attribute", "x"),
                Map.of("class", DOMINIO + "Punto", "attribute", "y")));
        assertThat(ratio(metodo("Envidioso", "mover/0"), "laa")).isCloseTo(2.0 / 3, within(1e-9));
        assertThat(metodo("Envidioso", "mover/0")).containsEntry("atfd", 1);
    }

    @Test
    void soloDatosAjenosEsLaaCeroYFdpCuentaLosProveedores() {
        assertThat(metodo("Envidioso", "soloAjeno/1")).containsEntry("atfd", 2).containsEntry("fdp", 1).containsEntry("laa", 0.0);
        assertThat(metodo("Envidioso", "dosProveedores/2")).containsEntry("atfd", 2).containsEntry("fdp", 2)
                .containsEntry("laa", 0.0);
    }

    @Test
    void losAccesosDentroDeLambdasYReferenciasAMetodosCuentan() {
        assertThat(metodo("Envidioso", "enLambdas/1")).containsEntry("atfd", 2).containsEntry("fdp", 1);
    }

    @Test
    void losDatosHeredadosNoSonAjenos() {
        assertThat(deClase("Hijo")).containsEntry("atfd", 0);
        assertThat(metodo("Hijo", "usarHerencia/0")).containsEntry("laa", 1.0);
    }

    @Test
    void losComponentesDeUnRecordSonAtributos() {
        assertThat(deClase("Rango")).containsEntry("wmc", 1).containsEntry("tcc", null);
        assertThat(ratio(deClase("Rango"), "woc")).isCloseTo(1.0 / 3, within(1e-9));
        assertThat(metodo("Rango", "largo/0")).containsEntry("laa", 1.0).containsEntry("atfd", 0);
    }

    @Test
    void laFormaCortaTieneLasCuatroMetricasDeClaseEnOrden() {
        Map<String, Object> corta = foto.inspect(new ClassName("Envidioso"), calculadora::measure).orElseThrow().asJsonObject();

        assertThat(corta.keySet()).containsExactly("tcc", "woc", "wmc", "atfd");
    }

    @Test
    void unaLlamadaQueNoSePuedeResolverFallaCerrado(@TempDir Path otraRaiz) {
        DomainSnapshot rota;
        try (Workspace workspace = Workspace.at(new Dominios(otraRaiz).conFuente("Roto.java", """
                package com.empresa.proyecto.domain;

                public class Roto {
                    public void romper(Fantasma fantasma) {
                        fantasma.precioDe(1);
                    }
                }
                """).con("metricas"))) {
            rota = workspace.snapshot();
        }

        assertThatThrownBy(() -> rota.inspect(new ClassName("Roto"), calculadora::measure))
                .isInstanceOf(UnresolvedSymbolException.class).hasMessageContaining("fantasma.precioDe(1)")
                .satisfies(e -> assertThat(((UnresolvedSymbolException) e).asRejection()).hasMessageContaining("UNRESOLVED_TYPE"));
    }

    private Map<String, Object> deClase(String clase) {
        return foto.inspect(new ClassName(clase), calculadora::measure).orElseThrow().asDetailedJsonObject();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> metodo(String clase, String miembro) {
        return ((List<Map<String, Object>>) deClase(clase).get("methods")).stream()
                .filter(metodo -> miembro.equals(metodo.get("member")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no está el método " + miembro + " en " + deClase(clase)));
    }

    private static double ratio(Map<String, Object> metricas, String nombre) {
        Object valor = metricas.get(nombre);
        assertThat(valor).as(nombre).isInstanceOf(Double.class);
        return (Double) valor;
    }
}
