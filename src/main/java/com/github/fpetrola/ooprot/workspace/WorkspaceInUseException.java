package com.github.fpetrola.ooprot.workspace;

/**
 * Otro {@code serve} (en este proceso o en otro) tiene abierto el mismo workspace: su candado de
 * {@code .oop-protocol/serve.lock} está tomado. Abrirlo de nuevo podría barrer los restos de un
 * commit en curso del primero (D-033, D-037).
 */
public final class WorkspaceInUseException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    WorkspaceInUseException(String message) {
        super(message);
    }
}
