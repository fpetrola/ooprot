package com.github.fpetrola.ooprot.rules.structure;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code TYPE_FLAG/TYPE_LABEL} (Fase 9b, paso 13, E-111 y el lado del rol de E-113, D-119): un mensaje del rol que todos
 * sus implementadores (dos o más) contestan con constantes no booleanas, distintas entre sí y sin usar los parámetros,
 * es una etiqueta de tipo. Señal {@code human_review}, como {@code CONSTANT_ANSWER} (D-104, P-24). El objeto nulo
 * legítimo ({@code admite(importe) { return true; }}) queda afuera por ser booleano.
 */
class TypeLabelTest {

    @TempDir
    Path raiz;

    private final TypeLabel regla = new TypeLabel();

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '#', value = {
        "String | \"tarjeta\" | \"efectivo\"",
        "int | 1 | 2",
        "char | 't' | 'e'",
        "Categoria | Categoria.TARJETA | Categoria.EFECTIVO",
        // tramo 8a (E-118, D-137): la constante armada se pliega con ConstantAnswer
        "String | \"tar\" + \"jeta\" | \"efec\" + \"tivo\"",
        "String | (\"tarjeta\") | String.valueOf(1).isEmpty() ? \"x\" : \"x\""
    })
    void unaRespuestaConstanteYDistintaEnCadaImplementadorEsUnaEtiqueta(String tipo, String una, String otra) {
        List<Violation> violaciones = DominioDePrueba.con(raiz, dominio(tipo, una, otra)).violacionesDelModelo(regla);

        assertThat(codigos(violaciones)).containsExactly("TYPE_FLAG/TYPE_LABEL", "TYPE_FLAG/TYPE_LABEL");
        assertThat(enMiembros(violaciones)).containsExactly("TYPE_LABEL@nombre/1", "TYPE_LABEL@nombre/1");
        assertThat(violaciones).noneMatch(Violation::blocks);
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("nombre", "replaceConditionalWithPolymorphism");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '#', value = {
        "boolean | true | false",
        "String | \"igual\" | \"igual\"",
        "String | \"tarjeta\" | importe.toString()",
        "String | \"tarjeta\" | \"tar\" + \"jeta\"",
        "Dinero | importe | Dinero.CERO"
    })
    void unBooleanoUnaMismaRespuestaOUnaQueUsaElParametroNoEsEtiqueta(String tipo, String una, String otra) {
        assertThat(DominioDePrueba.con(raiz, dominio(tipo, una, otra)).violacionesDelModelo(regla)).isEmpty();
    }

    @Test
    void conUnSoloImplementadorNoHayEtiqueta() {
        Map<String, String> clases = dominio("String", "\"tarjeta\"", "\"efectivo\"");
        clases.remove("Efectivo");

        assertThat(DominioDePrueba.con(raiz, clases).violacionesDelModelo(regla)).isEmpty();
    }

    private static Map<String, String> dominio(String tipo, String una, String otra) {
        Map<String, String> clases = new LinkedHashMap<>();
        clases.put("Dinero", """
                import java.math.BigDecimal;

                /** Una cantidad de plata. */
                public record Dinero(BigDecimal monto) {
                    public static final Dinero CERO = new Dinero(BigDecimal.ZERO);
                }
                """);
        clases.put("Categoria", """
                /** La clase de un medio. */
                public record Categoria(int codigo) {
                    public static final Categoria TARJETA = new Categoria(1);
                    public static final Categoria EFECTIVO = new Categoria(2);
                }
                """);
        clases.put("MedioDePago", """
                /** Paga una compra. */
                public interface MedioDePago {
                    %s nombre(Dinero importe);
                }
                """.formatted(tipo));
        clases.put("Tarjeta", implementador("Tarjeta", tipo, una));
        clases.put("Efectivo", implementador("Efectivo", tipo, otra));
        return clases;
    }

    private static String implementador(String nombre, String tipo, String respuesta) {
        return """
                /** Paga de una manera. */
                public final class %s implements MedioDePago {
                    @Override
                    public %s nombre(Dinero importe) {
                        return %s;
                    }
                }
                """.formatted(nombre, tipo, respuesta);
    }
}
