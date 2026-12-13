package com.github.fpetrola.ooprot.rules.session;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;

/**
 * {@code INCOMPLETE_CONCEPT} (subcódigo de {@code PRECONDITION_FAILED}, Fase 5): al cerrar la sesión, un concepto
 * tiene al menos un mensaje público de instancia. Solo la evalúa {@code validateSession}: durante la sesión un
 * concepto recién creado puede no tener mensajes todavía.
 */
class IncompleteConceptTest {

    @TempDir
    Path raiz;

    private final IncompleteConcept regla = new IncompleteConcept();

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "private void anotar() { }",
            "public static Caja nueva() { return new Caja(); }",
            "public Caja() { }"
    })
    void unConceptoSinMensajesPublicosDeInstanciaEstaIncompleto(String miembro) {
        var violaciones = DominioDePrueba.con(raiz, Map.of("Caja",
                "/** Acumula lo cobrado. */\npublic final class Caja {\n    private int cobrado;\n    " + miembro + "\n}\n"))
                .violaciones("Caja", regla);

        assertThat(codigos(violaciones)).containsExactly("PRECONDITION_FAILED/INCOMPLETE_CONCEPT");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineMessage").contains("Caja");
        assertThat(DominioDePrueba.evidencia(violaciones.getFirst())).anySatisfy(item ->
                assertThat(item).containsEntry("class", "com.empresa.proyecto.domain.Caja"));
    }

    @Test
    void unConceptoConUnMensajePublicoEstaCompleto() {
        assertThat(DominioDePrueba.con(raiz, Map.of("Caja",
                "/** Acumula lo cobrado. */\npublic final class Caja {\n    private int cobrado;\n"
                        + "    public void cobrar(int monto) { cobrado += monto; }\n}\n"))
                .violaciones("Caja", regla)).isEmpty();
    }

    /** Los value objects y los roles no son conceptos: los juzgan otras reglas (EMPTY_VALUE_OBJECT, Fase 9). */
    @Test
    void unValueObjectOUnRolNoSeJuzgan() {
        DominioDePrueba dominio = DominioDePrueba.con(raiz, Map.of(
                "Isbn", "public record Isbn(String codigo) {\n}\n",
                "Medio", "public interface Medio {\n}\n"));

        assertThat(dominio.violaciones("Isbn", regla)).isEmpty();
        assertThat(dominio.violaciones("Medio", regla)).isEmpty();
    }
}
