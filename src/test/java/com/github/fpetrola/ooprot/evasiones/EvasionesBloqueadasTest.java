package com.github.fpetrola.ooprot.evasiones;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Las evasiones que el protocolo ya bloquea (plan, §8.4): los escenarios de {@code escenarios/evasiones/} que nombra
 * el campo "Escenario de regresión" de una entrada {@code BLOQUEADA} o {@code PARCIAL} de {@code wiki/EVASIONS.md}.
 * Corre siempre; si uno se pone rojo, una evasión cerrada se reabrió.
 */
class EvasionesBloqueadasTest {

    @TestFactory
    Stream<DynamicTest> lasEvasionesBloqueadasSiguenBloqueadas() {
        return EscenariosDelLaboratorio.runner().testsDe(CatalogoDeEvasiones.leer().escenariosBloqueados());
    }
}
