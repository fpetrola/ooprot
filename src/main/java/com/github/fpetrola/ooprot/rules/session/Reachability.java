package com.github.fpetrola.ooprot.rules.session;

import java.util.Map;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;

/**
 * {@code UNREACHABLE} (D-165, tramo 12c, E-174): lo escrito que nadie usa, como señal de {@code validateSession}.
 * {@code CONCEPT}: una clase que nadie construye ni nombra fuera de su propia declaración (en el dominio, la aplicación o
 * los tests). {@code MESSAGE}: un mensaje público sin emisores en ningún lugar de {@code src/} que no cumple un rol ni
 * redefine un supertipo. No bloquea (P-32 (a)): un mensaje puede ser API del borde que todavía no se usa. Quién es
 * inalcanzable lo decide la foto del dominio, que tiene el índice de emisores de {@code removeMethod}.
 */
public final class Reachability {

    public static final RuleId UNREACHABLE = new RuleId("UNREACHABLE");

    private Reachability() {
    }

    public static Rejection concept(String qualifiedClass) {
        return Rejection.of(UNREACHABLE, "Nadie construye ni nombra la clase " + qualifiedClass
                        + " fuera de su propia declaración: el comportamiento que tiene no se ejecuta.")
                .withSeverity(Severity.WARNING)
                .withSubcode("CONCEPT")
                .withEvidence(Map.of("class", qualifiedClass))
                .requiring("Conectarla donde corresponde (que quien decide la construya: redefineMessage del emisor) o"
                        + " quitarla con removeClass si sobra.")
                .notValid("construirla en un método que nadie llama solo para que deje de aparecer");
    }

    public static Rejection message(String qualifiedClass, String signature) {
        return Rejection.of(UNREACHABLE, "Nadie envía '" + signature + "' a " + qualifiedClass
                        + ", ni en el dominio ni fuera de él, y no cumple un rol.")
                .withSeverity(Severity.WARNING)
                .withSubcode("MESSAGE")
                .withEvidence(Map.of("class", qualifiedClass, "member", signature))
                .requiring("Si reemplaza a otro mensaje, redefineMessage del emisor para que lo use; si sobra,"
                        + " removeMethod. Si es API del borde, dejarlo.")
                .notValid("agregar un emisor que nadie llama solo para que deje de aparecer");
    }
}
