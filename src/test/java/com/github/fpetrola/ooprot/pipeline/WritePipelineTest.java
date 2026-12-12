package com.github.fpetrola.ooprot.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WritePipelineTest {

    private static final InMemoryCompiler COMPILADOR = new InMemoryCompiler();

    @TempDir
    Path raiz;

    private Workspace workspace;
    private final WritePipeline pipeline = new WritePipeline(COMPILADOR);
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void tusLibros() {
        workspace = Workspace.at(new Dominios(raiz).con("tuslibros"));
    }

    @Test
    void caminoFelizAplicaConArchivosYTiemposDeCadaEtapa() throws IOException {
        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial", "body", "int x = 1;"));

        assertThat(respuesta.exito).isTrue();
        assertThat(respuesta.campos).containsEntry("op", "crearClaseDePrueba").containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Editorial.java"));
        assertThat(mapa(respuesta.campos.get("timings")))
                .containsOnlyKeys("guard", "parse", "precondition", "transform", "rules", "compile", "commit");
        assertThat(Files.readString(raiz.resolve("src/main/java/com/empresa/proyecto/domain/Editorial.java")))
                .contains("package com.empresa.proyecto.domain;").contains("public class Editorial")
                .contains("int x = 1;");
    }

    @Test
    void unaEntradaInvalidaSeRechazaYNoEscribeNada() {
        ArbolDeArchivos antes = fuentes();

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "editorial.Mala"));

        assertThat(respuesta.exito).isFalse();
        assertThat(respuesta.campos).containsEntry("status", "rejected").containsEntry("rule", "INVALID_INPUT");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void unArgumentoNoDeclaradoSeRechazaComoEntradaInvalida() {
        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial", "path", "/etc/passwd"));

        assertThat(respuesta.campos).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unaPrecondicionFalsaSeRechazaYNoEscribeNada() {
        ArbolDeArchivos antes = fuentes();

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Carrito"));

        assertThat(respuesta.exito).isFalse();
        assertThat(respuesta.campos).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(lista(respuesta.campos.get("violations")).getFirst()).containsEntry("subcode", "CLASS_EXISTS");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void unResultadoQueNoCompilaSeRechazaYNoEscribeNada() {
        ArbolDeArchivos antes = fuentes();

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial", "body", "return 1;"));

        assertThat(respuesta.exito).isFalse();
        assertThat(respuesta.campos).containsEntry("rule", "COMPILE_FAILED");
        assertThat(lista(respuesta.campos.get("evidence")).getFirst())
                .containsEntry("class", "com.empresa.proyecto.domain.Editorial");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void unTipoQueNoSePuedeResolverEnUnaPrecondicionFallaCerrado() {
        new Dominios(raiz).conFuente("Roto.java", """
                package com.empresa.proyecto.domain;

                public class Roto {
                    void romper(Fantasma fantasma) {
                        fantasma.precioDe(null);
                    }
                }
                """);
        ArbolDeArchivos antes = fuentes();
        CrearClaseDePrueba conPrecondicionDeEmisores = CrearClaseDePrueba.conPrecondicion((intencion, foto) -> {
            foto.sendersOf(new ClassName("Catalogo"), new Selector("precioDe"));
            return Optional.empty();
        });

        Respuesta respuesta = ejecutar(conPrecondicionDeEmisores, Map.of("name", "Editorial"));

        assertThat(respuesta.campos).containsEntry("rule", "UNRESOLVED_TYPE");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void unaFallaInesperadaEsUnErrorInternoYNoEscribeNada() {
        ArbolDeArchivos antes = fuentes();

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(() -> {
            throw new IllegalStateException("se rompió la transformación");
        }), Map.of("name", "Editorial"));

        assertThat(respuesta.exito).isFalse();
        assertThat(respuesta.campos).containsEntry("status", "error").containsEntry("rule", "INTERNAL_ERROR");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void unDesbordeDePilaEnLaTransformacionEsUnErrorInternoRegistradoYNoEscribeNada() throws IOException {
        ArbolDeArchivos antes = fuentes();

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(() -> {
            throw new StackOverflowError("pila agotada");
        }), Map.of("name", "Editorial"));

        assertThat(respuesta.campos).containsEntry("status", "error").containsEntry("rule", "INTERNAL_ERROR");
        assertThat(fuentes()).isEqualTo(antes);
        assertThat(Files.readAllLines(workspace.protocolFile("audit.jsonl"))).singleElement()
                .satisfies(linea -> assertThat(linea).contains("INTERNAL_ERROR"));
    }

    @Test
    void unCuerpoAnidadoHastaDesbordarLaPilaSeRechazaComoEntradaInvalida() {
        String anidado = "int x = " + "(".repeat(20_000) + "1" + ")".repeat(20_000) + ";";

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial", "body", anidado));

        assertThat(respuesta.campos).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void siNoSePuedeEscribirLaBitacoraSeDeshaceLaEscritura() throws IOException {
        Files.createDirectories(workspace.protocolFile("audit.jsonl"));
        ArbolDeArchivos antes = fuentes();

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial"));

        assertThat(respuesta.campos).containsEntry("rule", "INTERNAL_ERROR");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void cadaOperacionAplicadaORechazadaQuedaEnLaBitacora() throws IOException {
        ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial"));
        ejecutar(new CrearClaseDePrueba(), Map.of("name", "Carrito"));
        ejecutar(new CrearClaseDePrueba(() -> {
            throw new IllegalStateException("boom");
        }), Map.of("name", "Otra"));

        List<String> lineas = Files.readAllLines(workspace.protocolFile("audit.jsonl"));
        assertThat(lineas).hasSize(3);
        JsonNode aplicada = json.readTree(lineas.get(0));
        assertThat(aplicada.path("op").asString()).isEqualTo("crearClaseDePrueba");
        assertThat(aplicada.path("args").path("name").asString()).isEqualTo("Editorial");
        assertThat(aplicada.path("status").asString()).isEqualTo("applied");
        assertThat(aplicada.path("timings").has("compile")).isTrue();
        JsonNode rechazada = json.readTree(lineas.get(1));
        assertThat(rechazada.path("status").asString()).isEqualTo("rejected");
        assertThat(rechazada.path("rule").asString()).isEqualTo("PRECONDITION_FAILED");
        assertThat(rechazada.path("timings").has("precondition")).isTrue();
        JsonNode conError = json.readTree(lineas.get(2));
        assertThat(conError.path("rule").asString()).isEqualTo("INTERNAL_ERROR");
        assertThat(conError.path("detail").asString()).contains("boom");
        assertThat(conError.path("opId").asString()).isNotBlank();
    }

    @Test
    void dosEscriturasConcurrentesSeEjecutanDeAUna() {
        AtomicInteger enCurso = new AtomicInteger();
        AtomicInteger maximo = new AtomicInteger();
        Runnable lenta = () -> {
            maximo.accumulateAndGet(enCurso.incrementAndGet(), Math::max);
            dormir(300);
            enCurso.decrementAndGet();
        };

        CompletableFuture<Respuesta> primera = CompletableFuture.supplyAsync(
                () -> ejecutar(new CrearClaseDePrueba(lenta), Map.of("name", "Editorial")));
        CompletableFuture<Respuesta> segunda = CompletableFuture.supplyAsync(
                () -> ejecutar(new CrearClaseDePrueba(lenta), Map.of("name", "Autor")));

        assertThat(primera.join().exito).isTrue();
        assertThat(segunda.join().exito).isTrue();
        assertThat(maximo.get()).isEqualTo(1);
    }

    @Test
    void unaOperacionDePruebaSobreUnDominioDeVeinteClasesTardaPocoEnCaliente() {
        Dominios dominio = new Dominios(raiz);
        for (int i = 1; i <= 15; i++) {
            dominio.conFuente("Concepto" + i + ".java", """
                    package com.empresa.proyecto.domain;

                    /** Concepto de relleno. */
                    public class Concepto%d {
                        private final Catalogo catalogo;
                        public Concepto%d(Catalogo catalogo) { this.catalogo = catalogo; }
                        public Dinero precioDe(Libro libro) { return catalogo.precioDe(libro); }
                    }
                    """.formatted(i, i));
        }
        for (int i = 0; i < 5; i++) {
            ejecutar(new CrearClaseDePrueba(), Map.of("name", "Calentamiento" + i));
            borrar("Calentamiento" + i + ".java");
        }

        long inicio = System.nanoTime();
        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Medida", "body", "int x = 1;"));
        long milisegundos = (System.nanoTime() - inicio) / 1_000_000;

        assertThat(respuesta.exito).isTrue();
        System.err.println("[informativo] operación de prueba sobre 20 clases, en caliente: " + milisegundos + " ms "
                + respuesta.campos.get("timings"));
    }

    private Respuesta ejecutar(CrearClaseDePrueba operacion, Map<String, Object> argumentos) {
        Outcome resultado = new PipelinedOperation<>(operacion, pipeline).execute(workspace, new OperationRequest(argumentos));
        return resultado.renderOn(new ResponseWriter<>() {
            @Override
            public Respuesta success(Map<String, Object> response) {
                return new Respuesta(true, response);
            }

            @Override
            public Respuesta failure(Map<String, Object> response) {
                return new Respuesta(false, response);
            }
        });
    }

    private ArbolDeArchivos fuentes() {
        return ArbolDeArchivos.de(raiz.resolve("src"));
    }

    private void borrar(String archivo) {
        try {
            Files.deleteIfExists(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve(archivo));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void dormir(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapa(Object valor) {
        return (Map<String, Object>) valor;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> lista(Object valor) {
        return (List<Map<String, Object>>) valor;
    }

    private record Respuesta(boolean exito, Map<String, Object> campos) {
    }
}
