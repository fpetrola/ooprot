package com.github.fpetrola.ooprot.rules;

import java.util.List;

/** Una regla que mira una clase del dominio entera (su nombre, su responsabilidad, sus colaboradores...). */
public interface ClassRule extends Rule {

    List<Violation> check(InspectedType type);
}
