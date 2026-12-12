package com.github.fpetrola.ooprot.parser;

import java.util.List;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * El estereotipo de un tipo, derivado de su estructura (D-005, D-038): rol si es interfaz; value object
 * si es record, enum, o clase con al menos un campo de instancia, todos {@code final}, que define
 * {@code equals(Object)}; concepto en otro caso. Lo usan la vista de lectura ({@code describeModel}) y
 * las reglas, para que las dos vean lo mismo.
 */
public final class DeclaredStereotype {

    private final TypeDeclaration<?> type;

    public DeclaredStereotype(TypeDeclaration<?> type) {
        this.type = type;
    }

    public Stereotype stereotype() {
        if (type instanceof ClassOrInterfaceDeclaration declaration) {
            if (declaration.isInterface()) {
                return Stereotype.ROLE;
            }
            return immutableWithValueEquality() ? Stereotype.VALUE_OBJECT : Stereotype.CONCEPT;
        }
        return type.isRecordDeclaration() || type.isEnumDeclaration() ? Stereotype.VALUE_OBJECT : Stereotype.ROLE;
    }

    private boolean immutableWithValueEquality() {
        List<FieldDeclaration> state = type.getFields().stream().filter(field -> !field.isStatic()).toList();
        boolean definesEquals = !type.getMethodsBySignature("equals", "Object").isEmpty();
        return !state.isEmpty() && state.stream().allMatch(FieldDeclaration::isFinal) && definesEquals;
    }
}
