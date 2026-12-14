package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code DISGUISED_ACCESSOR} (tramo 8b): las señales del lado del lector para lo que la procedencia no va a enumerar
 * nunca. Todas son {@code human_review}: la colección entera transformada elemento por elemento
 * ({@code WHOLE_STATE_MAPPED}, E-091), el emisor que le pide un valor a otro objeto del dominio y decide con él
 * ({@code ASKED_AND_DECIDED}, E-106), la operación de value object que devuelve su dato crudo con un cálculo de adorno
 * ({@code RAW_DERIVATION}, E-073) y el setter con un efecto o una guarda ({@code SETTER_WITH_EFFECT}, E-100).
 */
class DisguisedAccessorTest {

    @TempDir
    Path raiz;

    private final DisguisedAccessor regla = new DisguisedAccessor();

    @ParameterizedTest
    @ValueSource(strings = {
        "public List<String> listar() { return libros.stream().map(libro -> libro + \" x \" + libros.size()).toList(); }",
        "public List<String> listar() { return libros.stream().map(libro -> libro.isbn().strip()).collect(Collectors.toList()); }",
        "public List<Libro> siguientes() { return libros.stream().map(libro -> libro.siguiente()).toList(); }"
    })
    void laColeccionEnteraTransformadaElementoPorElementoEsUnaSenal(String metodo) {
        List<Violation> violaciones = enPieza(metodo);

        assertThat(codigos(violaciones)).as(metodo).containsExactly("DISGUISED_ACCESSOR/WHOLE_STATE_MAPPED");
        assertThat(violaciones.getFirst().blocks()).isFalse();
        assertThat(regla.description().asJsonObject()).containsEntry("severity", "human_review")
                .containsEntry("kind", "heuristic");
    }

