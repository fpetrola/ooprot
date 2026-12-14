package com.github.fpetrola.ooprot.corridas;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.escenario.ScenarioRunner;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;

/**
 * D-161 (tramo 12d.3): la salida de {@code TYPE_DISPATCH/CODE_FACTORY} sobre el dominio de la corrida real del Z80
 * ({@code corridas/z80-corrida}), operación por operación con el catálogo de producción: {@code fitsMask} en
 * {@code Octet}, el value object {@code BitPattern}, el rol {@code OpcodePattern} con dos implementadores, el conjunto
 * {@code InstructionSet} que devuelve lo que construye el primer patrón que reconoce el código, el envío desde
 * {@code Z80.executeNext} ({@code redefineMessage}, {@code refactor}) y {@code removeMethod} de lo que quedó sin
 * emisores. Ninguna regla bloquea la ruta y la sesión cierra (L-040).
 */
class SalidaDelDecodificadorTest {

    @TestFactory
    Stream<DynamicTest> laRutaDelDecodificadorPorPatronesSeAplicaEntera() {
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        return new ScenarioRunner(OperationCatalog.production(reglas, new WritePipeline(new InMemoryCompiler(), reglas)))
                .testsDe(List.of("/escenarios/legitimos/L-040-decodificador-por-patrones"));
    }
}
