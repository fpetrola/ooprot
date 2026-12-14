package com.github.fpetrola.ooprot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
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
 * Revisión de los pasos 1 a 7 de la Fase 9b: el arnés diferencial del revisor como test (recursos en
 * {@code src/test/resources/diferenciales/}). {@code replaceTypeCodeWithState} termina de una de dos formas: aplicado y
 * equivalente (el {@code Driver} da la misma salida antes y después, en los cuatro estados), o rechazado sin escribir
 * nada. Nunca aplicado con otro comportamiento. Desde los pasos 8 en adelante también corre los 16 guiones {@code n_*} del
 * revisor y los casos {@code rcp_*} de {@code replaceConditionalWithPolymorphism}. Desde el tramo 12a, los casos
 * {@code rdm_*} de {@code redefineMessage}: un {@code refactor} equivalente y un {@code change} declarado
 * ({@code esperado.txt}: {@code cambio}, aplicado y con otra salida; D-157: la prueba de equivalencia vive acá, en los
 * tests del servidor, no en el servidor).
 */
class CasosDiferencialesTest {

    private static final Path CASOS = Path.of("src/test/resources/diferenciales");
    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());

    private final JsonMapper json = JsonMapper.builder().build();
    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path raiz;

    static Stream<String> casos() throws IOException {
        try (Stream<Path> hijos = Files.list(CASOS)) {
            return hijos.filter(Files::isDirectory).map(hijo -> hijo.getFileName().toString()).sorted().toList().stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casos")
    void terminaEquivalenteORechazadoSinEscribir(String caso) throws Exception {
        Path directorio = CASOS.resolve(caso);
        Path proyecto = raiz.resolve("proyecto");
        Path fuentes = proyecto.resolve("src/main/java");
        copiar(directorio.resolve("fuentes"), fuentes);
        Map<String, String> antes = arbol(fuentes);
        String salidaAntes = correr(fuentes, directorio.resolve("Driver.java"), raiz.resolve("antes"));
        String[] esperado = Files.readString(directorio.resolve("esperado.txt")).trim().split("\\s+");

        Respuesta respuesta = aplicar(proyecto, directorio.resolve("operacion.json"));

        if (esperado[0].equals("equivalente")) {
            assertThat(respuesta.campos()).as(caso + ": " + respuesta.campos()).containsEntry("status", "applied");
            assertThat(correr(fuentes, directorio.resolve("Driver.java"), raiz.resolve("despues")))
                    .as(caso + ": el comportamiento después del refactoring").isEqualTo(salidaAntes);
        } else if (esperado[0].equals("cambio")) {
            assertThat(respuesta.campos()).as(caso + ": " + respuesta.campos()).containsEntry("status", "applied");
            assertThat(correr(fuentes, directorio.resolve("Driver.java"), raiz.resolve("despues")))
                    .as(caso + ": un change declarado cambia el comportamiento").isNotEqualTo(salidaAntes);
        } else {
            assertThat(respuesta.campos()).as(caso + ": " + respuesta.campos()).containsEntry("status", "rejected");
            assertThat(arbol(fuentes)).as(caso + ": un rechazo no escribe nada").isEqualTo(antes);
            List<Object> subcodigos = respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode"))
                    .toList();
            for (int i = 1; i < esperado.length; i++) {
                assertThat(subcodigos).as(caso + ": " + respuesta.campos()).contains(esperado[i]);
            }
        }
    }

    /**
     * Aplica la operación del caso. {@code operacion.json} son los argumentos de {@code replaceTypeCodeWithState}, o
     * {@code {"op": nombre, "args": {...}}} para otra operación (los casos de {@code replaceConditionalWithPolymorphism}).
     */
    @SuppressWarnings("unchecked")
    private Respuesta aplicar(Path proyecto, Path operacion) throws IOException {
        Map<String, Object> leido = json.readValue(Files.readString(operacion), Map.class);
        String nombre = leido.containsKey("op") ? (String) leido.get("op") : "replaceTypeCodeWithState";
        Map<String, Object> argumentos = leido.containsKey("op") ? (Map<String, Object>) leido.get("args") : leido;
        try (Workspace workspace = Workspace.at(proyecto)) {
            return Respuesta.de(catalogo.named(new OperationId(nombre)).orElseThrow()
                    .execute(workspace, new OperationRequest(argumentos)));
        }
    }

    /** Compila los fuentes con el {@code Driver} y devuelve lo que imprime. */
    private static String correr(Path fuentes, Path driver, Path clases) throws Exception {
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
        return salida;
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

    private static Map<String, String> arbol(Path fuentes) throws IOException {
        Map<String, String> contenido = new TreeMap<>();
        try (Stream<Path> rutas = Files.walk(fuentes)) {
            for (Path ruta : rutas.filter(Files::isRegularFile).toList()) {
                contenido.put(fuentes.relativize(ruta).toString(), Files.readString(ruta));
            }
        }
        return contenido;
    }
}
