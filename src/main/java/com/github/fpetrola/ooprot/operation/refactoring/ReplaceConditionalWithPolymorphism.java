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
 * {@code replaceConditionalWithPolymorphism} (mcp2.md, Fase 9b paso 11, D-117): reemplaza un condicional por el tipo de
 * un discriminador (un {@code instanceof}, un {@code switch} por patrón, una bandera de tipo o una etiqueta literal) por
 * un mensaje nuevo del rol del discriminador, con una versión por implementador, en una sola escritura. El método se
 * especializa por caso con el mismo mecanismo que {@code replaceTypeCodeWithState} (D-107); lo que no se puede trasladar
 * sin cambiar el comportamiento es {@code PRECONDITION_FAILED}, con todos los impedimentos juntos, y no escribe nada. El
 * resultado pasa por todas las reglas y por javac como cualquier escritura. Crear un rol nuevo desde un
 * {@code instanceof} (el paso 12, recortable) no está disponible: responde {@code ROLE_NOT_FOUND}.
 */
public final class ReplaceConditionalWithPolymorphism implements WriteOperation<ConditionalReplacementRequest> {

    private static final OperationId NAME = new OperationId("replaceConditionalWithPolymorphism");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase que tiene el condicional (nombre simple).")
            .withRequiredText("method", "Selector del método con el condicional, o selector/aridad.")
            .withRequiredText("discriminator", "Parámetro del método o campo de la clase por cuyo tipo se decide.")
            .withOptionalText("roleName", "Rol del discriminador; si se da, tiene que ser su tipo declarado.")
            .withOptionalText("selector", "Nombre del mensaje nuevo del rol; por defecto, el del método.")
            .withOptionalText("responsibility", "Responsabilidad de un rol nuevo (todavía no disponible).");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Reemplaza un condicional por el tipo de un discriminador (instanceof, switch por"
                + " patrón, bandera de tipo) por un mensaje nuevo de su rol, con una versión por implementador, en una sola"
                + " escritura.", PARAMETERS);
    }

    @Override
    public ConditionalReplacementRequest parse(OperationRequest request, SnippetParser parser) {
        return ConditionalReplacementRequest.from(request, parser);
    }

    @Override
    public List<Precondition<ConditionalReplacementRequest>> preconditions() {
        return List.of((replacement, snapshot) -> {
            replacement.analyze(snapshot);
            return Optional.empty();
        });
    }

    @Override
    public ChangeSet transform(ConditionalReplacementRequest replacement, DomainSnapshot snapshot) {
        return replacement.transform(snapshot);
    }
}
