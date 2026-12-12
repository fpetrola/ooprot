package com.github.fpetrola.ooprot.rules.body;

import java.util.Optional;

import com.github.fpetrola.ooprot.metrics.StaticType;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.fpetrola.ooprot.rules.TypeList;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Lo que la Ley de Deméter necesita saber del tipo estático de un receptor: si es un objeto del dominio
 * (concepto o rol), si tolera extraños (value objects, tipos del JDK de la lista {@code fluentTypes},
 * primitivos, arreglos, variables de tipo) y si es fluido (sus mensajes propagan la procedencia del
 * receptor). Toda resolución falla cerrado en el código evaluado (D-042).
 */
final class ReceiverTypes {

    private final CodeBody body;
    private final TypeList fluentTypes;

    ReceiverTypes(CodeBody body, TypeList fluentTypes) {
        this.body = body;
        this.fluentTypes = fluentTypes;
    }

    /**
     * El tipo estático de una expresión ({@link StaticType}); el comodín o la restricción que el solver
     * infiere para el parámetro de una lambda ({@code ? super Libro}) se reemplaza por su cota.
     */
    ResolvedType typeOf(Expression expression) {
        ResolvedType type = body.resolved(expression, () -> new StaticType(expression).resolve());
        if (type.isConstraint()) {
            return type.asConstraintType().getBound();
        }
        return type.isWildcard() && type.asWildcard().isBounded() ? type.asWildcard().getBoundedType() : type;
    }

    /** Si a un objeto de este tipo se le puede hablar aunque sea un extraño. */
    boolean toleratesStrangers(ResolvedType type) {
        if (!type.isReferenceType()) {
            return true;
        }
        Optional<TypeDeclaration<?>> domainType = domainDeclarationOf(type);
        if (domainType.isPresent()) {
            return new DeclaredStereotype(domainType.get()).stereotype() == Stereotype.VALUE_OBJECT;
        }
        return body.resolved(() -> fluentTypes.containsTypeOrAncestorOf(type.asReferenceType()));
    }

    /** Si el tipo es de un concepto o rol del dominio (tiene fuente en la foto) que no es value object. */
    boolean isDomainObject(ResolvedType type) {
        return type.isReferenceType() && domainDeclarationOf(type)
                .filter(declaration -> new DeclaredStereotype(declaration).stereotype() != Stereotype.VALUE_OBJECT)
                .isPresent();
    }

    /** Si el tipo es del dominio (tiene fuente en la foto). */
    boolean isDomain(ResolvedType type) {
        return type.isReferenceType() && domainDeclarationOf(type).isPresent();
    }

    /** Si sus mensajes propagan la procedencia del receptor (streams, colecciones, {@code Optional}...). */
    boolean isFluent(ResolvedType type) {
        return type.isReferenceType() && domainDeclarationOf(type).isEmpty()
                && body.resolved(() -> fluentTypes.containsTypeOrAncestorOf(type.asReferenceType()));
    }

    private Optional<TypeDeclaration<?>> domainDeclarationOf(ResolvedType type) {
        return body.resolved(() -> type.asReferenceType().getTypeDeclaration())
                .flatMap(declaration -> body.resolved(declaration::toAst))
                .filter(TypeDeclaration.class::isInstance)
                .map(node -> (TypeDeclaration<?>) node);
    }

    @Override
    public String toString() {
        return body.toString();
    }
}
