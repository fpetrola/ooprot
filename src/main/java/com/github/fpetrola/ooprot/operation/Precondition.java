package com.github.fpetrola.ooprot.operation;

import java.util.Optional;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * Una condición que la foto tiene que cumplir para que una operación tenga sentido (la clase
 * existe, el nombre está libre...). Depende de los argumentos de la operación; por eso es
 * precondición y no regla (D-006). Si no se cumple, devuelve un {@code PRECONDITION_FAILED} con su subcódigo.
 */
@FunctionalInterface
public interface Precondition<I> {

    Optional<Rejection> verify(I intent, DomainSnapshot snapshot);
}
