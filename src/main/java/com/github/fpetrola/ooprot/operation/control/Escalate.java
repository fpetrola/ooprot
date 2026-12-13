package com.github.fpetrola.ooprot.operation.control;

import java.time.Clock;
import java.util.Map;

import com.github.fpetrola.ooprot.approval.EscalationBox;
import com.github.fpetrola.ooprot.operation.JournaledOperation;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.Recorded;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code escalate} (mcp2.md, Control): pide revisión humana cuando el protocolo no alcanza. Deja la propuesta en
 * {@code .oop-protocol/escalations/<utc>-<opId>.json} con {@code status: "pending"} ({@link EscalationBox}),
 * responde {@code applied} con {@code file} y {@code opId}, y no toca código. Cada texto es obligatorio, no puede
 * estar en blanco, tiene hasta {@link #MAX_LENGTH} caracteres y no admite caracteres de control salvo el salto de
 * línea y la tabulación, ni caracteres de formato (dirección del texto, ancho cero) ni los separadores de línea y
 * de párrafo de Unicode, que esconden o reordenan lo que lee el revisor humano. {@code \r\n} se normaliza a
 * {@code \n} (D-080).
 */
public final class Escalate extends JournaledOperation {

    /** El tope de cada texto, en caracteres. */
    public static final int MAX_LENGTH = 2000;

    private static final OperationId NAME = new OperationId("escalate");
    private static final String REASON = "reason";
    private static final String PROPOSED_CHANGE = "proposedChange";
    private static final String ESCALATIONS = "escalations";

    public Escalate() {
        this(Clock.systemUTC());
    }

    Escalate(Clock clock) {
        super(NAME, "Pide revisión humana cuando el protocolo no alcanza: registra la propuesta como pendiente en"
                        + " .oop-protocol/escalations/ y no toca código.",
                ParameterSpec.none()
                        .withRequiredText(REASON, "Por qué hace falta (hasta " + MAX_LENGTH + " caracteres).")
                        .withRequiredText(PROPOSED_CHANGE, "Qué cambio se propone (hasta " + MAX_LENGTH + " caracteres)."),
                clock);
    }

    @Override
    protected Outcome perform(Workspace workspace, OperationRequest request, Execution execution) {
        String reason = checked(REASON, request.requiredText(REASON));
        String proposedChange = checked(PROPOSED_CHANGE, request.requiredText(PROPOSED_CHANGE));
        String file = new EscalationBox(workspace.protocolFile(ESCALATIONS))
                .record(execution.id(), execution.startedAt(), reason, proposedChange);
        return new Recorded(NAME, ".oop-protocol/" + ESCALATIONS + "/" + file, execution.id());
    }

    private static String checked(String argument, String received) {
        String text = received.replace("\r\n", "\n");
        if (text.isBlank()) {
            throw invalid(argument, "está vacío");
        }
        if (text.length() > MAX_LENGTH) {
            throw invalid(argument, "tiene más de " + MAX_LENGTH + " caracteres");
        }
        if (text.codePoints().anyMatch(point -> Character.isISOControl(point) && point != '\n' && point != '\t')) {
            throw invalid(argument, "tiene caracteres de control (solo se admiten el salto de línea y la tabulación)");
        }
        if (text.codePoints().anyMatch(Escalate::isInvisible)) {
            throw invalid(argument, "tiene caracteres invisibles o de formato (por ejemplo de dirección del texto o"
                    + " separadores de línea Unicode)");
        }
        return text;
    }

    /** Formato (U+202E, U+200B, U+FEFF, U+00AD...) y los separadores de línea y de párrafo de Unicode. */
    private static boolean isInvisible(int point) {
        return Character.getType(point) == Character.FORMAT || point == '\u2028' || point == '\u2029';
    }

    private static RejectedException invalid(String argument, String problem) {
        return new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "El argumento '" + argument + "' " + problem + ".")
                .withEvidence(Map.of("argument", argument))
                .requiring("Reenviar escalate con '" + argument + "' como texto no vacío, de hasta " + MAX_LENGTH
                        + " caracteres, sin caracteres de control ni de formato."));
    }
}
