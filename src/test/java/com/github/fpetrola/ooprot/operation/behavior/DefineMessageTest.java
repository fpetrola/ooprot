package com.github.fpetrola.ooprot.operation.behavior;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.workspace.Workspace;

/** {@code defineMessage} (Fase 4): agrega un mensaje a una clase; no hay forma de agregar un accesor. */
class DefineMessageTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void tusLibros() {
        new Dominios(raiz).con("tuslibros");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta mensaje(String clase, String selector, List<Object> params, String retorno, String cuerpo) {
        return escritor.ejecutar(new DefineMessage(), Map.of("class", clase, "selector", selector, "params", params,
                "returnType", retorno, "body", cuerpo, "visibility", "public"));
    }

    @Test
    void agregaUnMensajeDeNegocioConLosImportsQueFaltan() {
        Respuesta respuesta = mensaje("Carrito", "cantidadDe", List.of("Libro"), "long",
                "return libros.stream().filter(otro -> otro.equals(libro)).count();");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Carrito.java"));
        assertThat(escritor.fuente("Carrito")).contains("public long cantidadDe(Libro libro)");
        assertThat(respuesta.mapa("metrics")).containsKeys("before", "after");
    }

    @Test
    void sePuedeAgregarUnMensajeAUnRecord() {
        Respuesta respuesta = mensaje("Dinero", "esMayorQue", List.of(Map.of("name", "otro", "type", "Dinero")), "boolean",
                "return monto.compareTo(otro.monto) > 0;");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    /** Criterio de la Fase 4: no hay forma de generar un getter o un setter con defineMessage. */
    @ParameterizedTest
    @ValueSource(strings = {
            "darCatalogo|Catalogo||return catalogo;",
            "catalogo|Catalogo||return (catalogo);",
            "catalogoActual|Catalogo||Catalogo actual = this.catalogo; return actual;",
            "copiaDeLibros|List<Libro>||return List.copyOf(libros);",
            "librosVisibles|List<Libro>||return Collections.unmodifiableList(libros);",
            "primerLibro|Libro||return libros.get(0);",
            "catalogoOpcional|Optional<Catalogo>||return Optional.ofNullable(catalogo);",
            "catalogoPara|Catalogo|Libro|return catalogo;"
    })
    void ningunGetterDisfrazadoPasa(String caso) {
        String[] partes = caso.split("\\|", -1);
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = mensaje("Carrito", partes[0], partes[2].isEmpty() ? List.of() : List.of(partes[2]), partes[1],
                partes[3]);

        assertThat(respuesta.campos()).as(caso).containsEntry("status", "rejected");
        assertThat(respuesta.lista("violations").getFirst()).as(caso).containsEntry("subcode", "ACCESSOR");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    /**
     * Las formas de getter del revisor de la Fase 4 (D-069, E-072 a E-074): un mensaje es un accesor si lo que
     * devuelve sale del estado propio, siguiendo alias, ramas, envoltorios, vistas e identidades.
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "Carrito|Catalogo||return this.catalogo;",
            "Carrito|Catalogo||return Optional.of(catalogo).get();",
            "Carrito|Catalogo||return Optional.of(catalogo).orElseThrow();",
            "Carrito|Catalogo||return List.of(catalogo).get(0);",
            "Carrito|Catalogo||return List.of(catalogo).getFirst();",
            "Carrito|Catalogo||return Stream.of(catalogo).findFirst().orElseThrow();",
            "Carrito|Catalogo||return true ? catalogo : catalogo;",
            "Carrito|Catalogo||if (catalogo != null) { return catalogo; }\nthrow new IllegalStateException();",
            "Carrito|Catalogo||Catalogo[] c = { catalogo };\nreturn c[0];",
            "Carrito|Catalogo||try { return catalogo; } finally { }",
            "Carrito|Catalogo||Supplier<Catalogo> s = () -> catalogo;\nreturn s.get();",
            "Carrito|Catalogo||for (Catalogo c : List.of(catalogo)) { return c; }\nthrow new IllegalStateException();",
            "Carrito|Catalogo||Catalogo a = catalogo;\nCatalogo b = a;\nreturn b;",
            "Carrito|Catalogo||Catalogo a;\na = catalogo;\nreturn a;",
            "Carrito|Catalogo||return switch (1) { default -> catalogo; };",
            "Carrito|Catalogo||return Objects.requireNonNull(catalogo, \"x\");",
            "Carrito|Catalogo||return Objects.requireNonNullElse(catalogo, catalogo);",
            "Carrito|Catalogo||return cantidades.isEmpty() ? catalogo : catalogo;",
            "Carrito|Catalogo||cantidades.size();\nreturn catalogo;",
            "Carrito|Map<Libro, Cantidad>||return cantidades;",
            "Carrito|Set<Map.Entry<Libro, Cantidad>>||return cantidades.entrySet();",
            "Carrito|Set<Map.Entry<Libro, Cantidad>>||return new HashMap<>(cantidades).entrySet();",
            "Carrito|Set<Libro>||return cantidades.keySet();",
            "Carrito|Collection<Cantidad>||return cantidades.values();",
            "Carrito|Map<Libro, Cantidad>||return cantidades.entrySet().stream().collect(Collectors.toMap(e -> e.getKey(), e -> e.getValue()));",
            "Carrito|Map<Libro, Cantidad>||return new TreeMap<>(cantidades);",
            "Carrito|List<Cantidad>||return cantidades.values().stream().toList();",
            "Carrito|Object[]||return new Object[] { catalogo, cantidades };",
            "Carrito|Map<String, Object>||return Map.of(\"catalogo\", catalogo, \"cantidades\", cantidades);",
            "Dinero|BigDecimal||return monto;",
            "Dinero|BigDecimal||return monto.add(BigDecimal.ZERO);",
            "Dinero|String||return monto.toString();",
            "Dinero|BigDecimal||return monto.negate().negate();",
            "Dinero|BigDecimal||return monto.multiply(BigDecimal.ONE);",
            "Dinero|double||return monto.doubleValue();",
            "Dinero|BigDecimal||return monto.setScale(2);",
            "Libro|String||return isbn.toString();",
            "Libro|String||return isbn.trim();",
            "Libro|String||return String.valueOf(isbn);",
            "Libro|String||return isbn.substring(0);",
            "Libro|String||return isbn + \"\";",
            "Cantidad|int||return unidades - 0;",
            "Cantidad|int||return -(-unidades);",
            "Cantidad|int||return Math.max(unidades, unidades);",
            "Cantidad|Integer||return Integer.valueOf(unidades);",
            "Cantidad|int||return unidades / 1;",
            "Cantidad|int||int u = 0;\nu += unidades;\nreturn u;"
    })
    void ningunaFormaDeGetterPorProcedenciaPasa(String caso, @TempDir Path otraRaiz) {
        String[] partes = caso.split("\\|", -1);
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Respuesta respuesta = new Escritor(otraRaiz, modelado).ejecutar(new DefineMessage(), Map.of("class", partes[0],
                    "selector", "actual", "params", List.of(), "returnType", partes[1], "body", partes[3],
                    "visibility", "public"));

            assertThat(respuesta.campos()).as(caso).containsEntry("status", "rejected");
            assertThat(respuesta.lista("violations").getFirst()).as(caso).containsEntry("subcode", "ACCESSOR");
        }
    }

    /**
     * Vecinos legítimos: calcular con el campo y otra cosa es comportamiento ({@code Catalogo.precioDe} es
     * {@code precios.get(libro)}). El callback y el volcado en un portador quedan en E-075 (Fase 8).
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "Carrito|Cantidad|Libro|return cantidades.get(libro);",
            "Cantidad|boolean|minimo:int|return unidades >= minimo;",
            "Cantidad|int|otra:int|return unidades - otra;",
            "Dinero|Dinero|cantidad:int|return new Dinero(monto.multiply(BigDecimal.valueOf(cantidad)));",
            "Carrito|Dinero|Libro|return catalogo.precioDe(libro);",
            "Carrito|Dinero|uso:Function<Catalogo, Dinero>|return uso.apply(catalogo);"
    })
    void calcularConElCampoNoEsUnGetter(String caso, @TempDir Path otraRaiz) {
        String[] partes = caso.split("\\|", -1);
        Object parametro = partes[2].contains(":")
                ? Map.of("name", partes[2].substring(0, partes[2].indexOf(':')), "type", partes[2].substring(partes[2].indexOf(':') + 1))
                : partes[2];
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Respuesta respuesta = new Escritor(otraRaiz, modelado).ejecutar(new DefineMessage(), Map.of("class", partes[0],
                    "selector", "calcular", "params", List.of(parametro), "returnType", partes[1], "body", partes[3],
                    "visibility", "public"));

            assertThat(respuesta.campos()).as(caso + " " + respuesta.campos()).containsEntry("status", "applied");
        }
    }

    @Test
    void unSetterConNombreDeNegocioTampocoPasa() {
        escritor.ejecutar(new DefineMessage(), Map.of("class", "Libro", "selector", "corregir", "params",
                List.of(Map.of("name", "nuevo", "type", "Isbn")), "returnType", "void", "body", "this.isbn = nuevo;",
                "visibility", "public"));

        Respuesta fluido = mensaje("Libro", "conIsbn", List.of(Map.of("name", "nuevo", "type", "Isbn")), "Libro",
                "this.isbn = nuevo; return this;");

        assertThat(fluido.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
    }

    @Test
    void unSelectorReservadoLoRechazaReservedSelector() {
        Respuesta respuesta = mensaje("Carrito", "getTotal", List.of(), "Dinero", "return total();");

        assertThat(respuesta.campos()).containsEntry("rule", "RESERVED_SELECTOR");
    }

    @Test
    void unMensajeQueEnvidiaLosDatosDeOtraClaseLoRechazaFeatureEnvyConLaEvidenciaDeMcp2(@TempDir Path otraRaiz) {
        try (Workspace envidia = Workspace.at(new Dominios(otraRaiz).con("contrato-envidia"))) {
            Respuesta respuesta = new Escritor(otraRaiz, envidia).ejecutar(new DefineMessage(), Map.of("class", "Cajero",
                    "selector", "total", "params", List.of("Carrito"), "returnType", "Dinero", "visibility", "public",
                    "body", "return carrito.subtotal().sumar(carrito.impuestos()).sumar(carrito.envio()).sumar(carrito.recargo());"));

            assertThat(respuesta.campos()).containsEntry("rule", "FEATURE_ENVY")
                    .containsEntry("reason", "El método usa 4 datos de 'Carrito' y ninguno propio.");
            assertThat(respuesta.lista("evidence").getFirst()).containsEntry("method", "total").containsEntry("LAA", 0.0)
                    .containsEntry("ATFD", 4);
            assertThat(respuesta.campos().get("required").toString()).contains("defineMessage(Carrito, 'total'");
        }
    }

    /**
     * Una clase con deuda heredada que solo menciona a la tocada no bloquea la escritura: de ella solo cuenta
     * lo que la escritura introduce (D-068). La tocada, en cambio, tiene que quedar bien.
     */
    @Test
    void laDeudaPreexistenteDeUnaClaseQueSoloMencionaALaTocadaNoBloquea(@TempDir Path otraRaiz) {
        try (Workspace envidia = Workspace.at(new Dominios(otraRaiz).con("contrato-envidia"))) {
            Escritor otro = new Escritor(otraRaiz, envidia);

            Respuesta enDinero = otro.ejecutar(new DefineMessage(), Map.of("class", "Dinero", "selector", "esMayorQue",
                    "params", List.of(Map.of("name", "otro", "type", "Dinero")), "returnType", "boolean",
                    "visibility", "public", "body", "return monto.compareTo(otro.monto) > 0;"));
            Respuesta enCarrito = otro.ejecutar(new DefineMessage(), Map.of("class", "Carrito", "selector", "esCaro",
                    "params", List.of(), "returnType", "boolean", "visibility", "public",
                    "body", "return subtotal.esMayorQue(recargo);"));

            assertThat(enDinero.campos()).containsEntry("status", "applied");
            assertThat(enCarrito.campos()).containsEntry("rule", "DATA_CLASS");
        }
    }

    @Test
    void unMensajeQueYaExisteEsMessageExists() {
        Respuesta respuesta = mensaje("Carrito", "agregar", List.of("Libro"), "void", "libros.add(libro);");

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "MESSAGE_EXISTS");
    }

    @Test
    void unaClaseQueNoExisteEsClassNotFound() {
        Respuesta respuesta = mensaje("Editorial", "publicar", List.of(), "void", "return;");

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "CLASS_NOT_FOUND");
    }

    @Test
    void laVisibilidadEsObligatoriaYSoloPublicOPrivate() {
        Respuesta sinVisibilidad = escritor.ejecutar(new DefineMessage(), Map.of("class", "Carrito", "selector", "vaciar",
                "params", List.of(), "returnType", "void", "body", "libros.clear();"));
        Respuesta protegido = escritor.ejecutar(new DefineMessage(), Map.of("class", "Carrito", "selector", "vaciar",
                "params", List.of(), "returnType", "void", "body", "libros.clear();", "visibility", "protected"));

        assertThat(sinVisibilidad.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(protegido.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unCuerpoQueNoCompilaEsCompileFailed() {
        Respuesta respuesta = mensaje("Carrito", "vaciar", List.of(), "void", "inexistente.clear();");

        assertThat(respuesta.campos()).containsEntry("rule", "COMPILE_FAILED");
    }

    @Test
    void unCuerpoConCodigoFueraDelFragmentoEsEntradaInvalida() {
        Respuesta respuesta = mensaje("Carrito", "vaciar", List.of(), "void", "libros.clear(); } public void x() {");

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
    }
}
