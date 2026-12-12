package com.github.fpetrola.ooprot.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WritePipelineTest {

    /** Java válido (javac lo compila) que el symbol solver no termina de inferir (límite de D-036). */
    private static final String LIMITE = """
            package com.empresa.proyecto.domain;

            import java.util.stream.Stream;

            public class Limite {
                public int medir() {
                    return Stream.of("a").reduce("", (a, b) -> a.concat(b)).length();
                }
            }
            """;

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

    @AfterEach
    void cerrar() {
        workspace.close();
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
    void unaClaseNuevaSoloTieneMetricasDespues() {
        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial", "body", "int x = 1;"));

        Map<String, Object> metricas = mapa(respuesta.campos.get("metrics"));
        assertThat(mapa(metricas.get("before"))).isEmpty();
        assertThat(mapa(metricas.get("after"))).containsOnlyKeys("com.empresa.proyecto.domain.Editorial");
        Map<String, Object> editorial = mapa(mapa(metricas.get("after")).get("com.empresa.proyecto.domain.Editorial"));
        assertThat(editorial.keySet()).containsExactly("tcc", "woc", "wmc", "atfd");
        assertThat(editorial).containsEntry("tcc", null).containsEntry("woc", 1.0).containsEntry("wmc", 1)
                .containsEntry("atfd", 0);
    }

    @Test
    void editarUnaClaseInformaSusMetricasAntesYDespues() {
        Map<String, Object> metricas = mapa(editar(EdicionDePrueba.agregando("Cajero",
                "public boolean vacio(Carrito carrito) { if (carrito == null) { return true; } return false; }"))
                .campos().get("metrics"));
        assertThat(mapa(mapa(metricas.get("before")).get("com.empresa.proyecto.domain.Cajero")))
                .containsEntry("wmc", 3).containsEntry("atfd", 0);
        assertThat(mapa(mapa(metricas.get("after")).get("com.empresa.proyecto.domain.Cajero")))
                .containsEntry("wmc", 5).containsEntry("atfd", 0);
    }

    /** D-042 (a): la foto de partida nunca rechaza; si una clase no se puede medir, sus métricas van en null. */
    @Test
    void unaClaseQueNoSePuedeMedirAntesNoImpideLaEscrituraQueLaArregla() throws IOException {
        Files.writeString(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Limite.java"), LIMITE);

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = editar(new EdicionDePrueba("Limite",
                clase -> clase.getMethodsByName("medir").getFirst().setBody(StaticJavaParser.parseBlock("{ return 3; }"))));

        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isTrue();
        Map<String, Object> metricas = mapa(respuesta.campos().get("metrics"));
        Map<String, Object> antes = mapa(mapa(metricas.get("before")).get("com.empresa.proyecto.domain.Limite"));
        assertThat(antes).containsEntry("tcc", null).containsEntry("woc", null).containsEntry("wmc", null)
                .containsEntry("atfd", null);
        assertThat((String) antes.get("unmeasurable")).contains("a.concat(b)");
        assertThat(mapa(mapa(metricas.get("after")).get("com.empresa.proyecto.domain.Limite"))).containsEntry("wmc", 1);
    }

    /** D-042 (b): si la foto resultante no resuelve y javac falla, el error es del agente: COMPILE_FAILED. */
    @Test
    void siLaFotoResultanteNoResuelveYNoCompilaEsCompileFailed() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz.resolve("src"));

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = editar(EdicionDePrueba.agregando("Cajero",
                "public int roto(Fantasma f) { return f.valor(); }"));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "COMPILE_FAILED");
        assertThat(respuesta.campos().get("evidence").toString()).contains("Fantasma");
        assertThat(ArbolDeArchivos.de(raiz.resolve("src"))).isEqualTo(antes);
    }

    /** D-042 (b): si javac compila pero el analizador no resuelve, sigue fallando cerrado y lo dice. */
    @Test
    void siLaFotoResultanteCompilaPeroElAnalizadorNoResuelveEsUnLimiteDelAnalizador() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz.resolve("src"));

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = editar(EdicionDePrueba.agregando("Cajero",
                "public int limite() { return java.util.stream.Stream.of(\"a\").reduce(\"\", (a, b) -> a.concat(b)).length(); }"));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "UNRESOLVED_TYPE");
        assertThat((String) respuesta.campos().get("reason")).contains("compila").contains("límite del analizador");
        assertThat((String) respuesta.campos().get("required")).contains("escalate");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "ANALYZER_LIMIT");
        assertThat(ArbolDeArchivos.de(raiz.resolve("src"))).isEqualTo(antes);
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
    void unaEtapaQueLanzaAMitadDelPipelineEsUnErrorInternoConTiemposYBitacoraYNoEscribeNada() throws IOException {
        Stage queLanza = new Stage() {
            @Override
            public String name() {
                return "rules";
            }

            @Override
            public void advance(OperationContext<?> context) {
                throw new IllegalStateException("una regla se rompió");
            }
        };
        WritePipeline conEtapaRota = new WritePipeline(List.of(new GuardStage(), new ParameterParsingStage(),
                new PreconditionStage(), new TransformationStage(), queLanza, new CompilationStage(COMPILADOR),
                new CommitStage()), Clock.systemUTC());
        ArbolDeArchivos antes = fuentes();

        Outcome resultado = new PipelinedOperation<>(new CrearClaseDePrueba(), conEtapaRota)
                .execute(workspace, new OperationRequest(Map.of("name", "Editorial")));

        Respuesta respuesta = resultado.renderOn(new ResponseWriter<>() {
            @Override
            public Respuesta success(Map<String, Object> response) {
                return new Respuesta(true, response);
            }

            @Override
            public Respuesta failure(Map<String, Object> response) {
                return new Respuesta(false, response);
            }
        });
        assertThat(respuesta.campos).containsEntry("status", "error").containsEntry("rule", "INTERNAL_ERROR");
        assertThat(fuentes()).isEqualTo(antes);
        JsonNode linea = json.readTree(Files.readAllLines(workspace.protocolFile("audit.jsonl")).getFirst());
        assertThat(linea.path("rule").asString()).isEqualTo("INTERNAL_ERROR");
        assertThat(linea.path("detail").asString()).contains("una regla se rompió");
        assertThat(linea.path("timings").propertyNames())
                .containsExactly("guard", "parse", "precondition", "transform", "rules");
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

    private com.github.fpetrola.ooprot.fixture.Respuesta editar(EdicionDePrueba edicion) {
        return com.github.fpetrola.ooprot.fixture.Respuesta.de(new PipelinedOperation<>(edicion, pipeline)
                .execute(workspace, new OperationRequest(Map.of())));
    }

    /** Escritura de prueba que edita una clase existente con una edición fija. */
    private static final class EdicionDePrueba implements WriteOperation<Void> {

        private static final OperationId NOMBRE = new OperationId("editarDePrueba");

        private final ClassName clase;
        private final Consumer<ClassOrInterfaceDeclaration> edicion;

        EdicionDePrueba(String clase, Consumer<ClassOrInterfaceDeclaration> edicion) {
            this.clase = new ClassName(clase);
            this.edicion = edicion;
        }

        /** Agrega a una clase un método público con el código dado. */
        static EdicionDePrueba agregando(String clase, String metodo) {
            return new EdicionDePrueba(clase, declaracion -> declaracion.addMember(StaticJavaParser.parseBodyDeclaration(metodo)));
        }

        @Override
        public boolean answersTo(OperationId name) {
            return NOMBRE.equals(name);
        }

        @Override
        public <T> T describeOn(OperationDescriber<T> describer) {
            return describer.describe(NOMBRE, "Edita una clase existente.", ParameterSpec.none());
        }

        @Override
        public Void parse(OperationRequest request, SnippetParser parser) {
            return null;
        }

        @Override
        public List<Precondition<Void>> preconditions() {
            return List.of();
        }

        @Override
        public ChangeSet transform(Void intent, DomainSnapshot snapshot) {
            return snapshot.edit(clase, edicion);
        }
    }
}
