package com.github.fpetrola.ooprot.operation.query;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.workspace.Workspace;

class SmellsTest {

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void tusLibros() {
        workspace = Workspace.at(new Dominios(raiz).con("tuslibros"));
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void respondeASuNombreYPideLaClaseComoObligatoria() {
        Smells operacion = new Smells(List.of());

        assertThat(operacion.answersTo(new OperationId("smells"))).isTrue();
        assertThat(operacion.<Object>describeOn((nombre, descripcion, parametros) -> parametros.jsonSchema().get("required")))
                .isEqualTo(List.of("class"));
    }

    @Test
    void sinDetectoresDevuelveSmellsVacioYLasMetricasDeLaClase() {
        Respuesta respuesta = Respuesta.de(new Smells(List.of()).execute(workspace, pedido("Carrito")));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.campos()).containsEntry("op", "smells").containsEntry("status", "ok")
                .containsEntry("class", "com.empresa.proyecto.domain.Carrito").containsEntry("smells", List.of());
        assertThat(respuesta.mapa("metrics")).containsKeys("tcc", "woc", "wmc", "atfd", "methods");
        assertThat(respuesta.mapa("metrics")).containsEntry("wmc", 5);
    }

    @Test
    void unaClaseQueNoSePuedeMedirSeRechazaConUnresolvedType(@TempDir Path otraRaiz) {
        try (Workspace roto = Workspace.at(new Dominios(otraRaiz).conFuente("Roto.java", """
                package com.empresa.proyecto.domain;

                public class Roto {
                    public int romper(Fantasma f) {
                        return f.valor;
                    }
                }
                """).con("tuslibros"))) {
            Respuesta respuesta = Respuesta.de(new Smells(List.of()).execute(roto, pedido("Roto")));

            assertThat(respuesta.exito()).isFalse();
            assertThat(respuesta.campos()).containsEntry("rule", "UNRESOLVED_TYPE");
            // una consulta no sabe si falta un tipo o si es un límite del analizador: el required es neutro
            assertThat((String) respuesta.campos().get("required")).doesNotContain("tipo que falta")
                    .contains("escalate");
        }
    }

    @Test
    void conUnDetectorDePruebaDevuelveCadaHallazgoConSuSugerencia() {
        SmellDetector dePrueba = (clase, foto) -> clase.equals(new ClassName("Cajero"))
                ? List.of(Smell.of(new RuleId("FEATURE_ENVY"), "El método usa datos de 'Carrito' y ninguno propio.")
                        .withSubcode("ACCESSOR_CHAIN")
                        .inMember("cobrar/1")
                        .withEvidence(Map.of("class", "Cajero", "method", "cobrar", "LAA", 0.0, "ATFD", 4))
                        .suggesting("moveMethod", "Carrito", "Mover el cálculo a la clase dueña de los datos."))
                : List.of();

        Respuesta respuesta = Respuesta.de(new Smells(List.of(dePrueba)).execute(workspace, pedido("Cajero")));

        assertThat(respuesta.lista("smells")).singleElement().satisfies(smell -> {
            assertThat(smell.keySet()).containsExactly("smell", "subcode", "member", "evidence", "reason", "suggestion");
            assertThat(smell).containsEntry("smell", "FEATURE_ENVY").containsEntry("subcode", "ACCESSOR_CHAIN")
                    .containsEntry("member", "cobrar/1")
                    .containsEntry("evidence", List.of(Map.of("class", "Cajero", "method", "cobrar", "LAA", 0.0, "ATFD", 4)))
                    .containsEntry("reason", "El método usa datos de 'Carrito' y ninguno propio.")
                    .containsEntry("suggestion", Map.of("refactoring", "moveMethod", "target", "Carrito",
                            "hint", "Mover el cálculo a la clase dueña de los datos."));
        });
    }

    @Test
    void juntaLosHallazgosDeTodosLosDetectoresEnOrden() {
        SmellDetector uno = (clase, foto) -> List.of(Smell.of(new RuleId("NAMING"), "uno"));
        SmellDetector dos = (clase, foto) -> List.of(Smell.of(new RuleId("DATA_CLASS"), "dos"));

        Respuesta respuesta = Respuesta.de(new Smells(List.of(uno, dos)).execute(workspace, pedido("Libro")));

        assertThat(respuesta.lista("smells")).extracting(smell -> smell.get("smell")).containsExactly("NAMING", "DATA_CLASS");
        assertThat(respuesta.lista("smells").getFirst()).containsEntry("subcode", "").containsEntry("member", "")
                .containsEntry("evidence", List.of());
    }

    @Test
    void unaClaseInexistenteEsEntradaInvalidaYNoLlegaALosDetectores() {
        SmellDetector queNoDebeCorrer = (clase, foto) -> {
            throw new AssertionError("no debía correr");
        };

        Respuesta respuesta = Respuesta.de(new Smells(List.of(queNoDebeCorrer)).execute(workspace, pedido("Editorial")));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "INVALID_INPUT");
        assertThat(Respuesta.de(new Smells(List.of()).execute(workspace, new OperationRequest(Map.of()))).campos())
                .containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void noEscribeNadaNiSiquieraEnLaBitacora() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        new Smells(List.of()).execute(workspace, pedido("Carrito"));
        new Smells(List.of()).execute(workspace, pedido("Editorial"));

        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    private static OperationRequest pedido(String clase) {
        return new OperationRequest(Map.of("class", clase));
    }
}
