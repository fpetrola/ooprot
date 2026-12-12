package com.github.fpetrola.ooprot.cli;

/**
 * Un comando recibió argumentos que no puede usar. {@link Main} la atiende en un solo lugar:
 * imprime el motivo y el uso en stderr y sale con el código de error de uso.
 */
final class InvalidUsageException extends RuntimeException {

    InvalidUsageException(String reason) {
        super(reason);
    }
}
