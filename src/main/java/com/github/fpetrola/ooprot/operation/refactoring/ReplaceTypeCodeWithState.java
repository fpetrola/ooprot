package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;
import java.util.Optional;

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
 * {@code replaceTypeCodeWithState} (mcp2.md, Fase 9b): reemplaza un código de tipo ordinal (un value object cuyo único
 * dato es un entero de valores cerrados, el que marca {@code TYPE_CODE}) por un rol de estado con un implementador por
 * constante, en todo el dominio y en una sola escritura. El comportamiento se traslada con el especializador por caso
 * (9b.2) desde tres fuentes: los métodos del código que dependen del receptor, los métodos del dueño con pruebas de caso
 * sobre el campo (valor y transición) y los envíos al código con argumento constante. Lo que no se puede trasladar sin
 * cambiar el comportamiento es {@code PRECONDITION_FAILED}, con todos los impedimentos juntos, y no escribe nada; el
 * resultado pasa por todas las reglas y por javac como cualquier escritura.
 */
public final class ReplaceTypeCodeWithState implements WriteOperation<StateReplacementRequest> {

    private static final OperationId NAME = new OperationId("replaceTypeCodeWithState");

    private static final ParameterSpec STATE = ParameterSpec.none()
            .withRequiredText("constant", "Constante del código de tipo (por ejemplo EN_CAMINO).")
            .withOptionalText("name", "Nombre del implementador; por defecto se deriva de la constante (EnCamino).")
            .withOptionalText("responsibility", "Responsabilidad del implementador: una oración corta. Obligatoria para"
                    + " cada constante.");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase que tiene el código de tipo en un campo (nombre simple).")
            .withRequiredText("field", "Campo con el código de tipo: su tipo declarado es exactamente el código.")
            .withRequiredText("stateRoleName", "Nombre simple del rol de estado; puede ser el del propio código de tipo.")
            .withOptionalText("responsibility", "Responsabilidad del rol; por defecto, el Javadoc del código de tipo.")
            .withOptionalObjectList("states", "Por cada constante {constant, name?, responsibility}.", STATE);

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Reemplaza un código de tipo ordinal (el que marca TYPE_CODE) por un rol de estado"
                + " con un implementador por constante, en todo el dominio y en una sola escritura.", PARAMETERS);
    }

    @Override
    public StateReplacementRequest parse(OperationRequest request, SnippetParser parser) {
        return StateReplacementRequest.from(request, parser);
    }

    @Override
    public List<Precondition<StateReplacementRequest>> preconditions() {
        return List.of((replacement, snapshot) -> {
            replacement.analyze(snapshot);
            return Optional.empty();
        });
    }

    @Override
    public ChangeSet transform(StateReplacementRequest replacement, DomainSnapshot snapshot) {
        return replacement.transform(snapshot);
    }
}
