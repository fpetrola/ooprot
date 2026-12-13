package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.VariableName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * Lo que pidió el agente con {@code generalizeCollaborator}: la clase, el campo y el rol. El campo tiene que ser privado,
 * de instancia y de una clase del dominio que implementa el rol (directamente); y en la clase solo se le pueden enviar
 * mensajes del rol o reasignar (el estado interno, D-091). Pasarlo como argumento, compararlo, devolverlo o enviarle
 * otro mensaje lo ata a la clase concreta: no se generaliza.
 */
final class GeneralizationRequest {

    private final ClassName owner;
    private final VariableName field;
    private final ClassName role;

    private GeneralizationRequest(ClassName owner, VariableName field, ClassName role) {
        this.owner = owner;
        this.field = field;
        this.role = role;
    }

    static GeneralizationRequest from(OperationRequest request, SnippetParser parser) {
        return new GeneralizationRequest(parser.className("class", request.requiredText("class")),
                parser.variableName("field", request.requiredText("field")),
                parser.className("role", request.requiredText("role")));
    }

    /** {@code CLASS_NOT_FOUND} o {@code FIELD_NOT_FOUND}. */
    Optional<Rejection> verifyOwner(DomainSnapshot snapshot) {
        if (!snapshot.contains(owner)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Corregir el nombre de la clase."));
        }
        boolean found = snapshot.inspect(owner, type -> variable(type).isPresent()).orElse(false);
        return found ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner
                        + " no tiene un campo privado de instancia '" + field + "'.")
                .withSubcode("FIELD_NOT_FOUND")
                .withEvidence(Map.of("class", owner.toString(), "field", field.toString()))
                .requiring("Corregir el nombre del campo (readSource muestra los campos de la clase)."));
    }

    /** {@code ROLE_NOT_FOUND} o {@code NOT_A_ROLE}. */
    Optional<Rejection> verifyRole(DomainSnapshot snapshot) {
        if (!snapshot.contains(role)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El rol " + role + " no está en el dominio.")
                    .withSubcode("ROLE_NOT_FOUND")
                    .withEvidence(Map.of("role", role.toString()))
                    .requiring("Crear el rol antes con defineRole y hacer que la clase del campo lo cumpla (addImplementor)."));
        }
        boolean isRole = snapshot.inspect(role, GeneralizationRequest::isInterface).orElse(false);
        return isRole ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, role
                        + " no es un rol (interfaz).")
                .withSubcode("NOT_A_ROLE")
                .withEvidence(Map.of("role", role.toString()))
                .requiring("Generalizar hacia un rol: crearlo con defineRole y hacer que la clase lo cumpla con addImplementor."));
    }

    /** {@code ALREADY_GENERALIZED} o {@code NOT_AN_IMPLEMENTOR}. */
    Optional<Rejection> verifyType(DomainSnapshot snapshot) {
        String current = snapshot.inspect(owner, type -> variable(type).orElseThrow().getTypeAsString()).orElseThrow();
        if (current.equals(role.toString())) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El campo '" + field + "' de " + owner
                            + " ya es del rol " + role + ".")
                    .withSubcode("ALREADY_GENERALIZED")
                    .withEvidence(Map.of("class", owner.toString(), "field", field.toString(), "type", current))
                    .requiring("Nada que hacer."));
        }
        boolean implementsRole = implementorName(snapshot).map(concrete -> snapshot.inspect(concrete, type ->
                type instanceof NodeWithImplements<?> implementing && implementing.getImplementedTypes().stream()
                        .anyMatch(implemented -> implemented.getNameAsString().equals(role.toString()))).orElse(false))
                .orElse(false);
        return implementsRole ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El campo '" + field
                        + "' de " + owner + " es de tipo " + current + ", que no implementa el rol " + role + ".")
                .withSubcode("NOT_AN_IMPLEMENTOR")
                .withEvidence(Map.of("class", owner.toString(), "field", field.toString(), "type", current,
                        "role", role.toString()))
                .requiring("Hacer antes que " + current + " cumpla el rol con addImplementor(" + role + ", " + current
                        + "); solo se generaliza un campo de una clase del dominio, no una colección.")
                .notValid("cambiar el rol para que coincida con una sola clase"));
    }

    /** {@code FIELD_USED_BEYOND_ROLE}: el campo se usa para algo más que enviarle mensajes del rol. */
    Optional<Rejection> verifyUses(DomainSnapshot snapshot) {
        Set<String> messages = snapshot.inspect(role, type -> type.getMethods().stream()
                .map(method -> method.getNameAsString() + "/" + method.getParameters().size())
                .collect(Collectors.toSet())).orElse(Set.of());
        List<String> uses = snapshot.inspect(owner, type -> {
            List<String> beyond = new ArrayList<>();
            for (Expression reference : references(type)) {
                if (!sendsARoleMessage(reference, messages) && !isAssigned(reference)) {
                    Node context = reference.getParentNode().orElse(reference);
                    beyond.add("línea " + reference.getBegin().map(position -> position.line).orElse(0) + ": " + context);
                }
            }
            return beyond;
        }).orElse(List.of());
        return uses.isEmpty() ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El campo '" + field
                        + "' de " + owner + " se usa para algo más que enviarle mensajes del rol " + role + ".")
                .withSubcode("FIELD_USED_BEYOND_ROLE")
                .withEvidence(Map.of("class", owner.toString(), "field", field.toString(), "role", role.toString(),
                        "roleMessages", messages.stream().sorted().toList(), "items", uses))
                .requiring("Que " + owner + " solo le envíe al campo mensajes del rol: los que usan otra cosa se reescriben"
                        + " antes (removeMethod y defineMessage), o el mensaje que falta se agrega al rol con revisión humana"
                        + " (escalate).")
                .notValid("pasar el colaborador a otro objeto para que le pregunte el tipo", "compararlo con una instancia"));
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return snapshot.edit(owner, type -> {
            VariableDeclarator variable = variable(type).orElseThrow();
            String concrete = variable.getTypeAsString();
            variable.setType(new ClassOrInterfaceType(null, role.toString()));
            for (ConstructorDeclaration constructor : type.getConstructors()) {
                constructor.findAll(AssignExpr.class, assign -> isTheField(assign.getTarget(), constructor))
                        .forEach(assign -> assigned(assign, constructor)
                                .filter(parameter -> parameter.getTypeAsString().equals(concrete))
                                .ifPresent(parameter -> parameter.setType(new ClassOrInterfaceType(null, role.toString()))));
            }
        });
    }

    private Optional<ClassName> implementorName(DomainSnapshot snapshot) {
        return snapshot.inspect(owner, type -> variable(type).orElseThrow().getType()).flatMap(type -> {
            if (!type.isClassOrInterfaceType() || type.asClassOrInterfaceType().getTypeArguments().isPresent()
                    || type.asClassOrInterfaceType().getScope().isPresent()) {
                return Optional.empty();
            }
            try {
                ClassName name = new ClassName(type.asClassOrInterfaceType().getNameAsString());
                return snapshot.contains(name) ? Optional.of(name) : Optional.empty();
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        });
    }

    private Optional<VariableDeclarator> variable(TypeDeclaration<?> type) {
        return type.getFields().stream().filter(declaration -> !declaration.isStatic() && declaration.isPrivate())
                .flatMap(declaration -> declaration.getVariables().stream())
                .filter(variable -> variable.getNameAsString().equals(field.toString()))
                .findFirst();
    }

    /** Cada expresión del tipo que nombra el campo: {@code this.f}, o {@code f} donde no lo tapa una local o un parámetro. */
    private List<Expression> references(TypeDeclaration<?> type) {
        List<Expression> references = new ArrayList<>();
        type.findAll(FieldAccessExpr.class, access -> access.getScope().isThisExpr()
                && access.getNameAsString().equals(field.toString())).forEach(references::add);
        type.findAll(NameExpr.class, name -> name.getNameAsString().equals(field.toString()) && !shadowed(name))
                .forEach(references::add);
        references.removeIf(reference -> reference.findAncestor(FieldDeclaration.class).isPresent()
                && reference.findAncestor(CallableDeclaration.class).isEmpty());
        return references;
    }

    private boolean shadowed(NameExpr name) {
        String text = field.toString();
        boolean lambdaParameter = name.findAncestor(LambdaExpr.class).map(lambda -> lambda.getParameters().stream()
                .anyMatch(parameter -> parameter.getNameAsString().equals(text))).orElse(false);
        return lambdaParameter || name.findAncestor(CallableDeclaration.class).map(callable -> {
            CallableDeclaration<?> declaration = (CallableDeclaration<?>) callable;
            return declaration.getParameters().stream().anyMatch(parameter -> parameter.getNameAsString().equals(text))
                    || !declaration.findAll(VariableDeclarator.class, local -> local.getNameAsString().equals(text)).isEmpty();
        }).orElse(false);
    }

    private static boolean sendsARoleMessage(Expression reference, Set<String> messages) {
        return reference.getParentNode().filter(MethodCallExpr.class::isInstance).map(MethodCallExpr.class::cast)
                .filter(call -> call.getScope().filter(scope -> scope == reference).isPresent())
                .map(call -> messages.contains(call.getNameAsString() + "/" + call.getArguments().size()))
                .orElse(false);
    }

    private static boolean isAssigned(Expression reference) {
        return reference.getParentNode().filter(AssignExpr.class::isInstance).map(AssignExpr.class::cast)
                .filter(assign -> assign.getTarget() == reference && assign.getOperator() == AssignExpr.Operator.ASSIGN)
                .isPresent();
    }

    private boolean isTheField(Expression target, ConstructorDeclaration constructor) {
        if (target.isFieldAccessExpr()) {
            return target.asFieldAccessExpr().getScope().isThisExpr()
                    && target.asFieldAccessExpr().getNameAsString().equals(field.toString());
        }
        return target.isNameExpr() && target.asNameExpr().getNameAsString().equals(field.toString())
                && constructor.getParameters().stream().noneMatch(parameter -> parameter.getNameAsString()
                        .equals(field.toString()));
    }

    /** El parámetro del constructor que se asigna tal cual al campo. */
    private static Optional<Parameter> assigned(AssignExpr assign, ConstructorDeclaration constructor) {
        if (!assign.getValue().isNameExpr()) {
            return Optional.empty();
        }
        String name = assign.getValue().asNameExpr().getNameAsString();
        return constructor.getParameters().stream().filter(parameter -> parameter.getNameAsString().equals(name)).findFirst();
    }

    private static boolean isInterface(TypeDeclaration<?> type) {
        return type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
    }
}
