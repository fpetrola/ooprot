package com.github.fpetrola.ooprot.workspace;

import java.util.List;

import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Examina todas las declaraciones de tipos principales de la foto a la vez (con sus símbolos
 * resueltos) y responde algo sobre el dominio entero: las violaciones de las reglas de modelo (un
 * nombre simple repetido, un rol con un solo implementador). Es el {@link TypeInspector} del dominio
 * completo; tampoco debe modificar las declaraciones.
 */
@FunctionalInterface
public interface ModelInspector<T> {

    T inspect(List<TypeDeclaration<?>> types);
}
