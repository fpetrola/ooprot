package com.github.fpetrola.ooprot.operation.query;

import java.util.List;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * Encuentra problemas de diseño en una clase de la foto. Es el punto donde {@code smells} se conecta
 * con el motor de reglas: en la Fase 2 no hay detectores (ninguna regla existe todavía) y
 * {@code smells} responde {@code smells: []}; desde la Fase 3 el conjunto de reglas activas se
 * presenta como un detector (D-041). Una regla solo mira la foto y la config (D-006).
 */
@FunctionalInterface
public interface SmellDetector {

    /** Los hallazgos en la clase dada, que está en la foto. Para fallar cerrado, lanza un rechazo. */
    List<Smell> detectIn(ClassName name, DomainSnapshot snapshot);
}
