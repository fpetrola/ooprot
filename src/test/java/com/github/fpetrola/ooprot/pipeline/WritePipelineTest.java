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
import com.github.fpetrola.ooprot.config.RuleSettings;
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
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.ReglaDePrueba;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.RuleVerdict;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WritePipelineTest {

    /** Java válido (javac lo compila) que el symbol solver no termina de inferir (límite de D-036). */
    private static final String LIMITE = """
            package com.empresa.proyecto.domain;

            import java.util.Map;
            import java.util.stream.Stream;

            /** Mide la concatenación de un texto. */
            public class Limite {
                public int medir() {
                    return Stream.of("a").map(r -> Map.entry(r.length(), r)).filter(e -> e.getValue().isEmpty()).mapToInt(e -> e.getKey()).sum();
                }
            }
            """;

    private static final InMemoryCompiler COMPILADOR = new InMemoryCompiler();

    @TempDir
    Path raiz;

    private Workspace workspace;
    private final WritePipeline pipeline = new WritePipeline(COMPILADOR, Profile.DOMAIN.rulesWith(RuleSettings.defaults()));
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
        assertThat((String) antes.get("unmeasurable")).contains("e.getValue()");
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
                "public int limite() { return java.util.stream.Stream.of(\"a\").map(r -> java.util.Map.entry(r.length(), r)).filter(e -> e.getValue().isEmpty()).mapToInt(e -> e.getKey()).sum(); }"));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "UNRESOLVED_TYPE");
        assertThat((String) respuesta.campos().get("reason")).contains("compila").contains("límite del analizador");
        assertThat((String) respuesta.campos().get("required")).contains("escalate");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "ANALYZER_LIMIT");
        assertThat(ArbolDeArchivos.de(raiz.resolve("src"))).isEqualTo(antes);
    }

    // --- Fase 3: reglas en la etapa rules (D-042 aplicado a las reglas, D-047) ---

    @Test
    void unaViolacionDeUnaReglaRechazaConTodasLasViolacionesYNoEscribeNada() throws IOException {
        ArbolDeArchivos antes = fuentes();
        WritePipeline conReglas = new WritePipeline(COMPILADOR, new RuleSet(List.of(
                ReglaDePrueba.queSiempreViola("PRIMERA", Severity.ERROR),
                ReglaDePrueba.queSiempreViola("SEGUNDA", Severity.ERROR)), List.of(), List.of()));

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = com.github.fpetrola.ooprot.fixture.Respuesta.de(
                new PipelinedOperation<>(new CrearClaseDePrueba(), conReglas)
                        .execute(workspace, new OperationRequest(Map.of("name", "Editorial"))));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "PRIMERA");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("rule"))
                .containsExactly("PRIMERA", "SEGUNDA");
        assertThat(fuentes()).isEqualTo(antes);
        JsonNode linea = json.readTree(Files.readAllLines(workspace.protocolFile("audit.jsonl")).getFirst());
        assertThat(linea.path("rule").asString()).isEqualTo("PRIMERA");
    }

    @Test
    void unaReglaQueNoResuelveSobreUnResultadoQueNoCompilaEsCompileFailed() {
        ArbolDeArchivos antes = fuentes();

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = ejecutarConReglas(reglaQueNoResuelve(),
                new CrearClaseDePrueba(), Map.of("name", "Editorial", "body", "return 1;"));

        assertThat(respuesta.campos()).containsEntry("rule", "COMPILE_FAILED");
        assertThat(fuentes()).isEqualTo(antes);
    }

    @Test
    void unaReglaQueNoResuelveSobreUnResultadoQueCompilaDaLasViolacionesYElLimiteDelAnalizador() {
        ArbolDeArchivos antes = fuentes();
        RuleSet reglas = new RuleSet(List.of(ReglaDePrueba.queSiempreViola("ENCONTRADA", Severity.ERROR),
                reglaQueNoResuelve()), List.of(), List.of());

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = com.github.fpetrola.ooprot.fixture.Respuesta.de(
                new PipelinedOperation<>(new CrearClaseDePrueba(), new WritePipeline(COMPILADOR, reglas))
                        .execute(workspace, new OperationRequest(Map.of("name", "Editorial"))));

        assertThat(respuesta.campos()).containsEntry("rule", "ENCONTRADA");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("rule") + "/" + violacion.get("subcode"))
                .containsExactly("ENCONTRADA/", "UNRESOLVED_TYPE/ANALYZER_LIMIT");
        assertThat(fuentes()).isEqualTo(antes);
    }

    /**
     * E-068, D-051: si la escritura cambia el estereotipo o el contrato de una clase tocada, las reglas
     * reevalúan todo el dominio. Usuario no nombra a Dato, pero le habla a través de {@code t.dato()}:
     * mientras Dato es value object la cadena es legítima; cuando deja de serlo, es un extraño.
     */
    @Test
    void siLaEscrituraCambiaElEstereotipoDeUnaClaseSeReevaluaTodoElDominio() throws IOException {
        Path dominio = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
        Files.writeString(dominio.resolve("Dato.java"), """
                package com.empresa.proyecto.domain;

                /** Recuerda el catálogo de un libro. */
                public final class Dato {
                    private final Catalogo catalogo;

                    public Dato(Catalogo catalogo) {
                        this.catalogo = catalogo;
                    }

                    public Dinero precio(Libro libro) {
                        return catalogo.precioDe(libro);
                    }

                    @Override
                    public boolean equals(Object otro) {
                        return otro instanceof Dato dato && catalogo == dato.catalogo;
                    }

                    @Override
                    public int hashCode() {
                        return 7;
                    }
                }
                """);
        Files.writeString(dominio.resolve("Tenedor.java"), """
                package com.empresa.proyecto.domain;

                /** Guarda el dato de un catálogo. */
                public class Tenedor {
                    private final Dato dato;

                    public Tenedor(Dato dato) {
                        this.dato = dato;
                    }

                    public Dato dato() {
                        return dato;
                    }
                }
                """);
        Files.writeString(dominio.resolve("Usuario.java"), """
                package com.empresa.proyecto.domain;

                /** Consulta precios a través de lo que tiene. */
                public class Usuario {
                    public Dinero usar(Tenedor t, Libro l) {
                        return t.dato().precio(l);
                    }
                }
                """);
        assertThat(editar(EdicionDePrueba.agregando("Usuario", "public int nada() { return 0; }")).exito()).isTrue();

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = editar(new EdicionDePrueba("Dato", clase -> {
            clase.getMethodsByName("equals").forEach(com.github.javaparser.ast.Node::remove);
            clase.getMethodsByName("hashCode").forEach(com.github.javaparser.ast.Node::remove);
        }));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("rule") + "/"
                + violacion.get("subcode") + "@" + violacion.get("evidence"))
                .singleElement().asString().startsWith("LAW_OF_DEMETER/MESSAGE_TO_STRANGER@")
                .contains("com.empresa.proyecto.domain.Usuario", "usar/2");
    }

    /**
     * D-051: el contrato incluye los mensajes no privados. {@code Rama.hoja()} es de paquete; si pasa a
     * devolver un concepto en lugar de un value object, {@code Usuario}, que no nombra a {@code Rama}, le
     * habla a un extraño.
     */
    @Test
    void elContratoIncluyeLosMensajesNoPublicos() throws IOException {
        Path dominio = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
        Map<String, String> clases = Map.of(
                "Tronco", """
                        /** Sostiene una rama. */
                        public class Tronco {
                            private final Rama rama = new Rama(new Hoja(new Catalogo()));

                            public Rama rama() {
                                return rama;
                            }
                        }
                        """,
                "Rama", """
                        public final class Rama {
                            private final Hoja hoja;

                            public Rama(Hoja hoja) {
                                this.hoja = hoja;
                            }

                            Hoja hoja() {
                                return hoja;
                            }

                            public Dinero precio(Libro libro) {
                                return hoja.precio(libro);
                            }

                            @Override
                            public boolean equals(Object otro) {
                                return otro instanceof Rama rama && hoja.equals(rama.hoja);
                            }

                            @Override
                            public int hashCode() {
                                return 7;
                            }
                        }
                        """,
                "Hoja", """
                        public final class Hoja {
                            private final Catalogo catalogo;

                            public Hoja(Catalogo catalogo) {
                                this.catalogo = catalogo;
                            }

                            public Dinero precio(Libro libro) {
                                return catalogo.precioDe(libro);
                            }

                            @Override
                            public boolean equals(Object otro) {
                                return otro instanceof Hoja hoja && catalogo == hoja.catalogo;
                            }

                            @Override
                            public int hashCode() {
                                return 7;
                            }
                        }
                        """,
                "HojaViva", """
                        /** Conoce los precios de un catálogo. */
                        public class HojaViva {
                            private final Catalogo catalogo = new Catalogo();

                            public Dinero precio(Libro libro) {
                                return catalogo.precioDe(libro);
                            }
                        }
                        """,
                "Usuario", """
                        /** Consulta precios a través de un tronco. */
                        public class Usuario {
                            public Dinero usar(Tronco tronco, Libro libro) {
                                return tronco.rama().hoja().precio(libro);
                            }
                        }
                        """);
        for (Map.Entry<String, String> clase : clases.entrySet()) {
            Files.writeString(dominio.resolve(clase.getKey() + ".java"), "package com.empresa.proyecto.domain;\n\n"
                    + clase.getValue());
        }

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = editar(new EdicionDePrueba("Rama", clase -> {
            MethodDeclaration hoja = clase.getMethodsByName("hoja").getFirst();
            hoja.setType("HojaViva");
            hoja.setBody(StaticJavaParser.parseBlock("{ return new HojaViva(); }"));
        }));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("subcode") + "@"
                        + violacion.get("evidence"))
                .anySatisfy(texto -> assertThat(texto).startsWith("MESSAGE_TO_STRANGER@")
                        .contains("com.empresa.proyecto.domain.Usuario", "usar/2"));
    }

    /** El fixture {@code tuslibros} cumple todas las reglas del perfil de dominio: no arrastra deuda a los tests. */
    @Test
    void elFixtureTusLibrosEstaLimpio() {
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        DomainSnapshot foto = workspace.snapshot();
        Map<String, RuleVerdict> veredictos = foto.inspectQualified(foto.concepts().stream()
                .map(clase -> clase.asJsonObject().get("class").toString()).toList(), reglas::evaluate);

        assertThat(veredictos).hasSize(6);
        veredictos.forEach((clase, veredicto) -> assertThat(veredicto.findings(violacion -> violacion)).as(clase).isEmpty());
    }

    /**
     * D-051 con deuda previa ({@code tuslibros-con-deuda}: Carrito viola LoD y Libro tiene un String).
     * En una clase que la escritura toca (o que nombra a una tocada) bloquea todo; en una dependiente por
     * contrato, solo lo que la escritura introduce.
     */
    @Test
    void laDeudaPreviaBloqueaEnLasAfectadasYSeToleraEnLasDependientesPorContrato(@TempDir Path otraRaiz) {
        try (Workspace conDeuda = Workspace.at(new Dominios(otraRaiz).con("tuslibros-con-deuda"))) {
            com.github.fpetrola.ooprot.fixture.Respuesta cambiaContratoDeCajero = com.github.fpetrola.ooprot.fixture.Respuesta.de(
                    new PipelinedOperation<>(EdicionDePrueba.agregando("Cajero",
                            "public Carrito otroCarrito() { return new Carrito(catalogo); }"), pipeline)
                            .execute(conDeuda, new OperationRequest(Map.of())));
            com.github.fpetrola.ooprot.fixture.Respuesta tocaCarrito = com.github.fpetrola.ooprot.fixture.Respuesta.de(
                    new PipelinedOperation<>(EdicionDePrueba.agregando("Carrito",
                            "public boolean estaVacio() { return libros.isEmpty(); }"), pipeline)
                            .execute(conDeuda, new OperationRequest(Map.of())));

            assertThat(cambiaContratoDeCajero.exito()).as(cambiaContratoDeCajero.campos().toString()).isTrue();
            assertThat(tocaCarrito.campos()).containsEntry("status", "rejected").containsEntry("rule", "LAW_OF_DEMETER");
            assertThat(String.valueOf(tocaCarrito.campos().get("required"))).contains("escalate");
            assertThat(tocaCarrito.campos().get("evidence").toString()).doesNotContain("preexisting");
            assertThat(tocaCarrito.campos()).containsEntry("preexisting", true);
            assertThat(tocaCarrito.lista("violations").getFirst()).containsEntry("preexisting", true);
        }
    }

    /** D-052: una escritura nunca imprime la lectura reubicada de un archivo con tipos locales: rechaza sin escribir. */
    @Test
    void unaEscrituraSobreUnArchivoConTiposLocalesSeRechazaSinEscribir() throws IOException {
        Path cajero = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Cajero.java");
        String original = """
                package com.empresa.proyecto.domain;

                /** Cobra los carritos. */
                public class Cajero {
                    public int pasos() {
                        enum Paso { ABRIR, CERRAR }
                        return Paso.values().length;
                    }
                }
                """;
        Files.writeString(cajero, original);

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = com.github.fpetrola.ooprot.fixture.Respuesta.de(
                new PipelinedOperation<>(new AgregarMiembroDePrueba(), pipeline).execute(workspace,
                        new OperationRequest(Map.of("class", "Cajero", "member", "public int uno() { return 1; }"))));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "BODY_SUBSET");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "LOCAL_CLASS");
        assertThat(Files.readString(cajero)).isEqualTo(original);
    }

    /** El fallar cerrado de D-042 no depende de que exista la etapa de compilación: el commit se niega a escribir. */
    @Test
    void sinEtapaDeCompilacionUnSimboloSinResolverNoSeEscribe() {
        WritePipeline sinCompilar = new WritePipeline(List.of(new GuardStage(), new ParameterParsingStage(),
                new PreconditionStage(), new TransformationStage(), new RuleStage(new RuleSet(List.of(reglaQueNoResuelve()),
                        List.of(), List.of())), new CommitStage()), Clock.systemUTC());
        ArbolDeArchivos antes = fuentes();

        com.github.fpetrola.ooprot.fixture.Respuesta respuesta = com.github.fpetrola.ooprot.fixture.Respuesta.de(
                new PipelinedOperation<>(new CrearClaseDePrueba(), sinCompilar)
                        .execute(workspace, new OperationRequest(Map.of("name", "Editorial"))));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "UNRESOLVED_TYPE");
        assertThat(fuentes()).isEqualTo(antes);
    }

    /** Las reglas de modelo solo bloquean por lo que dicen de las clases afectadas por la escritura. */
    @Test
    void unNombreRepetidoEnOtraParteDelDominioNoBloqueaUnaEscrituraAjena() {
        new Dominios(raiz)
                .conFuente("ventas/Item.java", "package com.empresa.proyecto.domain.ventas;\n\n/** Un ítem. */\npublic class Item {\n}\n")
                .conFuente("stock/Item.java", "package com.empresa.proyecto.domain.stock;\n\n/** Un ítem. */\npublic class Item {\n}\n");

        Respuesta respuesta = ejecutar(new CrearClaseDePrueba(), Map.of("name", "Editorial"));

        assertThat(respuesta.exito).as(respuesta.campos.toString()).isTrue();
    }

    private static ReglaDePrueba reglaQueNoResuelve() {
        return new ReglaDePrueba("SIN_RESOLVER", Severity.ERROR, tipo -> tipo.resolved(tipo.declaredTypes().get(0), () -> {
            throw new IllegalStateException("el solver no pudo");
        }));
    }

    private com.github.fpetrola.ooprot.fixture.Respuesta ejecutarConReglas(ReglaDePrueba regla, CrearClaseDePrueba operacion,
            Map<String, Object> argumentos) {
        return com.github.fpetrola.ooprot.fixture.Respuesta.de(new PipelinedOperation<>(operacion,
                new WritePipeline(COMPILADOR, new RuleSet(List.of(regla), List.of(), List.of())))
                .execute(workspace, new OperationRequest(argumentos)));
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
        private final Consumer<TypeDeclaration<?>> edicion;

        EdicionDePrueba(String clase, Consumer<TypeDeclaration<?>> edicion) {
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