    @Test
    void elEmisorQueLePideUnValorAOtroObjetoDelDominioYDecideEsUnaSenalConElEmisorEnLaEvidencia() {
        List<Violation> violaciones = enPieza(
                "public boolean alcanza(Dinero importe) { return cuenta.saldo().cubre(importe); }");

        assertThat(codigos(violaciones)).containsExactly("DISGUISED_ACCESSOR/ASKED_AND_DECIDED");
        assertThat(DominioDePrueba.evidencia(violaciones.getFirst()).toString()).contains("alcanza/1", "cuenta",
                "saldo");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("saldo", "tell, don't ask");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public void cambiarA(Estado e) { estado = e; pasos.add(e); }",
        "public void cambiarSiNuevo(Estado e) { if (pasos.contains(e)) { throw new IllegalStateException(); } estado = e; }"
    })
    void elSetterConUnEfectoOUnaGuardaEsUnaSenal(String metodo) {
        assertThat(codigos(enPieza(metodo))).as(metodo).containsExactly("DISGUISED_ACCESSOR/SETTER_WITH_EFFECT");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public BigDecimal bruto() { return valor.abs(); }",
        "public BigDecimal bruto() { return new BigDecimal(valor.toString()); }",
        "public BigDecimal bruto() { return valor.add(BigDecimal.ONE).subtract(BigDecimal.ONE); }",
        "public BigDecimal bruto() { return valor.max(valor); }"
    })
    void laOperacionDeValueObjectQueDevuelveSuDatoCrudoConUnCalculoDeAdornoEsUnaSenal(String metodo) {
        assertThat(codigos(enMedida(metodo))).as(metodo).containsExactly("DISGUISED_ACCESSOR/RAW_DERIVATION");
    }

    @Test
    void elEnteroCrudoConAdornoTambienEsUnaSenal() {
        Map<String, String> clases = dominio("");
        clases.put("Cupo", """
                public record Cupo(int unidades) {
                    public int crudo() {
                        return unidades + 1 - 1;
                    }
                }
                """);

        assertThat(codigos(DominioDePrueba.con(raiz, clases).violaciones("Cupo", regla)))
                .containsExactly("DISGUISED_ACCESSOR/RAW_DERIVATION");
    }

    /** El texto solo da la señal con identidades de adorno; enmascararlo (L-007) es una operación real. */
    @ParameterizedTest
    @ValueSource(strings = {
        "public String crudo() { return texto.replace(\"a\", \"a\"); }|DISGUISED_ACCESSOR/RAW_DERIVATION",
        "public String crudo() { return String.format(\"%s\", texto) + \"\"; }|DISGUISED_ACCESSOR/RAW_DERIVATION",
        "public String enmascarado() { return \"**\" + texto.substring(texto.length() - 2); }|",
        "public String inicial() { return texto.substring(0, 1).toUpperCase(); }|"
    })
    void elTextoCrudoSoloDaLaSenalConIdentidadesDeAdorno(String caso) {
        String[] partes = caso.split("\\|", -1);
        Map<String, String> clases = dominio("");
        clases.put("Codigo", """
                public record Codigo(String texto) {
                    %s
                }
                """.formatted(partes[0]));

        List<String> codigos = codigos(DominioDePrueba.con(raiz, clases).violaciones("Codigo", regla));

        assertThat(codigos).as(partes[0]).isEqualTo(partes[1].isEmpty() ? List.of() : List.of(partes[1]));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public List<Dinero> descuentos(Dinero total) { return ofertas.stream().map(o -> o.descontarDe(total)).toList(); }",
        "public void avanzar(Estado e) { estado = estado.avanzarA(e); }",
        "public void avanzar(Estado e) { estado = estado.avanzarA(e); pasos.add(estado); }",
        "public List<String> primeras() { return libros.stream().limit(3).map(libro -> libro + \"!\").toList(); }",
        "public List<String> algunas() { return libros.stream().filter(libro -> libro.isbn().isBlank()).map(libro -> libro + \"!\").toList(); }",
        "public boolean alcanza(Dinero importe) { return cuenta.admite(importe); }",
        "public Dinero aPagar() { return cuenta.saldo(); }",
        "public void registrar(Estado e) { pasos.add(e); }",
        "public int cuantos() { return libros.size(); }"
    })
    void lasVecinasLegitimasNoDanSenal(String metodo) {
        assertThat(enPieza(metodo)).as(metodo).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public BigDecimal por(BigDecimal cantidad) { return valor.multiply(cantidad); }",
        "public boolean positiva() { return valor.signum() > 0; }",
        "public Medida doble() { return new Medida(valor.add(valor)); }",
        "public String enmascarada() { return \"**\" + valor.toPlainString().substring(valor.toPlainString().length() - 1); }"
    })
    void lasOperacionesRealesDeUnValueObjectNoDanSenal(String metodo) {
        assertThat(enMedida(metodo)).as(metodo).isEmpty();
    }

    private List<Violation> enPieza(String metodo) {
        return DominioDePrueba.con(raiz, dominio(metodo)).violaciones("Pieza", regla);
    }

    private List<Violation> enMedida(String metodo) {
        Map<String, String> clases = dominio("");
        clases.put("Medida", """
                import java.math.BigDecimal;

                public record Medida(BigDecimal valor) {
                    %s
                }
                """.formatted(metodo));
        return DominioDePrueba.con(raiz, clases).violaciones("Medida", regla);
    }

    private static Map<String, String> dominio(String metodo) {
        Map<String, String> clases = new LinkedHashMap<>();
        clases.put("Dinero", """
                import java.math.BigDecimal;

                public record Dinero(BigDecimal monto) {
                    public boolean cubre(Dinero otro) {
                        return monto.compareTo(otro.monto) >= 0;
                    }

                    public Dinero menos(Dinero otro) {
                        return new Dinero(monto.subtract(otro.monto));
                    }
                }
                """);
        clases.put("Libro", """
                public record Libro(String isbn) {
                    public Libro siguiente() {
                        return new Libro(isbn + "1");
                    }
                }
                """);
        clases.put("Estado", """
                public record Estado(String nombre) {
                    public Estado avanzarA(Estado otro) {
                        return new Estado(nombre + ">" + otro.nombre);
                    }
                }
                """);
        clases.put("Oferta", """
                public record Oferta(Dinero rebaja) {
                    public Dinero descontarDe(Dinero total) {
                        return total.menos(rebaja);
                    }
                }
                """);
        clases.put("ConSaldo", """
                /** Tiene plata para gastar. */
                public interface ConSaldo {
                    Dinero saldo();

                    boolean admite(Dinero importe);
                }
                """);
        clases.put("Pieza", """
                import java.util.ArrayList;
                import java.util.List;
                import java.util.stream.Collectors;

                /** Junta lo que hace falta para probar. */
                public final class Pieza {
                    private final List<Libro> libros = new ArrayList<>();
                    private final List<Oferta> ofertas = new ArrayList<>();
                    private final List<Estado> pasos = new ArrayList<>();
                    private final ConSaldo cuenta;
                    private Estado estado = new Estado("inicial");

                    public Pieza(ConSaldo cuenta) {
                        this.cuenta = cuenta;
                    }

                    %s
                }
                """.formatted(metodo));
        return clases;
    }
}
