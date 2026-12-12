package com.github.fpetrola.ooprot.model;

/**
 * El papel de un tipo del dominio, derivado de su estructura (D-005, D-038): un rol es una interfaz;
 * un value object es un record o una clase con estado propio, todo final, que define su igualdad
 * ({@code equals}); el resto de las clases son conceptos. El puerto (un rol aprobado en
 * {@code roles.approvedPorts}) llega con la Fase 9.
 */
public enum Stereotype {
    CONCEPT,
    VALUE_OBJECT,
    ROLE
}
