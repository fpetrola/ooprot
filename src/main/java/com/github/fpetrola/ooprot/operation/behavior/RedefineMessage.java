package com.github.fpetrola.ooprot.operation.behavior;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code redefineMessage} (Versión 2, tramo 12a, D-156 a D-158): reemplaza el cuerpo de un método existente del
 * dominio. Firma, retorno, visibilidad, modificadores, anotaciones y Javadoc no cambian; el resultado se juzga como una
 * escritura nueva (todas las reglas, métricas y javac), sin tolerancia propia. Con deuda anterior en la clase, solo se
 * aplica si la quita del método redefinido ({@code PREEXISTING_DEBT}, D-156). La intención ({@code refactor} o
 * {@code change}) es una declaración registrada, no una prueba (D-157); {@code change} exige {@code reason}.
 */
public final class RedefineMessage implements WriteOperation<RedefinitionRequest> {

    private static final OperationId NAME = new OperationId("redefineMessage");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase que tiene el método.")
            .withRequiredText("method", "Selector del método, o selector/aridad si está sobrecargado (por ejemplo"
                    + " decode/1).")
            .withRequiredText("body", "Solo las sentencias del cuerpo nuevo.")
            .withRequiredText("intent", "refactor (el comportamiento no cambia: declaración no verificada) o change"
                    + " (cambia; exige reason).")
            .withOptionalText("reason", "Qué comportamiento cambia y por qué; obligatoria con intent change.")
            .withOptionalText("responsibility", "Solo con intent change: la responsabilidad nueva de la clase, si el"
                    + " cambio la cambia.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Reemplaza el cuerpo de un método existente. El cuerpo nuevo pasa por toda la"
                + " validación; firma y Javadoc no cambian. Con deuda en la clase, solo se aplica si la quita"
                + " (PREEXISTING_DEBT). intent refactor es una declaración no verificada: el servidor no ejecuta el"
                + " dominio.", PARAMETERS);
    }

    @Override
    public RedefinitionRequest parse(OperationRequest request, SnippetParser parser) {
        return RedefinitionRequest.from(request, parser);
    }

    @Override
    public List<Precondition<RedefinitionRequest>> preconditions() {
        return List.of((redefinition, snapshot) -> redefinition.verifyOwner(snapshot)
                        .or(() -> redefinition.verifyMethod(snapshot))
                        .or(() -> redefinition.verifyHasBody(snapshot))
                        .or(() -> redefinition.verifyNotGenerated(snapshot))
                        .or(() -> redefinition.verifyNewBody(snapshot)),
                (redefinition, snapshot) -> redefinition.verifyReason());
    }

    @Override
    public ChangeSet transform(RedefinitionRequest redefinition, DomainSnapshot snapshot) {
        return redefinition.transform(snapshot);
    }
}
