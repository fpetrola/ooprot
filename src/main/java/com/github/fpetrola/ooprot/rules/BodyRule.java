package com.github.fpetrola.ooprot.rules;

import java.util.List;

/**
 * Una regla que mira el código de un miembro: un método, un constructor, un bloque o un inicializador
 * de campo, de la clase o de sus tipos anidados, con las clases anónimas y locales que declare.
 */
public interface BodyRule extends Rule {

    List<Violation> check(CodeBody body);
}
