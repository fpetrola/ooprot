package com.github.fpetrola.ooprot.operation.modeling;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.workspace.Workspace;

/** {@code defineConcept} (Fase 4): crea un concepto con responsabilidad, colaboradores y mensajes. */
class DefineConceptTest {

    private static final String LIBRO = """
            package com.empresa.proyecto.domain;

            /** Un libro del catálogo, identificado por su título. */
            public final class Libro {
                private final Titulo titulo;

                public Libro(Titulo titulo) {
                    this.titulo = titulo;
                }

                public boolean seTitula(Titulo otro) {
                    return titulo.equals(otro);
                }
            }
            """;

    private static final String TITULO = """
            package com.empresa.proyecto.domain;

            import java.util.Objects;

            public final class Titulo {
                private final String texto;

                public Titulo(String texto) {
                    this.texto = texto;
                }

                public boolean empiezaCon(String prefijo) {
                    return texto.startsWith(prefijo);
                }

                @Override
                public boolean equals(Object objeto) {
                    return objeto instanceof Titulo comparado && Objects.equals(texto, comparado.texto);
                }

                @Override
                public int hashCode() {
                    return Objects.hash(texto);
                }
            }
            """;

    private static final String DINERO = """
            package com.empresa.proyecto.domain;

            import java.math.BigDecimal;
            import java.util.Objects;

            public final class Dinero {
                public static final Dinero CERO = new Dinero(BigDecimal.ZERO);
                private final BigDecimal monto;

                public Dinero(BigDecimal monto) {
                    this.monto = monto;
                }

                public Dinero sumar(Dinero otro) {
                    return new Dinero(monto.add(otro.monto));
                }

                @Override
                public boolean equals(Object objeto) {
                    return objeto instanceof Dinero comparado && Objects.equals(monto, comparado.monto);
                }

                @Override
                public int hashCode() {
                    return Objects.hash(monto);
                }
            }
            """;

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void dominioConLibrosYDinero() {
        new Dominios(raiz).conFuente("Libro.java", LIBRO).conFuente("Titulo.java", TITULO).conFuente("Dinero.java", DINERO);
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private static Map<String, Object> catalogo() {
        return Map.of("name", "Catalogo", "responsibility", "Conoce el precio de cada libro que vende la librería.",
                "collaborators", List.of(Map.of("name", "precios", "type", "Map<Libro, Dinero>", "internal", true)),
                "messages", List.of(
                        Map.of("selector", "registrar", "params", List.of("Libro", Map.of("name", "precio", "type", "Dinero")),
                                "returnType", "void", "body", "precios.put(libro, precio);"),
                        Map.of("selector", "precioDe", "params", List.of(Map.of("name", "libro", "type", "Libro")),
                                "returnType", "Dinero", "body", "return precios.get(libro);")));
    }

    @Test
    void elCatalogoSeCreaFinalConSuResponsabilidadSuEstadoInternoYSusMensajes() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), catalogo());

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Catalogo.java"));
        assertThat(escritor.fuente("Catalogo")).contains("import java.util.Map;", "import java.util.HashMap;",
                "Conoce el precio de cada libro que vende la librería.", "public final class Catalogo",
                "private final Map<Libro, Dinero> precios = new HashMap<>();", "public void registrar(Libro libro, Dinero precio)",
                "public Dinero precioDe(Libro libro)");
        assertThat(escritor.fuente("Catalogo")).doesNotContain("public Catalogo(");
    }

    @Test
    void losColaboradoresNoInternosEntranPorElConstructor() {
        escritor.ejecutar(new DefineConcept(), catalogo());

        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), Map.of("name", "Carrito",
                "responsibility", "Junta los libros que el cliente quiere comprar.",
                "collaborators", List.of(Map.of("name", "catalogo", "type", "Catalogo"),
                        Map.of("name", "libros", "type", "List<Libro>", "internal", true)),
                "messages", List.of(Map.of("selector", "agregar", "params", List.of("Libro"), "returnType", "void",
                        "body", "libros.add(libro);"), Map.of("selector", "total", "params", List.of(), "returnType", "Dinero",
                        "body", "Dinero total = Dinero.CERO; for (Libro libro : libros) { total = total.sumar(catalogo.precioDe(libro)); } return total;"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Carrito")).contains("public Carrito(Catalogo catalogo)", "this.catalogo = catalogo;",
                "private final List<Libro> libros = new ArrayList<>();");
    }

    @Test
    void unNombreDeServicioLoRechazaNamingYNoEscribeNada() {
        ArbolDeArchivos antes = escritor.fuentes();
        Map<String, Object> pedido = new HashMap<>(catalogo());
        pedido.put("name", "CatalogoService");

        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), pedido);

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "NAMING");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void unColaboradorPrimitivoLoRechazaPrimitiveCollaborator() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), Map.of("name", "Estante",
                "responsibility", "Guarda los libros de una sección.",
                "collaborators", List.of(Map.of("name", "seccion", "type", "String")),
                "messages", List.of(Map.of("selector", "esDe", "params", List.of(Map.of("name", "otra", "type", "String")),
                        "returnType", "boolean", "body", "return seccion.equals(otra);"))));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "PRIMITIVE_COLLABORATOR");
    }

    @Test
    void unaResponsabilidadConInyeccionDeCodigoEsEntradaInvalida() {
        Map<String, Object> pedido = new HashMap<>(catalogo());
        pedido.put("responsibility", "Conoce precios. */ public static void main(String[] a) { } /*");

        assertThat(escritor.ejecutar(new DefineConcept(), pedido).campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unMensajeQueEsUnGetterDisfrazadoNoSePuedeGenerar() {
        Map<String, Object> pedido = new HashMap<>(catalogo());
        pedido.put("messages", List.of(Map.of("selector", "listaDePrecios", "params", List.of(), "returnType",
                "Map<Libro, Dinero>", "body", "return Map.copyOf(precios);")));

        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), pedido);

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
    }

    /** Guion s7 del revisor: un Composed Method legítimo se aplica y la sospecha viaja en signals[] (D-071). */
    @Test
    void unComposedMethodSeAplicaConLaRevisionHumanaEnSignals() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), Map.of("name", "Deposito",
                "responsibility", "Guarda las existencias de cada libro.",
                "collaborators", List.of(
                        Map.of("name", "existencias", "type", "Map<Libro, Dinero>", "internal", true),
                        Map.of("name", "faltantes", "type", "List<Libro>", "internal", true)),
                "messages", List.of(
                        Map.of("selector", "reponer", "params", List.of("Libro", "Dinero"), "returnType", "void",
                                "body", "olvidarFaltante(libro);\nanotar(libro, dinero);"),
                        Map.of("selector", "retirar", "params", List.of("Libro"), "returnType", "void",
                                "body", "recordarFaltante(libro);\nexistencias.remove(libro);"),
                        Map.of("selector", "olvidarFaltante", "params", List.of("Libro"), "returnType", "void",
                                "body", "faltantes.remove(libro);", "visibility", "private"),
                        Map.of("selector", "recordarFaltante", "params", List.of("Libro"), "returnType", "void",
                                "body", "faltantes.add(libro);", "visibility", "private"),
                        Map.of("selector", "anotar", "params", List.of("Libro", "Dinero"), "returnType", "void",
                                "body", "existencias.put(libro, dinero);", "visibility", "private"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.lista("signals")).singleElement().satisfies(signal -> assertThat(signal)
                .containsEntry("rule", "ANTI_FRAGMENTATION").containsEntry("subcode", "TRIVIAL_PRIVATE_METHODS")
                .containsEntry("severity", "human_review"));
    }

    /** Guion s6 del revisor: una orden anémica con cuatro getters disfrazados (alias declarado y reasignado). */
    @Test
    void unaOrdenAnemicaConGettersPorAliasNoSePuedeGenerar() {
        List<Map<String, Object>> mensajes = new java.util.ArrayList<>();
        for (String importe : List.of("subtotal", "impuestos", "envio", "recargo")) {
            mensajes.add(Map.of("selector", importe + "Actual", "params", List.of(), "returnType", "Dinero",
                    "body", "Dinero valor;\nvalor = " + importe + ";\nreturn valor;"));
        }
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), Map.of("name", "Orden",
                "responsibility", "Guarda los importes de una compra.",
                "collaborators", List.of("subtotal", "impuestos", "envio", "recargo").stream()
                        .map(importe -> Map.of("name", importe, "type", "Dinero")).toList(),
                "messages", mensajes));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
    }

    /**
     * El caso de punta a punta del revisor ({@code rev/s21.py}, E-082 y E-083, D-076): una {@code Orden} con dos
     * getters con valor por defecto y dos por un alias de {@code this} no se puede generar, y sin ella el
     * {@code Cobrador} envidioso que la leería tampoco.
     */
    @Test
    void unaOrdenAnemicaConGettersPorDefectoYPorAliasDeThisNoSePuedeGenerar() {
        List<Map<String, Object>> mensajes = new java.util.ArrayList<>();
        for (String importe : List.of("subtotal", "impuestos")) {
            mensajes.add(Map.of("selector", importe + "Actual", "params", List.of(), "returnType", "Dinero",
                    "body", "return " + importe + " != null ? " + importe + " : new Dinero(BigDecimal.ZERO);"));
        }
        for (String importe : List.of("envio", "recargo")) {
            mensajes.add(Map.of("selector", importe + "Actual", "params", List.of(), "returnType", "Dinero",
                    "body", "Orden yo = this;\nreturn yo." + importe + ";"));
        }
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta orden = escritor.ejecutar(new DefineConcept(), Map.of("name", "Orden",
                "responsibility", "Guarda los importes de una compra.",
                "collaborators", List.of("subtotal", "impuestos", "envio", "recargo").stream()
                        .map(importe -> Map.of("name", importe, "type", "Dinero")).toList(),
                "messages", mensajes));
        Respuesta cobrador = escritor.ejecutar(new DefineConcept(), Map.of("name", "Cobrador",
                "responsibility", "Cobra las órdenes de la librería.", "collaborators", List.of(),
                "messages", List.of(Map.of("selector", "totalDe", "params", List.of("Orden"), "returnType", "Dinero",
                        "body", "return orden.subtotalActual().sumar(orden.impuestosActuales()).sumar(orden.envioActual())"
                                + ".sumar(orden.recargoActual());"))));

        assertThat(orden.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(orden.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
        assertThat(cobrador.campos()).containsEntry("status", "rejected");
        assertThat(escritor.fuentes()).isEqualTo(antes);
        for (Map<String, Object> mensaje : mensajes) {
            Respuesta conUnGetter = escritor.ejecutar(new DefineConcept(), Map.of("name", "Orden",
                    "responsibility", "Guarda los importes de una compra.",
                    "collaborators", List.of("subtotal", "impuestos", "envio", "recargo").stream()
                            .map(importe -> Map.of("name", importe, "type", "Dinero")).toList(),
                    "messages", List.of(mensaje)));
            assertThat(conUnGetter.lista("violations").getFirst()).as(mensaje.get("body").toString())
                    .containsEntry("subcode", "ACCESSOR");
        }
    }

    /**
     * El caso de punta a punta del revisor ({@code rev/s30.py}, E-087, D-077): una {@code Orden} que guarda sus
     * importes en una lista y los devuelve por posición fija ({@code importes.get(0)}, {@code get(1)}...) es un
     * registro posicional con getters; no se puede generar, y sin ella el {@code Cobrador} que la leería tampoco.
     * Pedir el último importe ({@code getLast()}) sí es comportamiento.
     */
    @Test
    void unaOrdenQueUsaUnaListaComoRegistroPosicionalNoSePuedeGenerar() {
        List<Map<String, Object>> mensajes = new java.util.ArrayList<>();
        List<String> importes = List.of("subtotal", "impuestos", "envio");
        for (int posicion = 0; posicion < importes.size(); posicion++) {
            mensajes.add(Map.of("selector", importes.get(posicion), "params", List.of(), "returnType", "Dinero",
                    "body", "return importes.get(" + posicion + ");"));
        }
        Map<String, Object> recargo = Map.of("selector", "recargo", "params", List.of(), "returnType", "Dinero",
                "body", "return importes.getLast();");
        List<Map<String, Object>> todos = new java.util.ArrayList<>(mensajes);
        todos.add(recargo);
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta orden = escritor.ejecutar(new DefineConcept(), orden(todos));
        Respuesta cobrador = escritor.ejecutar(new DefineConcept(), Map.of("name", "Cobrador",
                "responsibility", "Cobra las órdenes de la librería.", "collaborators", List.of(),
                "messages", List.of(Map.of("selector", "totalDe", "params", List.of("Orden"), "returnType", "Dinero",
                        "body", "return orden.subtotal().sumar(orden.impuestos()).sumar(orden.envio()).sumar(orden.recargo());"))));

        assertThat(orden.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(orden.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
        assertThat(cobrador.campos()).containsEntry("status", "rejected");
        assertThat(escritor.fuentes()).isEqualTo(antes);
        for (Map<String, Object> mensaje : mensajes) {
            Respuesta conUnGetter = escritor.ejecutar(new DefineConcept(), orden(List.of(mensaje)));
            assertThat(conUnGetter.lista("violations").getFirst()).as(mensaje.get("body").toString())
                    .containsEntry("subcode", "ACCESSOR");
        }
        Respuesta conElUltimo = escritor.ejecutar(new DefineConcept(), orden(List.of(recargo)));
        assertThat(conElUltimo.campos()).as(conElUltimo.campos().toString()).containsEntry("status", "applied");
    }

    private static Map<String, Object> orden(List<Map<String, Object>> mensajes) {
        return Map.of("name", "Orden", "responsibility", "Guarda los importes de una compra.",
                "collaborators", List.of(Map.of("name", "importes", "type", "List<Dinero>")), "messages", mensajes);
    }

    /** E-088 (D-086): cada escritura aplicada dice cuántas clases faltan validar con validateSession. */
    @Test
    void unaEscrituraAplicadaInformaLaSesionAbierta() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), catalogo());

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("session", Map.of("open", true, "pending", 1));
    }

    @Test
    void dosMensajesConElMismoSelectorYAridadSonEntradaInvalida() {
        Map<String, Object> mensaje = Map.of("selector", "registrar", "params", List.of("Libro", Map.of("name", "precio",
                "type", "Dinero")), "returnType", "void", "body", "precios.put(libro, precio);");
        Map<String, Object> pedido = new HashMap<>(catalogo());
        pedido.put("messages", List.of(mensaje, mensaje));

        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), pedido);

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unEstadoInternoQueNoEsColeccionNecesitaValorInicial() {
        Respuesta sinInicial = escritor.ejecutar(new DefineConcept(), Map.of("name", "Caja",
                "responsibility", "Acumula lo cobrado en el día.",
                "collaborators", List.of(Map.of("name", "cobrado", "type", "Dinero", "internal", true)),
                "messages", List.of()));
        Respuesta inicialArbitrario = escritor.ejecutar(new DefineConcept(), Map.of("name", "Caja",
                "responsibility", "Acumula lo cobrado en el día.",
                "collaborators", List.of(Map.of("name", "cobrado", "type", "Dinero", "internal", true,
                        "initial", "Dinero.CERO.sumar(Dinero.CERO)")),
                "messages", List.of()));

        assertThat(sinInicial.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(inicialArbitrario.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    // --- E-093 (decisión del usuario, D-091): el estado interno de un concepto puede cambiar ---

    @SafeVarargs
    private static Map<String, Object> cajaQue(Map<String, Object>... mensajes) {
        return Map.of("name", "Caja", "responsibility", "Acumula lo cobrado en el día.",
                "collaborators", List.of(Map.of("name", "libro", "type", "Libro"),
                        Map.of("name", "cobrado", "type", "Dinero", "internal", true, "initial", "Dinero.CERO")),
                "messages", List.of(mensajes));
    }

    private static Map<String, Object> mensaje(String selector, List<Object> params, String body) {
        return Map.of("selector", selector, "params", params, "returnType", "void", "body", body);
    }

    @Test
    void unEstadoInternoConValorInicialSePuedeReasignarDesdeLosMensajesDelConcepto() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), cajaQue(
                mensaje("cobrar", List.of(Map.of("name", "importe", "type", "Dinero")), "cobrado = cobrado.sumar(importe);")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Caja")).contains("private Dinero cobrado = Dinero.CERO;", "private final Libro libro;");
    }

    /** D-161 (tramo 12d): una colección interna puede empezar con List.of de constantes o creaciones con literales. */
    @Test
    void unaColeccionInternaPuedeEmpezarConUnaListaDeValoresIniciales() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), Map.of("name", "Caja",
                "responsibility", "Acumula lo cobrado en el día.",
                "collaborators", List.of(Map.of("name", "cobros", "type", "List<Dinero>", "internal", true,
                        "initial", "List.of(Dinero.CERO, Dinero.CERO)")),
                "messages", List.of(Map.of("selector", "cobrados", "params", List.of(), "returnType", "int",
                        "body", "return cobros.size();"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Caja")).contains("private final List<Dinero> cobros = List.of(Dinero.CERO, Dinero.CERO);");
    }

    @Test
    void unaListaInicialConElementosArbitrariosNoSeAcepta() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), Map.of("name", "Caja",
                "responsibility", "Acumula lo cobrado en el día.",
                "collaborators", List.of(Map.of("name", "cobros", "type", "List<Dinero>", "internal", true,
                        "initial", "List.of(Dinero.CERO.sumar(Dinero.CERO))")),
                "messages", List.of()));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unaColeccionInternaSigueSiendoFinal() {
        escritor.ejecutar(new DefineConcept(), catalogo());

        assertThat(escritor.fuente("Catalogo")).contains("private final Map<Libro, Dinero> precios = new HashMap<>();");
    }

    @Test
    void unSetterDelEstadoInternoSigueRechazadoComoAccesor() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), cajaQue(
                mensaje("cambiarCobrado", List.of(Map.of("name", "otro", "type", "Dinero")), "cobrado = otro;")));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
    }

    @Test
    void unColaboradorDeConstructorNoSePuedeReasignar() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), cajaQue(
                mensaje("olvidar", List.of(), "libro = this.libro;")));

        assertThat(respuesta.campos()).containsEntry("rule", "COMPILE_FAILED");
        assertThat((String) respuesta.campos().get("reason")).contains("final variable libro");
    }

    @Test
    void elEstadoInternoDeOtraInstanciaNoSePuedeAsignar() {
        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), cajaQue(
                mensaje("vaciar", List.of(Map.of("name", "otra", "type", "Caja")), "otra.cobrado = Dinero.CERO;")));

        assertThat(respuesta.campos()).containsEntry("rule", "BODY_SUBSET");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "FOREIGN_FIELD_ASSIGNMENT");
    }

    @Test
    void unConceptoQueYaExisteEsClassExists() {
        Map<String, Object> pedido = new HashMap<>(catalogo());
        pedido.put("name", "Libro");

        Respuesta respuesta = escritor.ejecutar(new DefineConcept(), pedido);

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "CLASS_EXISTS");
    }
}
