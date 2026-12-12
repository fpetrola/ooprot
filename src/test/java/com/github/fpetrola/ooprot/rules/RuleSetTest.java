package com.github.fpetrola.ooprot.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.ast.Modifier;

class RuleSetTest {

    private static final String DOMINIO = "com.empresa.proyecto.domain.";

    @TempDir
    Path raiz;

    private Workspace workspace;
    private DomainSnapshot foto;

    @BeforeEach
    void tusLibros() {
        workspace = Workspace.at(new Dominios(raiz).con("tuslibros"));
        foto = workspace.snapshot();
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void evaluaSoloLasClasesAfectadasPorUnConjuntoDeCambiosYSusDependientes() {
        ReglaDePrueba regla = new ReglaDePrueba("PRUEBA", Severity.ERROR, tipo -> List.of());
        ChangeSet cambios = foto.edit(new ClassName("Catalogo"), clase -> clase.addMethod("vacio", Modifier.Keyword.PUBLIC));

        foto.apply(cambios).inspectAffected(cambios, conjunto(regla)::evaluate);

        assertThat(regla.evaluadas()).containsExactlyInAnyOrder(DOMINIO + "Cajero", DOMINIO + "Carrito", DOMINIO + "Catalogo");
    }

    @Test
    void unaReglaQueNoPuedeResolverUnTipoFallaCerradoYLasDemasSiguen() {
        ReglaDePrueba sinResolver = new ReglaDePrueba("SIN_RESOLVER", Severity.ERROR,
                tipo -> tipo.resolved(tipo.declaredTypes().get(0), () -> {
                    throw new IllegalStateException("el solver no pudo");
                }));
        RuleVerdict veredicto = foto.inspect(new ClassName("Carrito"),
                conjunto(sinResolver, ReglaDePrueba.queSiempreViola("OTRA", Severity.ERROR))::evaluate).orElseThrow();

        // en una consulta: UNRESOLVED_TYPE
        assertThatThrownBy(() -> veredicto.findings(violacion -> violacion))
                .isInstanceOf(RejectedException.class).hasMessageStartingWith("UNRESOLVED_TYPE");
        // en una escritura: antes de compilar no decide; con la foto compilada, la otra violación y el límite
        assertThatCode(veredicto::enforceBeforeCompiling).doesNotThrowAnyException();
        Respuesta respuesta = renderizado(veredicto::enforceAfterCompiling);
        assertThat(respuesta.campos()).containsEntry("rule", "OTRA");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("rule") + "/" + violacion.get("subcode"))
                .containsExactly("OTRA/", "UNRESOLVED_TYPE/ANALYZER_LIMIT");
        // y si nadie compiló, no se escribe
        assertThatThrownBy(veredicto::requireResolved).isInstanceOf(RejectedException.class)
                .hasMessageStartingWith("UNRESOLVED_TYPE");
    }

    @Test
    void todasLasViolacionesLleganAViolationsYLaPrincipalEsLaPrimeraDeSeveridadError() {
        RuleVerdict veredicto = foto.inspect(new ClassName("Libro"), conjunto(
                ReglaDePrueba.queSiempreViola("AVISO", Severity.WARNING),
                ReglaDePrueba.queSiempreViola("PRIMERA", Severity.ERROR),
                ReglaDePrueba.queSiempreViola("SEGUNDA", Severity.ERROR))::evaluate).orElseThrow();

        Respuesta respuesta = renderizado(veredicto::enforceBeforeCompiling);

        assertThat(respuesta.campos()).containsEntry("rule", "PRIMERA");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("rule") + ":" + violacion.get("severity"))
                .containsExactly("AVISO:warning", "PRIMERA:error", "SEGUNDA:error");
        assertThat(respuesta.lista("violations").get(1)).containsEntry("evidence", List.of(Map.of("class", DOMINIO + "Libro")));
    }

    @Test
    void lasViolacionesQueNoBloqueanNoRechazan() {
        RuleVerdict veredicto = foto.inspect(new ClassName("Libro"),
                conjunto(ReglaDePrueba.queSiempreViola("AVISO", Severity.HUMAN_REVIEW))::evaluate).orElseThrow();

        assertThatCode(veredicto::enforceBeforeCompiling).doesNotThrowAnyException();
        assertThatCode(veredicto::enforceAfterCompiling).doesNotThrowAnyException();
        assertThat(veredicto.findings(violacion -> violacion.toString())).singleElement().asString().startsWith("AVISO");
    }

    private static RuleSet conjunto(ClassRule... reglas) {
        return new RuleSet(List.of(reglas), List.of(), List.of());
    }

    private static Respuesta renderizado(Runnable decision) {
        try {
            decision.run();
        } catch (RejectedException e) {
            return Respuesta.de(e.outcomeFor(new OperationId("probar")));
        }
        throw new AssertionError("se esperaba un rechazo");
    }
}
