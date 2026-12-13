package com.github.fpetrola.ooprot.operation.refactoring;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.operation.JournaledOperation;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Un refactoring declarado pero no disponible en esta etapa (mcp2.md, plan §2): publica su esquema real, valida su
 * entrada como cualquier escritura (la forma contra el {@link ParameterSpec} y cada nombre con el
 * {@link SnippetParser}) y responde {@code rejected} con {@code NOT_AVAILABLE_IN_PHASE}. La evidencia trae cómo
 * lograr el efecto con las operaciones disponibles (OPERACIONES.md §7). No escribe código; el intento queda en la
 * bitácora, porque es una señal para el laboratorio.
 */
public class UnavailableOperation extends JournaledOperation {

    private static final String REQUIRED = "Usar una operación disponible; no existe una vía alternativa de escritura.";

    private final OperationId name;
    private final String alternative;
    private final List<ArgumentCheck> checks;

    protected UnavailableOperation(String name, String description, ParameterSpec parameters, String alternative,
            List<ArgumentCheck> checks) {
        super(new OperationId(name), description + " Hoy responde NOT_AVAILABLE_IN_PHASE.", parameters, Clock.systemUTC());
        this.name = new OperationId(name);
        this.alternative = alternative;
        this.checks = List.copyOf(checks);
    }

    @Override
    protected final Outcome perform(Workspace workspace, OperationRequest request, Execution execution) {
        SnippetParser parser = workspace.snippetParser();
        checks.forEach(check -> check.verify(request, parser));
        throw new RejectedException(Rejection.of(RuleId.NOT_AVAILABLE_IN_PHASE,
                        "La operación " + name + " todavía no está disponible.")
                .withEvidence(Map.of("operation", name.toString(), "alternative", alternative))
                .requiring(REQUIRED)
                .notValid("escribir el cambio con otra herramienta sobre el paquete de dominio"));
    }

    /** Cómo se valida un argumento ya presente y con la forma correcta: si no parsea, rechaza con {@code INVALID_INPUT}. */
    @FunctionalInterface
    protected interface ArgumentCheck {

        void verify(OperationRequest request, SnippetParser parser);

        /** Nombres de clase simples (D-024). */
        static ArgumentCheck classNames(String... arguments) {
            return (request, parser) -> textsOf(request, arguments).forEach(text -> parser.className(text[0], text[1]));
        }

        /** Selectores, con aridad opcional ({@code total} o {@code total/0}). */
        static ArgumentCheck selectors(String... arguments) {
            return (request, parser) -> textsOf(request, arguments)
                    .forEach(text -> parser.selector(text[0], text[1].replaceFirst("/[0-9]+$", "")));
        }

        /** Nombres de campo o de variable. */
        static ArgumentCheck variables(String... arguments) {
            return (request, parser) -> textsOf(request, arguments).forEach(text -> parser.variableName(text[0], text[1]));
        }

        /** Una responsabilidad de concepto. */
        static ArgumentCheck responsibility(String argument) {
            return (request, parser) -> request.text(argument).ifPresent(text -> parser.responsibility(argument, text));
        }

        /** {@code [ruta, texto]} de cada argumento: el texto, o cada elemento si es una lista de textos. */
        private static List<String[]> textsOf(OperationRequest request, String... arguments) {
            List<String[]> texts = new ArrayList<>();
            for (String argument : arguments) {
                request.text(argument).ifPresent(text -> texts.add(new String[] {argument, text}));
                texts.addAll(request.indexedTexts(argument, (path, text) -> new String[] {path, text}));
            }
            return texts;
        }
    }
}
