package com.github.fpetrola.ooprot.rules.structure;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

class PrimitiveCollaboratorTest {

    private static final String LIBRO = "/** Un libro. */\npublic class Libro {\n}\n";
    private static final String DINERO = """
            public final class Dinero {
                private final java.math.BigDecimal monto;

                public Dinero(java.math.BigDecimal monto) {
                    this.monto = monto;
                }

                public Dinero sumar(Dinero otro) {
                    return new Dinero(monto.add(otro.monto));
                }

                public boolean equals(Object otro) {
                    return otro instanceof Dinero dinero && dinero.monto.equals(monto);
                }

                public int hashCode() {
                    return monto.hashCode();
                }
            }
            """;

    @TempDir
    Path raiz;

    private final PrimitiveCollaborator regla = new PrimitiveCollaborator(DominioDePrueba.PERFIL);

    @ParameterizedTest
    @ValueSource(strings = {"String", "int", "Long", "List<String>", "Map<String, Libro>", "Object", "java.util.List<java.lang.String>",
        "Optional<Integer>", "int[]", "java.math.BigDecimal", "Map<Libro, List<Long>>", "List<? extends CharSequence>",
        "java.util.UUID", "StringBuilder", "java.util.List", "java.util.Map", "java.util.Properties",
        "java.util.concurrent.atomic.AtomicBoolean", "java.util.Date", "java.net.URI", "java.nio.file.Path",
        "List<?>", "java.util.StringJoiner", "java.util.OptionalInt", "java.util.function.BooleanSupplier", "java.util.Locale",
        "java.util.Currency", "Enum<?>", "Class<?>", "java.util.stream.IntStream", "java.util.TimeZone",
        "java.text.DecimalFormat", "ThreadLocal<Libro>", "java.util.concurrent.ExecutorService", "java.nio.CharBuffer", "Void"})
    void rechazaUnColaboradorPrimitivoOUnaColeccionDePrimitivos(String tipo) {
        List<Violation> violaciones = violaciones(conceptoCon(tipo));

        assertThat(enMiembros(violaciones)).containsExactly("PRIMITIVE_TYPE@colaborador");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineValueObject").contains("addCollaborator");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Dinero", "Map<Libro, Dinero>", "java.time.Instant", "List<Libro>", "java.util.List<Libro>",
        "java.util.Set<Dinero>", "Libro[]", "java.time.LocalDate", "java.time.Year", "java.time.Duration",
        "List<? extends Libro>"})
    void aceptaColaboradoresDelDominioDelTiempoYColeccionesDeEllos(String tipo) {
        assertThat(violaciones(conceptoCon(tipo))).isEmpty();
    }

    /** E-063: heredar de una colección o un mapa del JDK es una bolsa de datos con nombre. */
    @ParameterizedTest
    @ValueSource(strings = {"java.util.HashMap<String, Object>", "java.util.ArrayList<Libro>", "java.util.AbstractMap<Libro, Dinero>"})
    void rechazaUnTipoQueHeredaDeUnaColeccionDelJdk(String supertipo) {
        String codigo = "/** Guarda libros. */\npublic abstract class Estante extends " + supertipo + " {\n}\n";

        assertThat(codigos(DominioDePrueba.con(raiz, Map.of("Estante", codigo, "Libro", LIBRO, "Dinero", DINERO))
                .violaciones("Estante", regla))).containsExactly("PRIMITIVE_COLLABORATOR/COLLECTION_SUPERTYPE");
    }

    @Test
    void unValueObjectPuedeTenerCamposPrimitivosYLasConstantesNoSonColaboradores() {
        assertThat(DominioDePrueba.con(raiz, Map.of("Dinero", DINERO, "Libro", LIBRO)).violaciones("Dinero", regla)).isEmpty();
        assertThat(violaciones("""
                /** Junta libros. */
                public class Carrito {
                    private static final int MAXIMO = 10;
                    private final java.util.List<Libro> libros = new java.util.ArrayList<>();
                }
                """)).isEmpty();
    }

    @Test
    void unTipoQueNoResuelveFallaCerrado() {
        DominioDePrueba dominio = DominioDePrueba.con(raiz, Map.of("Carrito", conceptoCon("Fantasma")));

        assertThatThrownBy(() -> dominio.violaciones("Carrito", regla)).isInstanceOf(RejectedException.class)
                .hasMessageStartingWith("UNRESOLVED_TYPE");
    }

    // --- evasión más barata (E-048): agregarle equals al concepto lo vuelve value object; queda abierta ---

    @Test
    void elConceptoDisfrazadoDeValueObjectPasaYQuedaAbierto() {
        assertThat(violaciones("""
                /** Junta libros. */
                public class Carrito {
                    private final String cliente;

                    public Carrito(String cliente) {
                        this.cliente = cliente;
                    }

                    public boolean equals(Object otro) {
                        return false;
                    }
                }
                """)).isEmpty();
    }

    private static String conceptoCon(String tipo) {
        return """
                import java.util.List;
                import java.util.Map;
                import java.util.Optional;

                /** Junta libros. */
                public class Carrito {
                    private %s colaborador;
                }
                """.formatted(tipo);
    }

    private List<Violation> violaciones(String carrito) {
        return DominioDePrueba.con(raiz, Map.of("Carrito", carrito, "Libro", LIBRO, "Dinero", DINERO))
                .violaciones("Carrito", regla);
    }
}
