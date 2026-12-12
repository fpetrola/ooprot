package com.github.fpetrola.ooprot.operation;

import com.github.fpetrola.ooprot.outcome.Outcome;

/** Una operación OOP del protocolo: la única forma de leer o modificar el dominio gobernado. */
public interface Operation {

    boolean answersTo(String name);

    <T> T describeOn(OperationDescriber<T> describer);

    Outcome execute(OperationRequest request);
}
