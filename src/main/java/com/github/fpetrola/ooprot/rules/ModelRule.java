package com.github.fpetrola.ooprot.rules;

import java.util.List;

/** Una regla que mira el dominio entero (nombres repetidos; en la Fase 9, roles con un solo implementador). */
public interface ModelRule extends Rule {

    List<Violation> check(List<InspectedType> model);
}
