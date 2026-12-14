package com.github.fpetrola.ooprot.rules.session;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;

/**
 * {@code OUT_OF_CHANNEL} (D-167, tramo 12b, E-175): el paquete de dominio no coincide con la huella que dejó la última
 * escritura del protocolo o la última reconciliación del humano. Archivos que faltan, sobran o cambiaron sin pasar por
 * una operación. Las operaciones siguen respondiendo y lo llevan como señal ({@code warning}); {@code validateSession}
 * no cierra mientras haya diferencias (P-33 (a)). La reconcilia el humano con {@code oopprotocol accept-tree} o
 * deshaciendo el cambio. No se puede saber si fue la LLM o el usuario: por eso no se repara solo.
 */
public final class ChannelFingerprint {

    public static final RuleId OUT_OF_CHANNEL = new RuleId("OUT_OF_CHANNEL");

    private ChannelFingerprint() {
    }

    /** La diferencia como violación que bloquea el cierre de la sesión. */
    public static Rejection blocking(List<String> missing, List<String> extra, List<String> changed) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("missing", missing);
        evidence.put("extra", extra);
        evidence.put("changed", changed);
        return Rejection.of(OUT_OF_CHANNEL, "El dominio cambió fuera del protocolo: " + missing.size()
                        + " archivo(s) faltan, " + extra.size() + " sobran y " + changed.size()
                        + " cambiaron sin ninguna operación en la bitácora.")
                .withSubcode(subcode(missing, extra, changed))
                .withEvidence(evidence)
                .requiring("Detenerse y avisarle al humano: lo reconcilia él con 'oopprotocol accept-tree' o deshaciendo"
                        + " el cambio. Para quitar una clase o un método, usar removeClass o removeMethod.")
                .notValid("borrar, mover o editar archivos de src/main con la terminal o el editor",
                        "volver a crear a mano lo que falta");
    }

    /** La misma diferencia como señal ({@code warning}) en la respuesta de cualquier operación. */
    public static Rejection signal(List<String> missing, List<String> extra, List<String> changed) {
        return blocking(missing, extra, changed).withSeverity(Severity.WARNING);
    }

    private static String subcode(List<String> missing, List<String> extra, List<String> changed) {
        int kinds = (missing.isEmpty() ? 0 : 1) + (extra.isEmpty() ? 0 : 1) + (changed.isEmpty() ? 0 : 1);
        if (kinds > 1) {
            return "TREE_CHANGED";
        }
        return !missing.isEmpty() ? "FILE_MISSING" : !extra.isEmpty() ? "FILE_ADDED" : "FILE_CHANGED";
    }
}
