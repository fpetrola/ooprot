package com.github.fpetrola.ooprot.operation.modeling;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.parser.ParsedExpression;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExplicitConstructorInvocationStmt;

/**
 * Lo que pidió el agente con {@code addCollaborator}: la clase, el colaborador y, si entra por constructor,
 * el argumento para cada punto de llamada. Cada constructor recibe el parámetro nuevo al final: si delega
 * con {@code this(...)}, lo pasa; si no, lo asigna. Una clase sin constructor recibe uno.
 */
final class CollaboratorRequest {

    private final ClassName owner;
    private final FieldBlueprint collaborator;
    private final ConstructorCallSites callSites;

    private CollaboratorRequest(ClassName owner, FieldBlueprint collaborator, ConstructorCallSites callSites) {
        this.owner = owner;
        this.collaborator = collaborator;
        this.callSites = callSites;
    }

    static CollaboratorRequest from(OperationRequest request, SnippetParser parser) {
        ClassName owner = parser.className("class", request.requiredText("class"));
        Map<String, ParsedExpression> arguments = new LinkedHashMap<>();
        request.textMap("constructorArgs").forEach((key, text) -> arguments.put(key,
                parser.nonNullExpression(request.pathOf("constructorArgs") + "." + key, text)));
        return new CollaboratorRequest(owner, FieldBlueprint.collaborator(request, parser),
                new ConstructorCallSites(owner, arguments));
    }

    /** {@code CLASS_NOT_FOUND}, {@code NOT_A_CONCEPT} o {@code FIELD_EXISTS}. */
    Optional<Rejection> verifyOwner(DomainSnapshot snapshot) {
        if (!snapshot.contains(owner)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Crear la clase antes (defineConcept) o corregir el nombre."));
        }
        Stereotype stereotype = snapshot.inspect(owner, type -> new DeclaredStereotype(type).stereotype()).orElseThrow();
        if (stereotype != Stereotype.CONCEPT) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " no es un concepto (" + stereotype
                            + "): solo un concepto tiene colaboradores.")
                    .withSubcode("NOT_A_CONCEPT")
                    .withEvidence(Map.of("class", owner.toString(), "stereotype", stereotype.toString()))
                    .requiring("Si es un value object, crear otro con el campo nuevo (defineValueObject); si es un rol,"
                            + " agregar el colaborador a cada implementación."));
        }
        boolean exists = snapshot.inspect(owner, type -> type.getFieldByName(collaborator.name().toString()).isPresent())
                .orElse(false);
        return exists ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " ya tiene un campo '"
                        + collaborator.name() + "'.")
                .withSubcode("FIELD_EXISTS")
                .withEvidence(Map.of("class", owner.toString(), "field", collaborator.name().toString()))
                .requiring("Elegir otro nombre para el colaborador nuevo.")) : Optional.empty();
    }

    Optional<Rejection> verifyCallSites(DomainSnapshot snapshot) {
        return collaborator.entersThroughConstructor() ? callSites.verify(snapshot) : Optional.empty();
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        ChangeSet edited = ChangeSet.empty().followedBy(snapshot.edit(owner, this::addCollaborator));
        return collaborator.entersThroughConstructor() ? callSites.rewrite(snapshot, edited) : edited;
    }

    private void addCollaborator(TypeDeclaration<?> type) {
        collaborator.addTo(type);
        if (collaborator.entersThroughConstructor()) {
            if (type.getConstructors().isEmpty()) {
                type.addMember(new ConstructorDeclaration(type.getNameAsString()).setPublic(true).setBody(new BlockStmt()));
            }
            type.getConstructors().forEach(this::receiveCollaborator);
        }
        reorderFields(type);
    }

    private void receiveCollaborator(ConstructorDeclaration constructor) {
        constructor.addParameter(collaborator.asParameter());
        String name = collaborator.name().toString();
        Optional<ExplicitConstructorInvocationStmt> delegation = constructor.getBody().getStatements().getFirst()
                .flatMap(first -> first.toExplicitConstructorInvocationStmt())
                .filter(ExplicitConstructorInvocationStmt::isThis);
        if (delegation.isPresent()) {
            delegation.get().addArgument(new NameExpr(name));
        } else {
            constructor.getBody().addStatement("this." + name + " = " + name + ";");
        }
    }

    /** El campo nuevo va con los demás campos, antes de los constructores y los métodos. */
    private void reorderFields(TypeDeclaration<?> type) {
        type.getMembers().sort((uno, otro) -> Boolean.compare(!uno.isFieldDeclaration(), !otro.isFieldDeclaration()));
    }
}
