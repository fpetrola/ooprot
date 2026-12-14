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
    /**
     * E-109: un mensaje que devuelve tal cual un parámetro del tipo propio es un setter lavado: quien lo usa como
     * "transición" ({@code carrito = carrito.luego(otro)}) guarda lo que le pasaron.
     */
    @ParameterizedTest
    @ValueSource(strings = {"return carrito;", "return (carrito);", "return (Carrito) carrito;"})
    void devolverTalCualUnParametroDelTipoPropioEsAccessor(String cuerpo) {
        Respuesta respuesta = mensaje("Carrito", "luego", List.of("Carrito"), "Carrito", cuerpo);

        assertThat(respuesta.campos()).as(cuerpo).containsEntry("status", "rejected");
        assertThat(respuesta.lista("violations").getFirst()).as(cuerpo).containsEntry("subcode", "ACCESSOR");
    }

    /** Devolver un parámetro de otro tipo no es un setter: un objeto nulo o un descuento sin efecto lo hacen. */
    @Test
    void devolverUnParametroDeOtroTipoNoEsAccessor() {
        Respuesta respuesta = mensaje("Carrito", "conDescuento", List.of("Dinero"), "Dinero", "return dinero;");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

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
            "Cantidad|int||int u = 0;\nu += unidades;\nreturn u;",
            // E-082 (D-076): la alternativa de un chequeo de null sobre el mismo campo es relleno
            "Carrito|Catalogo||return catalogo != null ? catalogo : new Catalogo();",
            "Carrito|Catalogo||return catalogo == null ? new Catalogo() : catalogo;",
            "Carrito|Catalogo||return null != catalogo ? catalogo : new Catalogo();",
            "Carrito|Catalogo||return Optional.ofNullable(catalogo).orElseGet(Catalogo::new);",
            "Carrito|Catalogo||return Optional.ofNullable(catalogo).orElse(new Catalogo());",
            "Carrito|Catalogo||return Objects.requireNonNullElse(catalogo, new Catalogo());",
            "Carrito|Catalogo||return Objects.requireNonNullElseGet(catalogo, Catalogo::new);",
            "Carrito|Catalogo||if (catalogo == null) {\n    return new Catalogo();\n}\nreturn catalogo;",
            "Carrito|Catalogo||if (catalogo != null) {\n    return catalogo;\n}\nreturn new Catalogo();",
            "Carrito|Catalogo|porDefecto:Catalogo|return catalogo != null ? catalogo : porDefecto;",
            "Dinero|BigDecimal||return monto != null ? monto : new BigDecimal(0);",
            // E-083 (D-076): el campo leído a través de otra expresión del propio tipo
            "Carrito|Catalogo||Carrito yo = this;\nreturn yo.catalogo;",
            "Carrito|Catalogo||var yo = this;\nreturn yo.catalogo;",
            "Carrito|Catalogo|otro:Carrito|return otro.catalogo;",
            "Carrito|Catalogo||return new Carrito(catalogo).catalogo;",
            "Carrito|Catalogo||return Optional.of(this).map(yo -> yo.catalogo).get();",
            "Carrito|Catalogo||return ((Carrito) this).catalogo;",
            // E-084 (D-076): lambdas identidad o constantes
            "Carrito|Catalogo||return Optional.of(catalogo).map(c -> c).get();",
            "Carrito|Catalogo||return Optional.of(catalogo).filter(c -> true).get();",
            "Carrito|Catalogo||return Stream.of(catalogo).map(c -> c).findFirst().orElseThrow();",
            "Carrito|Catalogo||return Stream.of(catalogo).filter(c -> true).findFirst().orElseThrow();",
            "Carrito|Catalogo||Function<Catalogo, Catalogo> f = c -> c;\nreturn f.apply(catalogo);",
            "Carrito|Catalogo||UnaryOperator<Catalogo> f = c -> {\n    return c;\n};\nreturn f.apply(catalogo);",
            "Carrito|List<Cantidad>||return cantidades.values().stream().map(c -> c).toList();",
            // Tramo 8b (E-075, P-29): el campo entero entregado a un parámetro funcional o portador del JDK
            "Carrito|Dinero|uso:Function<Catalogo, Dinero>|return uso.apply(catalogo);",
            "Carrito|void|uso:Consumer<Catalogo>|uso.accept(catalogo);",
            "Carrito|void|destino:List<Catalogo>|destino.add(catalogo);",
            "Carrito|void|destino:Map<String, Object>|destino.put(\"catalogo\", catalogo);",
            "Carrito|void|destino:List<Libro>|destino.addAll(cantidades.keySet());",
            // Tramo 8b (E-074, E-085, E-091): la copia local y la conversión a texto de la colección entera
            "Carrito|List<Libro>||List<Libro> copia = new ArrayList<>();\ncopia.addAll(cantidades.keySet());\nreturn copia;",
            "Carrito|List<Libro>||List<Libro> copia = new ArrayList<>();\nfor (Libro libro : cantidades.keySet()) {\n    copia.add(libro);\n}\nreturn copia;",
            "Carrito|List<String>||return cantidades.keySet().stream().map(libro -> libro.toString()).toList();"
    })
    void ningunaFormaDeGetterPorProcedenciaPasa(String caso, @TempDir Path otraRaiz) {
        String[] partes = caso.split("\\|", -1);
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Respuesta respuesta = new Escritor(otraRaiz, modelado).ejecutar(new DefineMessage(), Map.of("class", partes[0],
                    "selector", "actual", "params", parametros(partes[2]), "returnType", partes[1], "body", partes[3],
                    "visibility", "public"));

            assertThat(respuesta.campos()).as(caso).containsEntry("status", "rejected");
            assertThat(respuesta.lista("violations").getFirst()).as(caso).containsEntry("subcode", "ACCESSOR");
        }
    }

    /**
     * Vecinos legítimos: calcular con el campo y otra cosa es comportamiento ({@code Catalogo.precioDe} es
     * {@code precios.get(libro)}). El callback y el volcado en un portador se rechazan desde el tramo 8b (E-075).
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "Carrito|Cantidad|Libro|return cantidades.get(libro);",
            "Cantidad|boolean|minimo:int|return unidades >= minimo;",
            "Cantidad|int|otra:int|return unidades - otra;",
            "Dinero|Dinero|cantidad:int|return new Dinero(monto.multiply(BigDecimal.valueOf(cantidad)));",
            "Carrito|Dinero|Libro|return catalogo.precioDe(libro);"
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

    /**
     * Un método propio identidad blanquea el campo (E-084, D-076): su resultado sale de lo que recibe, así que
     * {@code mismo(catalogo)} vale lo que vale {@code catalogo}. El método identidad en sí no es un getter.
     */
    @ParameterizedTest
    @ValueSource(strings = {"return mismo(catalogo);", "return this.mismo(catalogo);", "Carrito yo = this;\nreturn yo.mismo(catalogo);"})
    void unMetodoPropioIdentidadNoBlanqueaElCampo(String cuerpo, @TempDir Path otraRaiz) {
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Escritor otro = new Escritor(otraRaiz, modelado);
            Respuesta identidad = otro.ejecutar(new DefineMessage(), Map.of("class", "Carrito", "selector", "mismo",
                    "params", List.of(Map.of("name", "valor", "type", "Catalogo")), "returnType", "Catalogo",
                    "body", "return valor;", "visibility", "private"));

            Respuesta getter = otro.ejecutar(new DefineMessage(), Map.of("class", "Carrito", "selector", "actual",
                    "params", List.of(), "returnType", "Catalogo", "body", cuerpo, "visibility", "public"));

            assertThat(identidad.campos()).as(identidad.campos().toString()).containsEntry("status", "applied");
            assertThat(getter.campos()).as(cuerpo).containsEntry("status", "rejected");
            assertThat(getter.lista("violations").getFirst()).as(cuerpo).containsEntry("subcode", "ACCESSOR");
        }
    }

    /**
     * Un elemento de una colección propia no es un getter (D-077): {@code ventas.getLast()} es "la última venta",
     * una pregunta al concepto, y {@code ventas.get(posicion)} elige por lo que pide quien llama. La elección por
     * índice o clave fija sí es un getter (la colección como registro posicional, E-087), y la colección entera,
     * una vista o una copia también (E-074). Y los
     * vecinos de E-083 que no devuelven un campo: el propio objeto, otro del mismo tipo, una copia armada.
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "Cajero|Dinero||return ventas.getLast();",
            "Cajero|Dinero||return ventas.getFirst();",
            "Cajero|Dinero||return ventas.isEmpty() ? Dinero.CERO : ventas.getLast();",
            "Cajero|Dinero|posicion:int|return ventas.get(posicion);",
            "Cajero|Dinero||return ventas.stream().toList().getFirst();",
            "Cajero|Dinero||return ventas.iterator().next();",
            "Cajero|Dinero||return ventas.stream().findFirst().orElseThrow();",
            "Cajero|Dinero||for (Dinero venta : ventas) {\n    return venta;\n}\nreturn Dinero.CERO;",
            "Dinero|Dinero|otro:Dinero|return monto.compareTo(otro.monto) >= 0 ? this : otro;",
            "Dinero|boolean|otro:Dinero|return monto.compareTo(otro.monto) > 0;",
            "Carrito|Carrito||Carrito copia = new Carrito(catalogo);\ncopia.cantidades.putAll(cantidades);\nreturn copia;",
            "Cantidad|Cantidad||return this;"
    })
    void unElementoDeUnaColeccionPropiaNoEsUnGetter(String caso, @TempDir Path otraRaiz) {
        String[] partes = caso.split("\\|", -1);
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Respuesta respuesta = new Escritor(otraRaiz, modelado).ejecutar(new DefineMessage(), Map.of("class", partes[0],
                    "selector", "consulta", "params", parametros(partes[2]), "returnType", partes[1], "body", partes[3],
                    "visibility", "public"));

            assertThat(respuesta.campos()).as(caso + " " + respuesta.campos()).containsEntry("status", "applied");
        }
    }

    /**
     * D-088: un recorte con un límite real o con un parámetro ("las primeras tres", "las primeras N") no es la vista
     * entera; la vista que no puede descartar elementos sí (E-074).
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "Cajero|List<Dinero>||return ventas.subList(0, 3);",
            "Cajero|List<Dinero>|cuantas:int|return ventas.subList(0, Math.min(cuantas, ventas.size()));",
            "Cajero|List<Dinero>||return ventas.stream().limit(3).toList();",
            "Cajero|List<Dinero>|cuantas:int|return ventas.stream().limit(cuantas).toList();",
            "Cajero|List<Dinero>||return ventas.stream().skip(1).toList();"
    })
    void unRecorteRealDeUnaColeccionPropiaNoEsUnGetter(String caso, @TempDir Path otraRaiz) {
        unElementoDeUnaColeccionPropiaNoEsUnGetter(caso, otraRaiz);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "return ventas.subList(0, ventas.size());",
            "return ventas.stream().limit(Long.MAX_VALUE).toList();",
            "return ventas.stream().skip(0).toList();",
            "return ventas.stream().limit(ventas.size()).toList();"
    })
    void laVistaEnteraDeUnaColeccionPropiaEsUnGetter(String cuerpo, @TempDir Path otraRaiz) {
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Respuesta respuesta = new Escritor(otraRaiz, modelado).ejecutar(new DefineMessage(), Map.of("class", "Cajero",
                    "selector", "consulta", "params", List.of(), "returnType", "List<Dinero>", "body", cuerpo,
                    "visibility", "public"));

            assertThat(respuesta.campos()).as(cuerpo).containsEntry("status", "rejected");
            assertThat(respuesta.lista("violations").getFirst()).as(cuerpo).containsEntry("subcode", "ACCESSOR");
            assertThat(String.valueOf(respuesta.campos().get("reason"))).as(cuerpo).doesNotContain("orden");
        }
    }

    /** D-088: la vista ordenada (u ordenada al revés) se rechaza diciendo por qué ordenar no es hacer algo con el estado. */
    @ParameterizedTest
    @ValueSource(strings = {
            "return ventas.stream().sorted((una, otra) -> 0).toList();",
            "return ventas.reversed();"
    })
    void laVistaOrdenadaSeRechazaDiciendoQueOrdenarNoDescartaNada(String cuerpo, @TempDir Path otraRaiz) {
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Respuesta respuesta = new Escritor(otraRaiz, modelado).ejecutar(new DefineMessage(), Map.of("class", "Cajero",
                    "selector", "ordenadas", "params", List.of(), "returnType", "List<Dinero>", "body", cuerpo,
                    "visibility", "public"));

            assertThat(respuesta.lista("violations").getFirst()).as(cuerpo).containsEntry("subcode", "ACCESSOR");
            assertThat(String.valueOf(respuesta.campos().get("reason"))).as(cuerpo)
                    .contains("en otro orden").contains("no descarta").doesNotContain("no hace nada con él");
            assertThat(respuesta.lista("violations").getFirst().get("evidence").toString()).as(cuerpo).contains("ordered=true");
        }
    }

    /** {@code nombre:Tipo} es un parámetro; vacío, ninguno. */
    /**
     * Tramo 8b (E-075, P-29): entregarle a una función un elemento elegido por un parámetro, o pasarle el propio objeto a
     * un parámetro del dominio (doble despacho), no es entregar el estado; el rechazo del getter por argumento nombra el
     * parámetro que recibe el campo.
     */
    @Test
    void entregarUnElementoElegidoOElPropioObjetoNoEsUnGetterYElRechazoNombraAlQueRecibe(@TempDir Path otraRaiz) {
        try (Workspace modelado = Workspace.at(new Dominios(otraRaiz).con("tuslibros-modelado"))) {
            Escritor otro = new Escritor(otraRaiz, modelado);
            Respuesta elegido = otro.ejecutar(new DefineMessage(), Map.of("class", "Catalogo", "selector", "aplicarAlPrecio",
                    "params", List.of("Libro", Map.of("name", "uso", "type", "Function<Dinero, Dinero>")),
                    "returnType", "Dinero", "body", "return uso.apply(precios.get(libro));", "visibility", "public"));
            Respuesta callback = otro.ejecutar(new DefineMessage(), Map.of("class", "Catalogo", "selector", "recorrer",
                    "params", List.of(Map.of("name", "uso", "type", "Consumer<Map<Libro, Dinero>>")),
                    "returnType", "void", "body", "uso.accept(precios);", "visibility", "public"));

            assertThat(elegido.campos()).as(elegido.campos().toString()).containsEntry("status", "applied");
            assertThat(callback.campos()).containsEntry("status", "rejected");
            assertThat(callback.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
            assertThat(String.valueOf(callback.campos().get("reason"))).contains("'uso'");
            assertThat(String.valueOf(callback.campos().get("not_valid"))).contains("destino.add(campo)");
        }
    }

    private static List<Object> parametros(String parametro) {
        return parametro.isEmpty() ? List.of() : List.of(Map.of("name", parametro.substring(0, parametro.indexOf(':')),
                "type", parametro.substring(parametro.indexOf(':') + 1)));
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
