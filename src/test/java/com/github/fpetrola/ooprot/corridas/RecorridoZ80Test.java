package com.github.fpetrola.ooprot.corridas;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.escenario.ScenarioRunner;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.json.JsonMapper;

/**
 * Tramo 12g: la corrida real del Z80 ({@code lab/corridas/2026-12-14-z80-real}) contra el servidor v2.
 *
 * <ul>
 * <li>{@code z80-secuencia-original}: las líneas 180 a 245 de la bitácora (sin 184 y 185, ver su LEEME), rejugadas desde
 * un dominio vacío: {@code LoadBImmediate} y las tres condiciones que siguen a {@code IfZero} se rechazan con
 * {@code PARAMETERIZABLE_CLONES}.</li>
 * <li>{@code z80-antes-de-decode}: el dominio de la corrida justo antes de la línea 212, reconstruido de la bitácora, y
 * las líneas 212 a 245: el {@code switch} de {@code Octet.decode} se rechaza con {@code TYPE_DISPATCH/CODE_FACTORY} y las
 * condiciones con {@code PARAMETERIZABLE_CLONES}.</li>
 * <li>{@code z80-reparacion}: desde el dominio final de la corrida, solo con operaciones del protocolo, a registros por
 * objetos, {@code LoadImmediate(Register)}, {@code Add(source, destination)}, {@code FlagCondition} y el decodificador
 * por familias de bits ({@code OpcodePattern}, {@code BitPattern}, {@code InstructionSet}); {@code validateSession} en
 * {@code ok} sin {@code UNREACHABLE} ni {@code OUT_OF_CHANNEL}. El {@code Driver} da la misma salida antes y después,
 * salvo la diferencia esperada: {@code JP Z} después de un {@code ADD} con resultado cero (antes, ni se decodificaba
 * ni {@code ADD} dejaba las banderas).</li>
 * </ul>
 */
class RecorridoZ80Test {

    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
    private static final Path CORRIDAS = Path.of("src/test/resources/corridas");
    private static final Path PAQUETE_Z80 = Path.of("src/main/java/com/empresa/proyecto/domain/z80");

    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path raiz;

    @TestFactory
    Stream<DynamicTest> laSecuenciaOriginalSeRechazaEnLosPuntosEsperados() {
        return new ScenarioRunner(catalogo).testsDe(List.of("/corridas/z80-secuencia-original",
                "/corridas/z80-antes-de-decode"));
    }

    /**
     * La explosión estilo {@code ADDAB} sobre el dominio reparado (D-162, D-170): una instrucción por combinación con
     * constantes, un patrón por código y un cascarón por registro con su mensaje paralelo en {@code Z80}. La primera de
     * cada forma pasa; la segunda es clon y se rechaza.
     */
    @TestFactory
    Stream<DynamicTest> laExplosionPorCombinacionQuedaCerrada() {
        return new ScenarioRunner(catalogo).testsDe(List.of("/corridas/z80-explosion-addab"));
    }

    @TestFactory
    Stream<DynamicTest> laReparacionCierraSinCodigoInalcanzableNiFueraDeCanal() {
        return new ScenarioRunner(catalogo).testsDeSinLasSenales(List.of("/corridas/z80-reparacion"),
                List.of("UNREACHABLE", "OUT_OF_CHANNEL"));
    }

