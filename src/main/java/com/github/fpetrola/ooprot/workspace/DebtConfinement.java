package com.github.fpetrola.ooprot.workspace;

/**
 * El miembro de una clase al que un cambio confina la deuda anterior (D-156): la clase por nombre calificado y el
 * miembro como lo nombran las reglas ({@code selector/aridad}).
 */
public record DebtConfinement(String qualifiedClass, String member) {
}
