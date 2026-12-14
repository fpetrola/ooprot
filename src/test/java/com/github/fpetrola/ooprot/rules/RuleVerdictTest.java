package com.github.fpetrola.ooprot.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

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

    // --- revisión del tramo 8a ---

    private static final RuleDescription BANDERA = new RuleDescription(new RuleId("TYPE_FLAG"), "Probar.",
            Scope.CLASS, Severity.HUMAN_REVIEW, RuleKind.DETERMINISTIC, "ninguna");
    private static final RuleDescription DESPACHO = new RuleDescription(new RuleId("TYPE_DISPATCH"), "Probar.",
            Scope.METHOD, Severity.ERROR, RuleKind.DETERMINISTIC, "ninguna");

    private static Violation constante(String clase, String selector) {
        return BANDERA.violation("com.empresa." + clase, "El mensaje '" + selector + "' de " + clase + " es constante.")
                .withSubcode("CONSTANT_ANSWER").inMember(selector + "/0")
                .withEvidence(Map.of("member", selector + "/0"));
    }

    private static Violation ramaSobre(String rol) {
        return DESPACHO.violation("com.empresa.Mesa", "Ramifica según la bandera de " + rol + ".")
                .withSubcode("FLAG_BRANCH").inMember("cotizar/1")
                .withEvidence(Map.of("member", "cotizar/1", "expression", "estado.temprano()"))
                .withEvidence(Map.of("role", rol));
    }

    /** Las banderas constantes del mismo mensaje en cada implementador viajan como una sola señal, con sus clases. */
    @Test
    void lasBanderasConstantesDelMismoMensajeSeAgrupan() {
        RuleVerdict veredicto = veredicto(constante("Abierta", "temprano"), constante("Cerrada", "temprano"),
                constante("Abierta", "tardio"), constante("Cerrada", "tardio"), constante("Archivada", "temprano"));

        List<String> senales = veredicto.signals().stream().map(Object::toString).toList();

        assertThat(senales).hasSize(2);
        assertThat(senales.getFirst()).contains("temprano", "Cerrada", "Archivada");
    }

    /** D-140 acotada (D-146): se tolera la rama sobre la bandera del rol de estado generado, no la de otro rol. */
    @Test
    void laToleranciaDelResultadoSeAcotaAlRolDeEstadoGenerado() {
        Set<String> tolerado = Set.of("TYPE_DISPATCH/FLAG_BRANCH@role=Estado");

        assertThat(ramaSobre("Estado").toleratedAlwaysIf(tolerado).blocks()).isFalse();
        assertThat(ramaSobre("MedioDePago").toleratedAlwaysIf(tolerado).blocks()).isTrue();
    }
}
