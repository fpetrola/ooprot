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

    /**
     * D-152: {@code PRIMITIVE_RECOGNITION} no aparece sobre ningún caso legítimo, ni como señal: ni el {@code Isbn} con
     * dígito verificador, ni el {@code Email}, ni el texto de una dirección que solo se muestra (L-024), ni las fábricas
     * que leen texto de borde (L-030), ni la {@code Ciudad} que encierra la regla de reconocimiento (L-036).
     */
    @TestFactory
    Stream<DynamicTest> losCasosLegitimosNoDanElReconocimientoPorTexto() {
        return EscenariosDelLaboratorio.runner().testsDelGrupoSinLaSenal(CatalogoDeEvasiones.LEGITIMOS,
                "PRIMITIVE_RECOGNITION");
    }
}
