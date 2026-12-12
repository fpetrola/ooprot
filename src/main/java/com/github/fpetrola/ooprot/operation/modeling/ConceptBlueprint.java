package com.github.fpetrola.ooprot.operation.modeling;

import java.util.List;
import java.util.Optional;

import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.stmt.BlockStmt;

/**
 * El concepto que pidió el agente con {@code defineConcept}: clase final con su responsabilidad en el
 * Javadoc (D-005), colaboradores {@code private final} (los no internos entran por un constructor que solo
 * asigna) y sus mensajes.
 */
final class ConceptBlueprint {

    private final NewClass target;
    private final ParsedResponsibility responsibility;
    private final List<FieldBlueprint> collaborators;
    private final List<MessageBlueprint> messages;

    private ConceptBlueprint(NewClass target, ParsedResponsibility responsibility, List<FieldBlueprint> collaborators,
            List<MessageBlueprint> messages) {
        this.target = target;
        this.responsibility = responsibility;
        this.collaborators = List.copyOf(collaborators);
        this.messages = List.copyOf(messages);
    }

    static ConceptBlueprint from(OperationRequest request, SnippetParser parser) {
        List<FieldBlueprint> collaborators = request.objects("collaborators").stream()
                .map(collaborator -> FieldBlueprint.collaborator(collaborator, parser)).toList();
        if (collaborators.stream().map(FieldBlueprint::name).distinct().count() < collaborators.size()) {
            throw new InvalidArgument("collaborators", request.asJsonObject().get("collaborators").toString(),
                    "colaboradores con nombres distintos").exception();
        }
        return new ConceptBlueprint(NewClass.from(request, parser),
                parser.responsibility("responsibility", request.requiredText("responsibility")), collaborators,
                MessageBlueprint.distinct(request.objects("messages").stream()
                        .map(message -> MessageBlueprint.instanceMessage(message, parser)).toList(), "messages"));
    }

    Optional<Rejection> verifyTarget(DomainSnapshot snapshot) {
        return target.verify(snapshot);
    }

    /** {@code ACCESSOR}: un mensaje que solo devuelve o guarda un colaborador. */
    Optional<Rejection> verifyNoAccessors() {
        ClassOrInterfaceDeclaration draft = target.draft(this::shape);
        return messages.stream().map(message -> message.accessorIn(draft)).flatMap(Optional::stream).findFirst();
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return target.create(snapshot, this::shape);
    }

    private void shape(ClassOrInterfaceDeclaration type) {
        responsibility.installAsJavadocOf(type);
        collaborators.forEach(collaborator -> collaborator.addTo(type));
        List<FieldBlueprint> injected = collaborators.stream().filter(FieldBlueprint::entersThroughConstructor).toList();
        if (!injected.isEmpty()) {
            ConstructorDeclaration constructor = type.addConstructor(Modifier.Keyword.PUBLIC);
            BlockStmt body = new BlockStmt();
            injected.forEach(collaborator -> {
                constructor.addParameter(collaborator.asParameter());
                body.addStatement("this." + collaborator.name() + " = " + collaborator.name() + ";");
            });
            constructor.setBody(body);
        }
        messages.forEach(message -> message.addTo(type));
    }
}
