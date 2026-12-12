package com.github.fpetrola.ooprot.workspace;

import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Examina la declaración de un tipo de la foto (con sus símbolos resueltos contra la foto y el JDK)
 * y responde algo sobre ella: sus métricas, sus violaciones. Así {@code metrics} y {@code rules} leen
 * el AST sin conocer el workspace, y el workspace no los conoce a ellos (D-034).
 *
 * <p>El inspector recibe la declaración viva de la foto: no debe modificarla. Para proponer cambios
 * están {@link DomainSnapshot#newClass} y {@link DomainSnapshot#edit}, que trabajan sobre copias.
 */
@FunctionalInterface
public interface TypeInspector<T> {

    T inspect(TypeDeclaration<?> type);
}
