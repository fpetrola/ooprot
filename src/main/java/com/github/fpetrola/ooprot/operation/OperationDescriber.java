package com.github.fpetrola.ooprot.operation;

/**
 * Recibe la descripción pública de una {@link Operation} (nombre, propósito y parámetros) y
 * produce con ella lo que necesite quien la pide, por ejemplo una herramienta MCP.
 */
@FunctionalInterface
public interface OperationDescriber<T> {

    T describe(String name, String description, ParameterSpec parameters);
}
