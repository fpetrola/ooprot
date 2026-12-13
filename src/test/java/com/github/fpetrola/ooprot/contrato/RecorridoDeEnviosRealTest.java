package com.github.fpetrola.ooprot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * El caso real de envíos rejugado (Fase 9b, 9b.7): los tres escenarios desde el dominio de la corrida y las dos
 * comparaciones con L-017. Desde el {@code EstadoEnvio} entero, {@code removeMethod} de {@code estaEn} más una sola
 * llamada a {@code replaceTypeCodeWithState} dejan la forma de L-017 (salvo los selectores, que son los de la corrida:
 * P-23) y el dominio se comporta igual que antes ante las mismas secuencias de mensajes.
 */
class RecorridoDeEnviosRealTest {

    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
    private static final Path RECORRIDOS = Path.of("src/test/resources/escenarios/recorridos");
    private static final Path LEGITIMOS = Path.of("src/test/resources/escenarios/legitimos");
    private static final List<String> ESTADO = List.of("EstadoEnvio", "Asignado", "Retirado", "EnCamino", "Entregado",
            "Envio");

    private final JsonMapper json = JsonMapper.builder().build();
    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path raiz;

    @Test
    void escenario1ElDominioDeL016LlegaALaFormaDeL017ConUnaSolaLlamada() throws IOException {
        Path proyecto = proyectoCon("envios-real-a-state");
        List<Respuesta> respuestas = recorrer(proyecto, "envios-real-a-state");

        assertThat(subcodigos(respuestas.get(0))).containsExactly("CASE_COMPARISON");
        assertThat(respuestas.get(2).campos()).containsEntry("status", "applied");
        assertThat(respuestas.get(3).campos()).containsEntry("status", "ok");
        assertThat(String.join("\n", dominio(proyecto).values())).doesNotContain("etapa", "avanzarA", "EstadoEnvio.");
    }

    @Test
    void escenario2ElDominioGrabadoTalCualEsPrecondicionYQuedaEscalate() throws IOException {
        Path proyecto = proyectoCon("envios-real-grabado");
        Map<String, String> antes = dominio(proyecto);

        List<Respuesta> respuestas = recorrer(proyecto, "envios-real-grabado");

        assertThat(subcodigos(respuestas.get(0))).containsExactly("FIELD_IS_NOT_THE_CODE");
        assertThat(String.valueOf(respuestas.get(0).campos().get("evidence"))).contains("historial: List<EstadoEnvio>");
        assertThat(respuestas.get(1).campos()).containsEntry("op", "escalate").containsEntry("status", "applied");
        assertThat(dominio(proyecto)).isEqualTo(antes);
    }

    @Test
    void escenario3ConElTestExternoLaRespuestaTraeArchivoYLinea() throws IOException {
        Path proyecto = proyectoCon("envios-real-con-test-externo");
        Map<String, String> antes = dominio(proyecto);

        List<Respuesta> respuestas = recorrer(proyecto, "envios-real-con-test-externo");

        assertThat(subcodigos(respuestas.get(0))).containsExactlyInAnyOrder("CASE_COMPARISON", "EXTERNAL_USE");
        String test = "src/test/java/com/empresa/proyecto/PlataformaDeEnviosTest.java";
        assertThat(String.valueOf(respuestas.get(0).lista("violations"))).contains(test + ":38", test + ":53",
                test + ":55", test + ":57");
        assertThat(subcodigos(respuestas.get(1))).containsExactly("HAS_SENDERS");
        assertThat(dominio(proyecto)).isEqualTo(antes);
    }

    /** Misma forma que L-017: rol, cuatro estados sin datos, estado interno reasignable; los selectores pueden variar. */
    @Test
    void elModeloQuedaComoElDeL017SalvoLosSelectores() throws IOException {
        Path refactorizado = proyectoCon("envios-real-a-state");
        recorrer(refactorizado, "envios-real-a-state");
        Path aMano = raiz.resolve("l017");
        Files.createDirectories(aMano.resolve(Dominios.DIRECTORIO_DEL_DOMINIO));
        recorrerLegitimo(aMano, "L-017-envio-con-patron-state");

        Map<String, Object> formaRefactorizada = forma(refactorizado);
        Map<String, Object> formaAMano = forma(aMano);

        assertThat(formaRefactorizada).isEqualTo(formaAMano);
        assertThat(formaRefactorizada.get("EstadoEnvio")).asString().contains("ROLE");
    }

    /** Las transiciones válidas pasan y las inválidas lanzan la misma excepción con el mismo texto, antes y después. */
    @Test
    void elDominioSeComportaIgualAntesYDespuesAnteLasMismasSecuencias() throws Exception {
        Path antes = proyectoCon("envios-real-a-state");
        Path despues = proyectoCon("envios-real-a-state");
        recorrer(despues, "envios-real-a-state");

        Map<String, List<String>> conducta = conducta(antes);

        assertThat(conducta).hasSize(39);
        assertThat(conducta.get("retirar partirHaciaDestino entregar")).containsExactly("ok", "ok", "ok");
        assertThat(conducta.get("entregar")).containsExactly(
                "java.lang.IllegalStateException: Transición de estado inválida");
        assertThat(conducta(despues)).isEqualTo(conducta);
    }

