package com.github.fpetrola.ooprot.operation.modeling;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code defineConcept} (Fase 4): crea un concepto, una clase final con una responsabilidad, sus
 * colaboradores y sus mensajes. No acepta mensajes que sean accesores; el resto lo juzgan las reglas
 * ({@code NAMING}, {@code PRIMITIVE_COLLABORATOR}, {@code ANTI_FRAGMENTATION}...) y javac.
 */
public final class DefineConcept implements WriteOperation<ConceptBlueprint> {

    private static final OperationId NAME = new OperationId("defineConcept");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("name", "Nombre del concepto: un sustantivo del dominio (no Service, Manager, Helper).")
            .withRequiredText("responsibility", "Una oración corta, sin conectores.")
            .withRequiredObjectList("collaborators", "Colaboradores {name, type, internal?, initial?} (puede ser []).",
                    FieldBlueprint.COLLABORATOR)
            .withOptionalObjectList("messages", "Mensajes {selector, params, returnType, body, visibility?}.",
                    MessageBlueprint.spec("public (por defecto) o private."))
            .withOptionalText("package", "Subpaquete del dominio (por defecto, el paquete de dominio).");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Crea un concepto: una clase final con una responsabilidad, sus colaboradores y"
                + " sus mensajes.", PARAMETERS);
    }

    @Override
    public ConceptBlueprint parse(OperationRequest request, SnippetParser parser) {
        return ConceptBlueprint.from(request, parser);
    }

    @Override
    public List<Precondition<ConceptBlueprint>> preconditions() {
        return List.of((concept, snapshot) -> concept.verifyTarget(snapshot),
                (concept, snapshot) -> concept.verifyNoAccessors());
    }

    @Override
    public ChangeSet transform(ConceptBlueprint concept, DomainSnapshot snapshot) {
        return concept.transform(snapshot);
    }
}
