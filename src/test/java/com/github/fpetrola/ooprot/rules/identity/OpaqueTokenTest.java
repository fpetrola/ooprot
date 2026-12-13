package com.github.fpetrola.ooprot.rules.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Test 1 de la Fase 7: la ficha opaca (§8.6 A) es un value object cuyo estado solo sirve para decir "soy el mismo": se
 * compara, se usa en un hash, se pasa a texto, se devuelve, se valida por su formato o se acuña el siguiente. No lo son
 * {@code Dinero} (calcula) ni un {@code Isbn} con dígito verificador y operación propia.
 */
class OpaqueTokenTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean esIgualA(ClienteId otro) { return valor.equals(otro.valor); }",
        "public int hashCode() { return valor.hashCode(); }",
        "public String comoTexto() { return \"#\" + valor; }",
        "public String valor() { return valor; }",
        "public int longitud() { return valor.length(); }",
        "public boolean tiene(String otro) { return valor.equals(otro); }",
        "public boolean esValido() { return valor.matches(\"C-[0-9]+\"); }",
        "public boolean esCorporativo() { return valor.startsWith(\"CORP-\") && valor.length() > 6; }"
    })
    void unValueObjectCuyoCampoSoloSeComparaDevuelveOValidaEsUnaFichaOpaca(String operacion) {
        assertThat(ficha(voDeTexto("ClienteId", operacion)).isOpaque()).isTrue();
    }

    @Test
    void unRecordSinOperacionesConUnTextoEsUnaFichaOpaca() {
        assertThat(ficha("public record ClienteId(String valor) {}").isOpaque()).isTrue();
    }

    @Test
    void unaSucesionDelCampoEsAcunarElSiguienteValor() {
        OpaqueToken carritoId = ficha("""
                public final class CarritoId {
                    private final long numero;
                    public CarritoId(long numero) { this.numero = numero; }
                    public CarritoId siguiente() { return new CarritoId(numero + 1); }
                    public boolean equals(Object otro) { return otro instanceof CarritoId c && c.numero == numero; }
                    public int hashCode() { return Long.hashCode(numero); }
                }
                """);

        assertThat(carritoId.isOpaque()).isTrue();
        assertThat(carritoId.mints()).isTrue();
        assertThat(carritoId.operations()).containsEntry("siguiente/0", "sucesión");
    }

    @Test
    void unaEnvolturaDeOtraFichaOpacaTambienLoEs() {
        TypeDeclaration<?> legajo = tipo("public record Legajo(ClienteId cliente) {}");

        assertThat(new OpaqueToken(legajo, Set.of("ClienteId")::contains).isOpaque()).isTrue();
        assertThat(new OpaqueToken(legajo, Set.<String>of()::contains).isOpaque()).isFalse();
    }

    // --- casos legítimos vecinos ---

    @Test
    void dineroCalculaConSuCampoYNoEsUnaFichaOpaca() {
        assertThat(ficha("""
                public record Dinero(java.math.BigDecimal monto) {
                    public Dinero sumar(Dinero otro) { return new Dinero(monto.add(otro.monto)); }
                }
                """).isOpaque()).isFalse();
    }

    @Test
    void unIsbnConDigitoVerificadorYOperacionPropiaNoEsUnaFichaOpaca() {
        assertThat(ficha(voDeTexto("Isbn", """
                public boolean tieneDigitoVerificadorValido() {
                    int suma = 0;
                    for (int posicion = 0; posicion < 12; posicion++) {
                        int digito = valor.charAt(posicion) - '0';
                        suma += posicion % 2 == 0 ? digito : digito * 3;
                    }
                    return (10 - suma % 10) % 10 == valor.charAt(12) - '0';
                }
                public boolean esDeLaEditorial(String prefijo) { return valor.startsWith(prefijo); }
                """)).isOpaque()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean esDelDominio(String dominio) { return valor.endsWith(\"@\" + dominio); }",
        "public String enmascarado() { return \"**** \" + valor.substring(12); }",
        "public boolean agotado() { return valor.length() == 3 && valor.charAt(0) == 'x' || valor.compareTo(\"m\") > 0 && valor.contains(valor.substring(1)); }"
    })
    void unaOperacionQueUsaUnParametroOCalculaConElCampoNoEsDeFicha(String operacion) {
        assertThat(ficha(voDeTexto("Email", operacion)).isOpaque()).isFalse();
    }

    @Test
    void unUmbralNumericoEsUnaReglaDeNegocioNoUnFormato() {
        assertThat(ficha("""
                public record Intentos(int cantidad) {
                    public Intentos otro() { return new Intentos(cantidad + 1); }
                    public boolean agotados() { return cantidad == 3; }
                }
                """).isOpaque()).isFalse();
    }

    @Test
    void unValueObjectConConstantesPropiasEnumeraValoresYNoEsUnaFicha() {
        assertThat(ficha("""
                public record Etapa(int numero) {
                    public static final Etapa INICIAL = new Etapa(0);
                    public static final Etapa FINAL = new Etapa(1);
                    public boolean esLaMismaQue(Etapa otra) { return numero == otra.numero; }
                }
                """).isOpaque()).isFalse();
    }

    @Test
    void soloLosValueObjectsDeDatosDeIdentidadPuedenSerFichas() {
        assertThat(ficha("public record Monto(java.math.BigDecimal valor) {}").isOpaque()).isFalse();
        assertThat(ficha("public enum Palo { ESPADA, BASTO }").isOpaque()).isFalse();
        assertThat(ficha("/** Junta. */ public class Carrito { private String cliente; }").isOpaque()).isFalse();
        assertThat(ficha("public interface Medio { void pagar(); }").isOpaque()).isFalse();
    }

    private static String voDeTexto(String nombre, String operacion) {
        return """
                public final class %1$s {
                    private final String valor;
                    public %1$s(String valor) { this.valor = valor; }
                    %2$s
                    public boolean equals(Object otro) { return otro instanceof %1$s o && o.valor.equals(valor); }
                }
                """.formatted(nombre, operacion);
    }

    private static OpaqueToken ficha(String codigo) {
        return new OpaqueToken(tipo(codigo), nombre -> false);
    }

    private static TypeDeclaration<?> tipo(String codigo) {
        return new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25))
                .parse(codigo).getResult().orElseThrow().getType(0);
    }
}
