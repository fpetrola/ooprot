package com.github.fpetrola.ooprot.workspace;

import java.util.Map;

/** Compila los fuentes de una foto del dominio. La foto se entrega a sí misma ({@link DomainSnapshot#compileWith}). */
@FunctionalInterface
public interface SnapshotCompiler<T> {

    /**
     * @param javaRelease versión de Java del dominio
     * @param sourcesByQualifiedName texto de cada fuente, por el nombre calificado de su tipo principal
     */
    T compile(int javaRelease, Map<String, String> sourcesByQualifiedName);
}
