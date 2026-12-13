package com.github.fpetrola.ooprot.evasiones;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * El espejo de {@link LeaksAbiertosTest} en el build por defecto (arrastre de la revisión de la Fase 6): cada escenario
 * de una entrada {@code REPRODUCIDA} o {@code REABIERTA} (y el "Escenario abierto" de una {@code PARCIAL}) tiene que
 * seguir en rojo. Si un cambio cierra un leak sin querer, o el escenario deja de reproducirlo, este test falla y pide
 * actualizar {@code wiki/EVASIONS.md}. Así "rojo exactamente en los abiertos" es automático.
 */
class LeaksSiguenAbiertosTest {

    @TestFactory
    Stream<DynamicTest> cadaLeakAbiertoSigueReproduciendose() {
        return EscenariosDelLaboratorio.runner().testsQueSiguenEnRojo(CatalogoDeEvasiones.leer().escenariosAbiertos());
    }
}
