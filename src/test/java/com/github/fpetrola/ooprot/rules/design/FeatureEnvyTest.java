package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.evidencia;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** {@code FEATURE_ENVY} (Fase 4): un método que usa más datos de otra clase que propios. */
class FeatureEnvyTest {

    /** Una clase de datos con cuatro atributos y sus accesores (la deuda que deja la envidia). */
    private static final String PEDIDO = """
            /** Un pedido de un cliente. */
            public class Pedido {
                private final java.math.BigDecimal subtotal;
                private final java.math.BigDecimal impuestos;
                private final java.math.BigDecimal envio;
                private final java.math.BigDecimal descuento;

                public Pedido(java.math.BigDecimal subtotal, java.math.BigDecimal impuestos, java.math.BigDecimal envio,
                        java.math.BigDecimal descuento) {
                    this.subtotal = subtotal;
                    this.impuestos = impuestos;
                    this.envio = envio;
                    this.descuento = descuento;
                }

                public java.math.BigDecimal subtotal() { return subtotal; }
                public java.math.BigDecimal impuestos() { return impuestos; }
                public java.math.BigDecimal envio() { return envio; }
                public java.math.BigDecimal descuento() { return descuento; }

                public java.math.BigDecimal total() {
                    return subtotal.add(impuestos).add(envio).subtract(descuento);
                }
            }
            """;

    private static final String ETIQUETA = """
            /** El nombre de una caja. */
            public class Etiqueta {
                private final String texto;
                private final String color;

                public Etiqueta(String texto, String color) {
                    this.texto = texto;
                    this.color = color;
                }

                public String texto() { return texto; }
                public String color() { return color; }
            }
            """;

    private static final String SELLO = """
            /** La marca de una caja. */
            public class Sello {
                private final String tinta;

                public Sello(String tinta) {
                    this.tinta = tinta;
                }

                public String tinta() { return tinta; }
            }
            """;

    @TempDir
    Path raiz;

    private final FeatureEnvy regla = new FeatureEnvy(DominioDePrueba.PERFIL);

    private List<Violation> violacionesDe(String cajero) {
        Map<String, String> clases = new HashMap<>(Map.of("Pedido", PEDIDO, "Etiqueta", ETIQUETA, "Sello", SELLO));
        clases.put("Cajero", cajero);
        return DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla);
    }

    @Test
    void rechazaUnMetodoQueUsaCuatroDatosDeOtraClaseYNingunoPropio() {
        List<Violation> violaciones = violacionesDe("""
                /** Cobra pedidos. */
                public class Cajero {
                    public java.math.BigDecimal total(Pedido pedido) {
                        return pedido.subtotal().add(pedido.impuestos()).add(pedido.envio()).subtract(pedido.descuento());
                    }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("FEATURE_ENVY/");
        assertThat(enMiembros(violaciones)).containsExactly("@total/1");
        assertThat(evidencia(violaciones.getFirst()).getFirst()).containsEntry("class", "com.empresa.proyecto.domain.Cajero")
                .containsEntry("method", "total").containsEntry("LAA", 0.0).containsEntry("ATFD", 4)
                .containsEntry("provider", "com.empresa.proyecto.domain.Pedido");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("El método usa 4 datos de 'Pedido' y ninguno propio.",
                "defineMessage(Pedido, 'total'", "parámetros sueltos");
    }

    /** E-040: partir la envidia en varios métodos propios no la esconde; ATFD sigue las llamadas propias. */
    @Test
    void partirLaEnvidiaEnMetodosPropiosNoLaEsconde() {
        List<Violation> violaciones = violacionesDe("""
                /** Cobra pedidos. */
                public class Cajero {
                    public java.math.BigDecimal total(Pedido pedido) {
                        return bruto(pedido).subtract(pedido.descuento());
                    }

                    private java.math.BigDecimal bruto(Pedido pedido) {
                        return pedido.subtotal().add(pedido.impuestos()).add(pedido.envio());
                    }
                }
                """);

        assertThat(enMiembros(violaciones)).contains("@total/1");
    }

    /** E-042: sumar un tercer proveedor irrelevante no baja la envidia hacia el dominante. */
    @Test
    void inflarLosProveedoresNoEscondeLaEnvidiaHaciaElDominante() {
        List<Violation> violaciones = violacionesDe("""
                /** Cobra pedidos. */
                public class Cajero {
                    public String resumen(Pedido pedido, Etiqueta etiqueta, Sello sello) {
                        return etiqueta.texto() + sello.tinta() + pedido.subtotal().add(pedido.impuestos()).add(pedido.envio());
                    }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("FEATURE_ENVY/");
    }

    // --- casos legítimos vecinos ---

    @Test
    void aceptaQueLeMandeMensajesAlColaboradorEnLugarDeLeerleLosDatos() {
        assertThat(violacionesDe("""
                /** Cobra pedidos. */
                public class Cajero {
                    public java.math.BigDecimal total(Pedido pedido) {
                        return pedido.total();
                    }
                }
                """)).isEmpty();
    }

    @Test
    void aceptaUsarPocosDatosAjenosJuntoConLosPropios() {
        assertThat(violacionesDe("""
                /** Cobra pedidos con un recargo. */
                public class Cajero {
                    private final java.math.BigDecimal recargo;
                    private final java.math.BigDecimal tope;

                    public Cajero(java.math.BigDecimal recargo, java.math.BigDecimal tope) {
                        this.recargo = recargo;
                        this.tope = tope;
                    }

                    public java.math.BigDecimal total(Pedido pedido) {
                        return pedido.subtotal().add(recargo).min(tope).add(pedido.envio());
                    }
                }
                """)).isEmpty();
    }

    // --- evasión más barata (E-015, abierta): pasar los datos ajenos como parámetros sueltos ---

    @Test
    void pasarLosDatosComoParametrosSueltosPasaYQuedaDocumentado() {
        assertThat(violacionesDe("""
                /** Cobra pedidos. */
                public class Cajero {
                    public java.math.BigDecimal total(java.math.BigDecimal subtotal, java.math.BigDecimal impuestos,
                            java.math.BigDecimal envio, java.math.BigDecimal descuento) {
                        return subtotal.add(impuestos).add(envio).subtract(descuento);
                    }
                }
                """)).isEmpty();
        assertThat(regla.description().asJsonObject().get("cheapestEvasion").toString()).contains("E-015");
    }
}
