package com.github.fpetrola.ooprot.operation;

/**
 * Publica una {@link WriteOperation} como {@link Operation} del catálogo: la ejecución pasa siempre por el
 * pipeline de escritura completo (D-025, D-060). Lo implementa el pipeline; el catálogo no lo conoce.
 */
public interface WritePublisher {

    <I> Operation publish(WriteOperation<I> write);
}
