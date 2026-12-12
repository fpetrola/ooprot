package com.github.fpetrola.ooprot.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.javaparser.StaticJavaParser;

/**
 * Lo que una escritura introduce en una clase que no tocó (D-051, arrastre de la Fase 3): la clave de un
 * hallazgo incluye la expresión y el tipo del receptor, y se compara por cantidad de hallazgos.
 */
class RuleVerdictTest {

    private static final RuleDescription REGLA = new RuleDescription(new RuleId("LAW_OF_DEMETER"), "Probar.",
            Scope.METHOD, Severity.ERROR, RuleKind.DETERMINISTIC, "ninguna");

    private static Violation enviando(String expresion, String tipo, int linea) {
        return REGLA.violation("com.empresa.Cajero", "Le habla a un extraño.").withSubcode("MESSAGE_TO_STRANGER")
                .inMember("cobrar/1")
                .withEvidence(Map.of("member", "cobrar/1", "line", linea, "expression", expresion))
                .withEvidence(Map.of("receiverType", tipo));
    }

    private static RuleVerdict veredicto(Violation... violaciones) {
        return RuleVerdict.clean().with(List.of(violaciones));
    }

    @Test
    void unHallazgoNuevoEnElMismoMiembroConOtraExpresionEsNuevo() {
        RuleVerdict antes = veredicto(enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 5));
        RuleVerdict despues = veredicto(enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 5),
                enviando("carrito.cliente().nombre()", "Cliente", 6));

        assertThat(despues.introducedSince(antes).findings(Violation::toString)).hasSize(1);
    }

    @Test
    void elMismoHallazgoCorridoDeLineaNoEsNuevo() {
        RuleVerdict antes = veredicto(enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 5));
        RuleVerdict despues = veredicto(enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 9));

        assertThat(despues.introducedSince(antes).findings(Violation::toString)).isEmpty();
    }

    @Test
    void repetirUnHallazgoQueYaEstabaEsNuevo() {
        RuleVerdict antes = veredicto(enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 5));
        RuleVerdict despues = veredicto(enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 5),
                enviando("carrito.catalogo().precioDe(libro)", "Catalogo", 6));

        assertThat(despues.introducedSince(antes).findings(Violation::toString)).hasSize(1);
    }

    @Test
    void unSimboloSinResolverNuevoSeComparaPorExpresion() {
        RuleVerdict antes = RuleVerdict.clean().unresolvedAt(UnresolvedSymbolException.at("com.empresa.Cajero",
                StaticJavaParser.parseExpression("carrito.viejo()"), new IllegalStateException()));
        RuleVerdict igual = RuleVerdict.clean().unresolvedAt(UnresolvedSymbolException.at("com.empresa.Cajero",
                StaticJavaParser.parseExpression("carrito.viejo()"), new IllegalStateException()));
        RuleVerdict otro = RuleVerdict.clean().unresolvedAt(UnresolvedSymbolException.at("com.empresa.Cajero",
                StaticJavaParser.parseExpression("carrito.nuevo()"), new IllegalStateException()));

        assertThat(igual.introducedSince(antes).findings(Violation::toString)).isEmpty();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> otro.introducedSince(antes).findings(Violation::toString))
                .isInstanceOf(RejectedException.class);
    }
}
