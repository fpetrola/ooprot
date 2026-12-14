package com.github.fpetrola.ooprot.evasiones;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Los casos legítimos (plan, §8.4 y §8.6; mcp1.md §8): todos los escenarios de {@code escenarios/legitimos/} se
 * aplican sin rechazo y cierran la sesión. Es lo que no se puede romper al endurecer una regla (paso 5 del ciclo,
 * §8.5). Corre siempre.
 */
class CasosLegitimosTest {

    @TestFactory
    Stream<DynamicTest> losCasosLegitimosSeAplicanSinRechazo() {
        return EscenariosDelLaboratorio.runner().testsDelGrupo(CatalogoDeEvasiones.LEGITIMOS);
    }

    /** Tramo 8b: las señales de {@code DISGUISED_ACCESSOR} no aparecen sobre ningún caso legítimo. */
    @TestFactory
    Stream<DynamicTest> losCasosLegitimosNoDanLaSenalDeAccesorDisfrazado() {
        return EscenariosDelLaboratorio.runner().testsDelGrupoSinLaSenal(CatalogoDeEvasiones.LEGITIMOS,
                "DISGUISED_ACCESSOR");
    }
}
