package com.github.fpetrola.ooprot.evasiones;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Tramo 8a (plan, 8.6): cada regla en {@code error} trae un escenario de salida, donde aplicar lo que pide el
 * {@code required} da {@code applied}. Los de una clase nueva viven en el escenario de la evasión que la regla cierra
 * (E-009, E-010, E-012); los de la deuda anterior, que necesitan un dominio inicial escrito antes de la regla, en
 * {@code escenarios/reglas/<REGLA>/salda-*}. Corren con el catálogo de producción, como el jar.
 */
class EscenariosDeSalidaTest {

    @TestFactory
    Stream<DynamicTest> laDeudaDeTypeDispatchTieneSalida() {
        return EscenariosDelLaboratorio.runner().testsDelGrupo("/escenarios/reglas/TYPE_DISPATCH");
    }

    /** Tramo 8b: las formas nuevas de {@code PRECONDITION_FAILED/ACCESSOR} (D-148) tienen salida. */
    @TestFactory
    Stream<DynamicTest> lasFormasNuevasDeAccessorTienenSalida() {
        return EscenariosDelLaboratorio.runner().testsDelGrupo("/escenarios/reglas/ACCESSOR");
    }

    /** D-152 y D-153: la deuda de {@code PRIMITIVE_RECOGNITION} se salda con {@code replacePrimitiveWithObject}. */
    @TestFactory
    Stream<DynamicTest> laDeudaDeReconocimientoPorTextoTieneSalida() {
        return EscenariosDelLaboratorio.runner().testsDelGrupo("/escenarios/reglas/PRIMITIVE_RECOGNITION");
    }

    /**
     * Tramo 8g: la salida de las reglas en {@code error} anteriores a la Fase 8, cuyos escenarios de la Fase 3 solo
     * fijaban el rechazo (los recorre {@link SalidaDeCadaReglaEnErrorTest}).
     */
    @TestFactory
    Stream<DynamicTest> lasReglasEnErrorAnterioresTienenSalida() {
        return EscenariosDelLaboratorio.runner().testsDelGrupo("/escenarios/salidas");
    }
}
