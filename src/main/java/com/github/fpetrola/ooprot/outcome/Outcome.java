package com.github.fpetrola.ooprot.outcome;

/**
 * Resultado de ejecutar una operación del protocolo. Cada variante sabe representarse sobre un
 * {@link ResponseWriter}, así el adaptador de protocolo no necesita preguntar de que tipo es.
 */
public sealed interface Outcome permits Ok, Applied, Recorded, Rejected, ServerFault {

    <T> T renderOn(ResponseWriter<T> writer);
}
