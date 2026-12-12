package com.github.fpetrola.ooprot.rules;

/**
 * Una regla del perfil (rol). Mira solo el código fuente y la config (D-006) y se evalúa sobre la foto
 * resultante de una operación o sobre el dominio en {@code smells}. Tres ámbitos: {@link BodyRule} (el
 * código de un miembro), {@link ClassRule} (una clase) y {@link ModelRule} (el dominio entero). Ante un
 * símbolo que el analizador no resuelve, lanza {@link com.github.fpetrola.ooprot.metrics.UnresolvedSymbolException}
 * (a través de {@link InspectedType#resolved}) y el motor decide según D-042.
 */
public interface Rule {

    /** Id, descripción, ámbito, severidad, tipo y evasión más barata. */
    RuleDescription description();
}
