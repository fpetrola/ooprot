package com.github.fpetrola.ooprot.rules.design;

import java.util.List;
import java.util.stream.Stream;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;

/**
 * Un concepto sin estado que recibe todo como valores sueltos ({@code STATELESS_CONCEPT}): una clase sin
 * supertipos ni campos de instancia usados con un mensaje de instancia cuyos parámetros usados no son objetos
 * del dominio. Un campo que ningún método lee y un parámetro que el cuerpo no nombra son adorno y no cuentan
 * (E-077). Un coordinador sin estado que recibe un objeto del dominio (el {@code Cajero} que cobra un
 * {@code Carrito}) no lo es; si junta los datos de dos o más objetos del dominio que recibe, se parece a un
 * Service renombrado y pide revisión humana ({@code STATELESS_COORDINATOR}, D-072).
 */
final class StatelessConcept {

    private final InspectedType type;
    private final TypeDeclaration<?> declared;

    StatelessConcept(InspectedType type, TypeDeclaration<?> declared) {
        this.type = type;
        this.declared = declared;
    }

    boolean isCalculator() {
        return isStatelessConcept() && instanceMethods().anyMatch(method -> {
            List<Parameter> used = usedParameters(method);
            return !used.isEmpty() && used.stream().noneMatch(this::isDomainObject);
        });
    }

    /** Si algún mensaje de instancia le manda mensajes a dos o más objetos del dominio distintos que recibe. */
    boolean isCoordinatorOfSeveral() {
        return isStatelessConcept() && instanceMethods().anyMatch(method -> usedParameters(method).stream()
                .filter(this::isDomainObject)
                .filter(parameter -> receivesMessagesIn(method, parameter.getNameAsString()))
                .count() >= 2);
    }

    private boolean isStatelessConcept() {
        if (!(declared instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()
                || !declaration.getExtendedTypes().isEmpty() || !declaration.getImplementedTypes().isEmpty()
                || new DeclaredStereotype(declared).stereotype() != Stereotype.CONCEPT) {
            return false;
        }
        return declared.getFields().stream().filter(field -> !field.isStatic())
                .flatMap(field -> field.getVariables().stream())
                .noneMatch(variable -> isReadByAMethod(variable.getNameAsString()));
    }

    private Stream<MethodDeclaration> instanceMethods() {
        return declared.getMethods().stream().filter(method -> !method.isStatic() && method.getBody().isPresent());
    }

    private boolean isReadByAMethod(String field) {
        return instanceMethods().anyMatch(method -> !method.findAll(NameExpr.class,
                        name -> name.getNameAsString().equals(field)).isEmpty()
                || !method.findAll(FieldAccessExpr.class, access -> access.getScope().isThisExpr()
                        && access.getNameAsString().equals(field)).isEmpty()
                || referencedByAMethodReference(method, field));
    }

    /**
     * {@code campo::mensaje}: JavaParser deja el receptor ambiguo como {@code TypeExpr}, así que se compara por nombre
     * (revisión de la Fase 9a). {@code this.campo::mensaje} es un {@code FieldAccessExpr} y ya cuenta.
     */
    private static boolean referencedByAMethodReference(MethodDeclaration method, String name) {
        return !method.findAll(com.github.javaparser.ast.expr.MethodReferenceExpr.class,
                reference -> reference.getScope().toString().equals(name)).isEmpty();
    }

    private static List<Parameter> usedParameters(MethodDeclaration method) {
        return method.getParameters().stream().filter(parameter -> !method.getBody().orElseThrow()
                .findAll(NameExpr.class, name -> name.getNameAsString().equals(parameter.getNameAsString())).isEmpty()
                || referencedByAMethodReference(method, parameter.getNameAsString()))
                .toList();
    }

    private static boolean receivesMessagesIn(MethodDeclaration method, String parameter) {
        return !method.findAll(MethodCallExpr.class, call -> call.getScope()
                .filter(scope -> scope.isNameExpr() && scope.asNameExpr().getNameAsString().equals(parameter))
                .isPresent()).isEmpty();
    }
    /** Si el parámetro es un objeto del dominio (un tipo declarado en la foto); los del JDK son valores sueltos. */
    private boolean isDomainObject(Parameter parameter) {
        if (!parameter.getType().isClassOrInterfaceType()) {
            return false;
        }
        return type.resolved(parameter, () -> parameter.getType().resolve().asReferenceType().getTypeDeclaration()
                .flatMap(declaration -> declaration.toAst()).isPresent());
    }
}
