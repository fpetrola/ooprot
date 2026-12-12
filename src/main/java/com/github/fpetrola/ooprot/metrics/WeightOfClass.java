package com.github.fpetrola.ooprot.metrics;

import java.util.List;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * WOC (D-036): métodos públicos que no son accesores sobre miembros públicos (métodos públicos, campos
 * públicos que no son constantes {@code static final} y accesores implícitos de un record). En una
 * interfaz, todo método no privado es público y sus campos son constantes.
 */
final class WeightOfClass {

    private final TypeDeclaration<?> type;

    WeightOfClass(TypeDeclaration<?> type) {
        this.type = type;
    }

    Ratio ratio() {
        boolean isInterface = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
        List<MethodDeclaration> publicMethods = type.getMethods().stream()
                .filter(method -> method.isPublic() || isInterface && !method.isPrivate())
                .toList();
        long publicFields = isInterface ? 0 : type.getFields().stream()
                .filter(FieldDeclaration::isPublic)
                .filter(field -> !(field.isStatic() && field.isFinal()))
                .mapToLong(field -> field.getVariables().size())
                .sum();
        int functional = (int) publicMethods.stream().filter(method -> !new Accessor(method).isAccessor()).count();
        return Ratio.of(functional, publicMethods.size() + (int) publicFields + implicitAccessors());
    }

    /** Los accesores implícitos de un record (públicos, no funcionales): un componente sin método explícito que lo lea. */
    private int implicitAccessors() {
        if (!(type instanceof RecordDeclaration record)) {
            return 0;
        }
        return (int) record.getParameters().stream()
                .filter(component -> record.getMethodsBySignature(component.getNameAsString()).isEmpty())
                .count();
    }
}
