package com.github.fpetrola.ooprot.evasiones;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestFactory;

/**
 * Los leaks abiertos (plan, §8.4): los escenarios de las entradas {@code REPRODUCIDA} (y la parte abierta de las
 * {@code PARCIAL}) de {@code wiki/EVASIONS.md}. Cada escenario espera el rechazo que el protocolo todavía no da, así
 * que esta suite está en rojo a propósito: es la lista de trabajo pendiente, ejecutable. Surefire la excluye por
 * defecto; se corre con {@code mvn test -Dgroups=leak-abierto}. Cuando una regla cierra un leak, su escenario se pone
 * verde y la entrada pasa a {@code BLOQUEADA} (y el escenario, a {@link EvasionesBloqueadasTest}).
 */
@Tag("leak-abierto")
class LeaksAbiertosTest {

    @TestFactory
    Stream<DynamicTest> losLeaksAbiertosTodaviaPasan() {
        return EscenariosDelLaboratorio.runner().testsDe(CatalogoDeEvasiones.leer().escenariosAbiertos());
    }
}
