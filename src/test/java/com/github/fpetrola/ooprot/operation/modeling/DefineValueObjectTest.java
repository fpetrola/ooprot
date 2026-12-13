package com.github.fpetrola.ooprot.operation.modeling;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.workspace.Workspace;

/** {@code defineValueObject} (Fase 4): crea un value object inmutable con igualdad por valor. */
class DefineValueObjectTest {

    private static final Map<String, Object> DINERO = Map.of("name", "Dinero",
            "fields", List.of(Map.of("name", "monto", "type", "BigDecimal")),
            "invariants", List.of("monto.signum() >= 0"),
            "operations", List.of(Map.of("selector", "sumar", "params", List.of(Map.of("name", "otro", "type", "Dinero")),
                    "returnType", "Dinero", "body", "return new Dinero(monto.add(otro.monto));")),
            "constants", List.of(Map.of("name", "CERO", "args", List.of("BigDecimal.ZERO"))));

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void dominioVacio() {
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void elEjemploDineroSeAplicaConClaseFinalCamposFinalesInvariantesIgualdadYConstantes() {
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), DINERO);

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Dinero.java"));
        String dinero = escritor.fuente("Dinero");
        assertThat(dinero).contains("import java.math.BigDecimal;", "public final class Dinero",
                "public static final Dinero CERO = new Dinero(BigDecimal.ZERO);", "private final BigDecimal monto;",
                "if (!(monto.signum() >= 0))", "throw new IllegalArgumentException(",
                "public Dinero sumar(Dinero otro)", "public boolean equals(Object", "public int hashCode()");
        assertThat(respuesta.mapa("metrics")).containsKey("after");
    }

    @Test
    void unaFabricaEstaticaSeGeneraConElTipoDelValueObject() {
        Map<String, Object> conFabrica = new java.util.HashMap<>(DINERO);
        conFabrica.put("factories", List.of(Map.of("selector", "pesos", "params", List.of(Map.of("name", "monto", "type", "long")),
                "body", "return new Dinero(BigDecimal.valueOf(monto));")));

        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), conFabrica);

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Dinero")).contains("public static Dinero pesos(long monto)");
    }

    @Test
    void sinOperacionRealLoRechazaEmptyValueObjectYNoEscribe() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Codigo",
                "fields", List.of(Map.of("name", "valor", "type", "String")), "invariants", List.of(),
                "operations", List.of(Map.of("selector", "esIgualA", "params", List.of(Map.of("name", "otro", "type", "Codigo")),
                        "returnType", "boolean", "body", "return valor.equals(otro.valor);"))));

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "EMPTY_VALUE_OBJECT");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void unCampoDeTipoMutableEsMutableVoField() {
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Canasta",
                "fields", List.of(Map.of("name", "items", "type", "List<String>")), "invariants", List.of(),
                "operations", List.of(Map.of("selector", "cuantos", "params", List.of(), "returnType", "int",
                        "body", "return items.size() * 2;"))));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "MUTABLE_VO_FIELD");
    }

    /** E-080: el tipo de cada campo se decide contra una lista de inmutables, no contra una lista de mutables. */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"java.util.List<String>", "java.math.BigDecimal", "Iterable<String>",
        "int[]", "Date", "StringBuilder", "Optional<String>", "Object", "Carrito", "AtomicInteger"})
    void unCampoQueNoEsDeUnTipoInmutableConocidoEsMutableVoField(String tipo) {
        new com.github.fpetrola.ooprot.fixture.Dominios(raiz).conFuente("Carrito.java", """
                package com.empresa.proyecto.domain;

                /** Junta libros. */
                public class Carrito {
                    private int libros;

                    public void agregar() {
                        libros = libros + 1;
                    }
                }
                """);
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Valor",
                "fields", List.of(Map.of("name", "dato", "type", tipo)), "invariants", List.of(),
                "operations", List.of(Map.of("selector", "esIgualA", "params", List.of(Map.of("name", "otro", "type", "Valor")),
                        "returnType", "int", "body", "return otro.hashCode() * 31 + 7;"))));

        assertThat(respuesta.campos()).as(tipo + " " + respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).as(tipo).containsEntry("subcode", "MUTABLE_VO_FIELD");
    }

    /** Un tipo inmutable escrito con su nombre calificado se rechaza, pero el mensaje pide el nombre simple (Fase 5). */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"java.math.BigDecimal", "java.time.LocalDate"})
    void unTipoInmutableConNombreCalificadoPideElNombreSimple(String tipo) {
        String simple = tipo.substring(tipo.lastIndexOf('.') + 1);

        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Valor",
                "fields", List.of(Map.of("name", "dato", "type", tipo)), "invariants", List.of(),
                "operations", List.of(Map.of("selector", "esIgualA", "params", List.of(Map.of("name", "otro", "type", "Valor")),
                        "returnType", "int", "body", "return otro.hashCode() * 31 + 7;"))));

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "MUTABLE_VO_FIELD");
        assertThat(respuesta.campos().get("reason").toString()).contains("nombre simple").contains("'" + simple + "'");
        assertThat(respuesta.campos().get("required").toString()).contains(simple);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"int", "Integer", "String", "BigDecimal", "BigInteger",
        "LocalDate", "Instant", "Moneda", "Unidad"})
    void unCampoDeUnTipoInmutableSeAcepta(String tipo) {
        new com.github.fpetrola.ooprot.fixture.Dominios(raiz).conFuente("Moneda.java", """
                package com.empresa.proyecto.domain;

                public enum Moneda {
                    PESO, DOLAR;
                }
                """).conFuente("Unidad.java", """
                package com.empresa.proyecto.domain;

                public record Unidad(String simbolo) {
                    public boolean esDe(String otro) {
                        return simbolo.equalsIgnoreCase(otro);
                    }
                }
                """);
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Valor",
                "fields", List.of(Map.of("name", "dato", "type", tipo)), "invariants", List.of(),
                "operations", List.of(Map.of("selector", "combinadoCon", "params", List.of(Map.of("name", "otro", "type", "Valor")),
                        "returnType", "int", "body", "return otro.hashCode() * 31 + 7;"))));

        assertThat(respuesta.campos()).as(tipo + " " + respuesta.campos()).containsEntry("status", "applied");
    }

    @Test
    void asignarUnCampoEnUnaOperacionEsMutableVoField() {
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Contador",
                "fields", List.of(Map.of("name", "valor", "type", "int")), "invariants", List.of(),
                "operations", List.of(Map.of("selector", "avanzar", "params", List.of(), "returnType", "void",
                        "body", "valor++;"))));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "MUTABLE_VO_FIELD");
    }

    @Test
    void unaInvarianteQueNoEsBooleanaEsUnaEntradaInvalida() {
        Map<String, Object> pedido = new java.util.HashMap<>(DINERO);
        pedido.put("invariants", List.of("monto = null"));

        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), pedido);

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(respuesta.campos().get("evidence").toString()).contains("invariants[0]");
    }

    @Test
    void unaOperacionQueSoloDevuelveElCampoNoSePuedeGenerar() {
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Dinero",
                "fields", List.of(Map.of("name", "monto", "type", "BigDecimal")), "invariants", List.of(),
                "operations", List.of(
                        Map.of("selector", "sumar", "params", List.of(Map.of("name", "otro", "type", "Dinero")),
                                "returnType", "Dinero", "body", "return new Dinero(monto.add(otro.monto));"),
                        Map.of("selector", "monto", "params", List.of(), "returnType", "BigDecimal",
                                "body", "return monto;"))));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "ACCESSOR");
    }

    @Test
    void unValueObjectQueYaExisteEsClassExists() {
        escritor.ejecutar(new DefineValueObject(), DINERO);

        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), DINERO);

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "CLASS_EXISTS");
    }

    @Test
    void sinCamposEsUnaEntradaInvalida() {
        Respuesta respuesta = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Nada", "fields", List.of(),
                "invariants", List.of(), "operations", List.of()));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unNombreConSufijoProhibidoLoRechazaNaming() {
        Map<String, Object> pedido = new java.util.HashMap<>(DINERO);
        pedido.put("name", "DineroDTO");
        pedido.put("constants", List.of());
        pedido.put("operations", List.of(Map.of("selector", "sumar", "params", List.of(Map.of("name", "otro", "type", "DineroDTO")),
                "returnType", "DineroDTO", "body", "return new DineroDTO(monto.add(otro.monto));")));

        assertThat(escritor.ejecutar(new DefineValueObject(), pedido).campos()).containsEntry("rule", "NAMING");
    }
}