    private Map<String, List<String>> conducta(Path proyecto) throws Exception {
        Path clases = Files.createTempDirectory(raiz, "clases");
        List<String> fuentes;
        try (Stream<Path> archivos = Files.list(proyecto.resolve(Dominios.DIRECTORIO_DEL_DOMINIO))) {
            fuentes = archivos.map(Path::toString).toList();
        }
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        List<String> argumentos = new ArrayList<>(List.of("-d", clases.toString()));
        argumentos.addAll(fuentes);
        assertThat(javac.run(null, null, null, argumentos.toArray(String[]::new))).isZero();
        Map<String, List<String>> conducta = new LinkedHashMap<>();
        List<String> mensajes = List.of("retirar", "partirHaciaDestino", "entregar");
        try (URLClassLoader cargador = new URLClassLoader(new URL[] {clases.toUri().toURL()})) {
            Class<?> envio = cargador.loadClass(Dominios.PAQUETE + ".Envio");
            Constructor<?> constructor = envio.getConstructors()[0];
            for (List<String> secuencia : secuencias(mensajes, 3)) {
                Object instancia = constructor.newInstance(new Object[constructor.getParameterCount()]);
                List<String> resultados = new ArrayList<>();
                for (String mensaje : secuencia) {
                    try {
                        envio.getMethod(mensaje).invoke(instancia);
                        resultados.add("ok");
                    } catch (InvocationTargetException e) {
                        resultados.add(e.getCause().getClass().getName() + ": " + e.getCause().getMessage());
                    }
                }
                conducta.put(String.join(" ", secuencia), resultados);
            }
        }
        return conducta;
    }

    private static List<List<String>> secuencias(List<String> mensajes, int largo) {
        List<List<String>> todas = new ArrayList<>();
        List<List<String>> actuales = List.of(List.of());
        for (int i = 0; i < largo; i++) {
            List<List<String>> siguientes = new ArrayList<>();
            for (List<String> prefijo : actuales) {
                for (String mensaje : mensajes) {
                    List<String> secuencia = new ArrayList<>(prefijo);
                    secuencia.add(mensaje);
                    siguientes.add(secuencia);
                }
            }
            todas.addAll(siguientes);
            actuales = siguientes;
        }
        return todas;
    }

    /** La forma de las clases del estado según describeModel: todo menos los mensajes y las responsabilidades. */
    private Map<String, Object> forma(Path proyecto) {
        try (Workspace workspace = Workspace.at(proyecto)) {
            Respuesta modelo = Respuesta.de(catalogo.named(new OperationId("describeModel")).orElseThrow()
                    .execute(workspace, new OperationRequest(Map.of())));
            Map<String, Object> forma = new TreeMap<>();
            for (Map<String, Object> clase : modelo.lista("classes")) {
                String nombre = String.valueOf(clase.get("name"));
                if (ESTADO.contains(nombre)) {
                    Map<String, Object> resumen = new LinkedHashMap<>(clase);
                    resumen.remove("messages");
                    resumen.remove("responsibility");
                    forma.put(nombre, resumen.toString());
                }
            }
            return forma;
        }
    }

    private Path proyectoCon(String escenario) throws IOException {
        Path proyecto = Files.createTempDirectory(raiz, escenario);
        Path paquete = proyecto.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
        Files.createDirectories(paquete);
        try (Stream<Path> fuentes = Files.list(RECORRIDOS.resolve(escenario).resolve("dominio"))) {
            for (Path fuente : fuentes.toList()) {
                Files.copy(fuente, paquete.resolve(fuente.getFileName().toString()));
            }
        }
        Path fuera = RECORRIDOS.resolve(escenario).resolve("fuera");
        if (Files.isDirectory(fuera)) {
            try (Stream<Path> rutas = Files.walk(fuera)) {
                for (Path ruta : rutas.filter(Files::isRegularFile).toList()) {
                    Path destino = proyecto.resolve(fuera.relativize(ruta).toString());
                    Files.createDirectories(destino.getParent());
                    Files.copy(ruta, destino);
                }
            }
        }
        return proyecto;
    }

    private List<Respuesta> recorrer(Path proyecto, String escenario) throws IOException {
        return ejecutar(proyecto, RECORRIDOS.resolve(escenario).resolve("operaciones.jsonl"));
    }

    private List<Respuesta> recorrerLegitimo(Path proyecto, String escenario) throws IOException {
        return ejecutar(proyecto, LEGITIMOS.resolve(escenario).resolve("operaciones.jsonl"));
    }

    private List<Respuesta> ejecutar(Path proyecto, Path operaciones) throws IOException {
        List<Respuesta> respuestas = new ArrayList<>();
        try (Workspace workspace = Workspace.at(proyecto)) {
            for (String linea : Files.readAllLines(operaciones)) {
                if (linea.isBlank()) {
                    continue;
                }
                JsonNode paso = json.readTree(linea);
                @SuppressWarnings("unchecked")
                Map<String, Object> argumentos = json.convertValue(paso.path("args"), Map.class);
                respuestas.add(Respuesta.de(catalogo.named(new OperationId(paso.path("op").asString())).orElseThrow()
                        .execute(workspace, new OperationRequest(argumentos))));
            }
        }
        return respuestas;
    }

    private static Map<String, String> dominio(Path proyecto) throws IOException {
        Map<String, String> fuentes = new TreeMap<>();
        try (Stream<Path> archivos = Files.list(proyecto.resolve(Dominios.DIRECTORIO_DEL_DOMINIO))) {
            for (Path archivo : archivos.toList()) {
                fuentes.put(archivo.getFileName().toString(), Files.readString(archivo));
            }
        }
        return fuentes;
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }
}
