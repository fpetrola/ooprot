package com.github.fpetrola.ooprot.operation.modeling;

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

/** {@code addCollaborator} (Fase 4): agrega un colaborador y reescribe los {@code new} que construyen la clase. */
class AddCollaboratorTest {

    private static final String DESCUENTO = """
            package com.empresa.proyecto.domain;

            import java.math.BigDecimal;
            import java.util.Objects;

            public final class Descuento {
                public static final Descuento NINGUNO = new Descuento(BigDecimal.ZERO);
                private final BigDecimal porcentaje;

                public Descuento(BigDecimal porcentaje) {
                    this.porcentaje = porcentaje;
                }

                public Dinero aplicadoA(Dinero precio) {
                    return new Dinero(precio.monto().subtract(precio.monto().multiply(porcentaje)));
                }

                @Override
                public boolean equals(Object objeto) {
                    return objeto instanceof Descuento comparado && Objects.equals(porcentaje, comparado.porcentaje);
                }

                @Override
                public int hashCode() {
                    return Objects.hash(porcentaje);
                }
            }
            """;

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void tusLibros() {
        Dominios dominios = new Dominios(raiz);
        dominios.con("tuslibros");
        dominios.conFuente("Descuento.java", DESCUENTO);
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void agregaElParametroAlConstructorYReescribeCadaNewConElArgumentoDeSuDueno() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", "Descuento.NINGUNO")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Cajero.java",
                        "src/main/java/com/empresa/proyecto/domain/Carrito.java"));
        assertThat(escritor.fuente("Carrito")).contains("private final Descuento descuento;",
                "public Carrito(Catalogo catalogo, Descuento descuento)", "this.descuento = descuento;");
        assertThat(escritor.fuente("Cajero")).contains("new Carrito(catalogo, Descuento.NINGUNO)");
        assertThat(respuesta.mapa("metrics").get("after").toString()).contains("Cajero", "Carrito");
    }

    @Test
    void laClaveDeUnPuntoDeLlamadaTambienPuedeSerElArchivo() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero.java", "Descuento.NINGUNO")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    @Test
    void sinArgumentoParaUnPuntoDeLlamadaEsPreconditionFailedConLosDuenosQueFaltanYNoEscribe() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento"));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "MISSING_CONSTRUCTOR_ARGS");
        assertThat(respuesta.campos().get("evidence").toString()).contains("Cajero");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void unaClaveQueNoConstruyeLaClaseSeRechaza() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", "Descuento.NINGUNO", "Libro", "Descuento.NINGUNO")));

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "UNKNOWN_CONSTRUCTOR_ARGS");
    }

    @Test
    void unColaboradorInternoNoTocaElConstructorNiLosPuntosDeLlamada() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "internal", true, "initial", "Descuento.NINGUNO"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Carrito.java"));
        // E-093 (D-091): el estado interno con valor inicial no es final, para que los mensajes lo puedan cambiar.
        assertThat(escritor.fuente("Carrito")).contains("private Descuento descuento = Descuento.NINGUNO;",
                "public Carrito(Catalogo catalogo)");
        assertThat(escritor.fuente("Carrito").indexOf("private Descuento descuento"))
                .isLessThan(escritor.fuente("Carrito").indexOf("public Carrito("));
    }

    /**
     * Revisión de la Fase 6 (P-13, comportamiento vigente): un estado interno primitivo con un literal llega a
     * PRIMITIVE_COLLABORATOR, que dice por qué y sugiere un value object, en lugar de un INVALID_INPUT sobre la forma
     * de initial.
     */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource(delimiter = '|', value = {"boolean | false", "int | 0", "String | \"\"",
            "Integer | 0"})
    void unEstadoInternoPrimitivoLoRechazaPrimitiveCollaboratorSugiriendoUnValueObject(String tipo, String inicial) {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "activo",
                "type", tipo, "internal", true, "initial", inicial));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRIMITIVE_COLLABORATOR");
        assertThat(respuesta.campos().get("required").toString()).contains("value object");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void unaClaseSinConstructorRecibeUnoConElColaborador() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Catalogo", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of()));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Catalogo")).contains("public Catalogo(Descuento descuento)");
    }

    @Test
    void unColaboradorPrimitivoLoRechazaPrimitiveCollaborator() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "cliente",
                "type", "String", "constructorArgs", Map.of("Cajero", "\"anonimo\"")));

        assertThat(respuesta.campos()).containsEntry("rule", "PRIMITIVE_COLLABORATOR");
    }

    @Test
    void soloUnConceptoRecibeColaboradores() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Dinero", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of()));

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "NOT_A_CONCEPT");
    }

    @Test
    void unCampoQueYaExisteEsFieldExists() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "catalogo",
                "type", "Catalogo", "constructorArgs", Map.of("Cajero", "catalogo")));

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "FIELD_EXISTS");
    }

    @Test
    void unArgumentoConCodigoInyectadoEsEntradaInvalida() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", "Descuento.NINGUNO); System.exit(0")));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(respuesta.campos().get("evidence").toString()).contains("constructorArgs.Cajero");
    }

    /** E-079: {@code null} como argumento de los puntos de llamada, también envuelto. */
    @ParameterizedTest
    @ValueSource(strings = {"null", "(null)", "(Descuento) null", "true ? null : Descuento.NINGUNO",
        "java.util.Objects.requireNonNullElse(null, Descuento.NINGUNO)"})
    void nullComoArgumentoEsEntradaInvalida(String argumento) {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", argumento)));

        assertThat(respuesta.campos()).as(argumento).containsEntry("rule", "INVALID_INPUT");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "NULL_VALUE");
    }

    @Test
    void nullComoValorInicialEsEntradaInvalida() {
        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "internal", true, "initial", "new Descuento(null)"));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "NULL_VALUE");
    }

    /** Los {@code new} fuera del paquete de dominio (aplicación, tests) no los puede reescribir: se listan. */
    @Test
    void unNewFueraDelDominioEsPreconditionFailedConLosSitios() throws java.io.IOException {
        Path main = raiz.resolve("src/main/java/com/empresa/proyecto/app/Main.java");
        java.nio.file.Files.createDirectories(main.getParent());
        java.nio.file.Files.writeString(main, """
                package com.empresa.proyecto.app;

                import com.empresa.proyecto.domain.Carrito;
                import com.empresa.proyecto.domain.Catalogo;

                public class Main {
                    public static void main(String[] args) {
                        new Carrito(new Catalogo());
                    }
                }
                """);
        Path prueba = raiz.resolve("src/test/java/com/empresa/proyecto/domain/CarritoTest.java");
        java.nio.file.Files.createDirectories(prueba.getParent());
        java.nio.file.Files.writeString(prueba, """
                package com.empresa.proyecto.domain;

                class CarritoTest {
                    Carrito carrito = new Carrito(new Catalogo());
                }
                """);
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", "Descuento.NINGUNO")));

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "CONSTRUCTION_OUTSIDE_DOMAIN");
        assertThat(respuesta.campos().get("evidence").toString()).contains("src/main/java/com/empresa/proyecto/app/Main.java",
                "src/test/java/com/empresa/proyecto/domain/CarritoTest.java");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    /** {@code Carrito::new}, {@code super(...)} de una subclase y una subclase anónima: no se reescriben, se listan. */
    @ParameterizedTest
    @ValueSource(strings = {
        "public java.util.function.Function<Catalogo, Carrito> fabrica() { return Carrito::new; }",
        "public Carrito especial() { return new Carrito(catalogo) { }; }"
    })
    void unaConstruccionQueNoSePuedeReescribirSeLista(String metodo) {
        new Dominios(raiz).conFuente("Cajero.java", """
                package com.empresa.proyecto.domain;

                /** Cobra los carritos. */
                public class Cajero {

                    private final Catalogo catalogo;

                    public Cajero(Catalogo catalogo) {
                        this.catalogo = catalogo;
                    }

                    public Carrito carritoNuevo() {
                        return new Carrito(catalogo);
                    }

                    %s
                }
                """.formatted(metodo));

        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", "Descuento.NINGUNO")));

        assertThat(respuesta.campos()).as(metodo).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "UNSUPPORTED_CONSTRUCTION");
        assertThat(respuesta.campos().get("evidence").toString()).contains("Cajero");
    }

    @Test
    void unaSubclaseQueLlamaASuperSeLista() {
        new Dominios(raiz).conFuente("CarritoMayorista.java", """
                package com.empresa.proyecto.domain;

                /** Junta los libros de un mayorista. */
                public class CarritoMayorista extends Carrito {

                    public CarritoMayorista(Catalogo catalogo) {
                        super(catalogo);
                    }
                }
                """);

        Respuesta respuesta = escritor.ejecutar(new AddCollaborator(), Map.of("class", "Carrito", "name", "descuento",
                "type", "Descuento", "constructorArgs", Map.of("Cajero", "Descuento.NINGUNO")));

        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "UNSUPPORTED_CONSTRUCTION");
        assertThat(respuesta.campos().get("evidence").toString()).contains("CarritoMayorista");
    }
}
