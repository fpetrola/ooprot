package com.github.fpetrola.ooprot.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.operation.query.ReadSource;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.rules.Profile;

class OperationCatalogTest {

    private static final OperationId DESCRIBE_MODEL = new OperationId("describeModel");

    private final OperationCatalog catalogo = OperationCatalog.standard(Profile.DOMAIN.rulesWith(RuleSettings.defaults()));

    @Test
    void conoceDescribeModel() {
        assertThat(catalogo.named(DESCRIBE_MODEL)).isPresent();
    }

    @Test
    void laOperacionEncontradaRespondeASuNombre() {
        assertThat(catalogo.named(DESCRIBE_MODEL))
                .hasValueSatisfying(operacion -> assertThat(operacion.answersTo(DESCRIBE_MODEL)).isTrue());
    }

    @Test
    void rechazaUnNombreDesconocido() {
        assertThat(catalogo.named(new OperationId("writeFile"))).isEmpty();
    }

    @Test
    void recorreTodasSusOperaciones() {
        List<OperationId> nombres = new ArrayList<>();
        catalogo.forEach(operacion -> nombres.add(operacion.describeOn((nombre, descripcion, parametros) -> nombre)));

        assertThat(nombres).containsExactly(DESCRIBE_MODEL, new OperationId("readSource"), new OperationId("smells"));
    }

    @Test
    void dosOperacionesCompartenNombreSiRespondenAlMismo() {
        assertThat(new DescribeModel().sharesNameWith(new DescribeModel())).isTrue();
        assertThat(new DescribeModel().sharesNameWith(new ReadSource())).isFalse();
    }

    @Test
    void rechazaDosOperacionesConElMismoNombre() {
        assertThatThrownBy(() -> new OperationCatalog(List.of(new DescribeModel(), new DescribeModel())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("describeModel");
    }

    /**
     * D-025, Fase 4: el catálogo de producción publica las escrituras de modelado por el pipeline. Fase 5: también
     * los cinco refactorings no disponibles y las operaciones de control. Fase 9: las de polimorfismo y los dos
     * refactorings disponibles, también por el pipeline. Fase 9b: replaceTypeCodeWithState pasa al pipeline.
     */
    @Test
    void elCatalogoDeProduccionPublicaLasOperacionesDeModeladoYComportamiento() {
        var reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        OperationCatalog produccion = OperationCatalog.production(reglas,
                new com.github.fpetrola.ooprot.pipeline.WritePipeline(new com.github.fpetrola.ooprot.compile.InMemoryCompiler(),
                        reglas));
        List<OperationId> nombres = new ArrayList<>();
        produccion.forEach(operacion -> nombres.add(operacion.describeOn((nombre, descripcion, parametros) -> nombre)));

        assertThat(nombres).containsExactly(DESCRIBE_MODEL, new OperationId("readSource"), new OperationId("smells"),
                new OperationId("defineConcept"), new OperationId("defineValueObject"), new OperationId("addCollaborator"),
                new OperationId("defineMessage"), new OperationId("redefineMessage"), new OperationId("defineRole"), new OperationId("addImplementor"),
                new OperationId("generalizeCollaborator"), new OperationId("removeMethod"), new OperationId("removeClass"), new OperationId("moveMethod"), new OperationId("extractClass"),
                new OperationId("replaceConditionalWithPolymorphism"), new OperationId("replacePrimitiveWithObject"),
                new OperationId("replaceTypeCodeWithState"), new OperationId("parameterizeClasses"),
                new OperationId("validateSession"), new OperationId("escalate"));
    }
}