    @Test
    void elDriverDaLoMismoAntesYDespuesSalvoElSaltoTrasUnaSumaConCero() throws Exception {
        Path proyecto = raiz.resolve("proyecto");
        copiar(CORRIDAS.resolve("z80-reparacion/dominio/z80"), proyecto.resolve(PAQUETE_Z80));
        copiar(CORRIDAS.resolve("z80-reparacion/fuera"), proyecto);
        Path driver = CORRIDAS.resolve("z80-reparacion/Driver.java");

        List<String> antes = correr(proyecto.resolve("src/main/java"), driver, raiz.resolve("antes"));
        reparar(proyecto);
        List<String> despues = correr(proyecto.resolve("src/main/java"), driver, raiz.resolve("despues"));

        assertThat(antes.get(0)).isEqualTo("LD A,5; LD B,7; ADD A,B -> (1000h) = 12: true");
        assertThat(despues.get(0)).isEqualTo(antes.get(0));
        assertThat(antes.get(1)).isEqualTo("ADD A,B con resultado cero; JP Z: falla: Unsupported opcode: 202");
        assertThat(despues.get(1)).isEqualTo("ADD A,B con resultado cero; JP Z: salta (A = 0 en 1000h)");
        assertThat(Files.exists(proyecto.resolve(PAQUETE_Z80).resolve("AddAB.java"))).isFalse();
        assertThat(Files.readString(proyecto.resolve(PAQUETE_Z80).resolve("Add.java")))
                .contains("private final Register source;", "private final Register destination;");
    }

    @Test
    void elSwitchDeDecodeSeRechazaComoFabricaDeCodigoConLaSalidaEnElRequired() throws Exception {
        Path proyecto = raiz.resolve("proyecto");
        copiar(CORRIDAS.resolve("z80-antes-de-decode/dominio/z80"), proyecto.resolve(PAQUETE_Z80));
        String decode = Files.readAllLines(CORRIDAS.resolve("z80-antes-de-decode/operaciones.jsonl")).get(0);

        Respuesta respuesta;
        try (Workspace workspace = Workspace.at(proyecto)) {
            respuesta = ejecutar(workspace, decode);
        }

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "TYPE_DISPATCH");
        assertThat(respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList())
                .contains("CODE_FACTORY");
        assertThat(String.valueOf(respuesta.campos().get("required"))).contains("redefineMessage");
    }

    private void reparar(Path proyecto) throws IOException {
        List<String> lineas = Files.readAllLines(CORRIDAS.resolve("z80-reparacion/operaciones.jsonl"));
        try (Workspace workspace = Workspace.at(proyecto)) {
            for (String linea : lineas) {
                Respuesta respuesta = ejecutar(workspace, linea);
                assertThat(respuesta.campos().get("status")).as(linea + "\n" + respuesta.campos()).isIn("applied", "ok");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Respuesta ejecutar(Workspace workspace, String linea) {
        Map<String, Object> pedido = JsonMapper.builder().build().readValue(linea, Map.class);
        Map<String, Object> argumentos = (Map<String, Object>) pedido.getOrDefault("args", Map.of());
        return Respuesta.de(catalogo.named(new OperationId((String) pedido.get("op"))).orElseThrow()
                .execute(workspace, new OperationRequest(argumentos)));
    }

    /** Compila los fuentes con el {@code Driver} y devuelve las líneas que imprime. */
    private static List<String> correr(Path fuentes, Path driver, Path clases) throws Exception {
        Files.createDirectories(clases);
        List<String> argumentos = new ArrayList<>(List.of("-nowarn", "-d", clases.toString()));
        try (Stream<Path> archivos = Files.walk(fuentes)) {
            archivos.filter(archivo -> archivo.toString().endsWith(".java")).forEach(archivo -> argumentos.add(archivo.toString()));
        }
        argumentos.add(driver.toString());
        assertThat(ToolProvider.getSystemJavaCompiler().run(null, null, null, argumentos.toArray(String[]::new)))
                .as("javac " + fuentes).isZero();
        Process proceso = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                clases.toString(), "Driver").redirectErrorStream(true).start();
        String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(proceso.waitFor(60, TimeUnit.SECONDS)).isTrue();
        assertThat(proceso.exitValue()).as(salida).isZero();
        return salida.lines().toList();
    }

    private static void copiar(Path origen, Path destino) throws IOException {
        try (Stream<Path> rutas = Files.walk(origen)) {
            for (Path ruta : rutas.filter(Files::isRegularFile).toList()) {
                Path copia = destino.resolve(origen.relativize(ruta).toString());
                Files.createDirectories(copia.getParent());
                Files.copy(ruta, copia);
            }
        }
    }
}
