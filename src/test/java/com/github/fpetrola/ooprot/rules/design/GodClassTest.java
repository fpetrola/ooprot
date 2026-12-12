package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.evidencia;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** {@code GOD_CLASS} (Fase 4): una clase compleja, poco cohesiva, que usa datos ajenos. */
class GodClassTest {

    private static final String FICHA = """
            /** Los datos de un envío. */
            public class Ficha {
                private final int peso;
                private final int alto;
                private final int ancho;
                private final int largo;
                private final int zona;
                private final int urgencia;

                public Ficha(int peso, int alto, int ancho, int largo, int zona, int urgencia) {
                    this.peso = peso;
                    this.alto = alto;
                    this.ancho = ancho;
                    this.largo = largo;
                    this.zona = zona;
                    this.urgencia = urgencia;
                }

                public int peso() { return peso; }
                public int alto() { return alto; }
                public int ancho() { return ancho; }
                public int largo() { return largo; }
                public int zona() { return zona; }
                public int urgencia() { return urgencia; }
            }
            """;

    @TempDir
    Path raiz;

    private final GodClass regla = new GodClass(DominioDePrueba.PERFIL);

    /** Una clase con {@code metodos} métodos de 5 decisiones cada uno, cada uno sobre su propio campo. */
    private static String despacho(int metodos, boolean leeLaFicha) {
        String campos = IntStream.range(0, metodos).mapToObj(i -> "    private int c" + i + ";\n").collect(Collectors.joining());
        String cuerpos = IntStream.range(0, metodos).mapToObj(i -> """
                    public int calcular%d(int x) {
                        if (x > 1) { c%d = c%d + 1; }
                        if (x > 2) { c%d = c%d + 2; }
                        if (x > 3) { c%d = c%d + 3; }
                        if (x > 4) { c%d = c%d + 4; }
                        return c%d;
                    }
                """.formatted(i, i, i, i, i, i, i, i, i, i)).collect(Collectors.joining());
        String ficha = leeLaFicha ? """
                    public int tarifa(Ficha ficha) {
                        return ficha.peso() + ficha.alto() + ficha.ancho() + ficha.largo() + ficha.zona() + ficha.urgencia();
                    }
                """ : "";
        return "/** Despacha envíos. */\npublic class Despacho {\n" + campos + cuerpos + ficha + "}\n";
    }

    private List<Violation> violacionesDe(String despacho) {
        Map<String, String> clases = new HashMap<>(Map.of("Ficha", FICHA));
        clases.put("Despacho", despacho);
        return DominioDePrueba.con(raiz, clases).violaciones("Despacho", regla);
    }

    @Test
    void rechazaUnaClaseComplejaPocoCohesivaQueUsaDatosAjenos() {
        List<Violation> violaciones = violacionesDe(despacho(10, true));

        assertThat(codigos(violaciones)).containsExactly("GOD_CLASS/");
        assertThat(evidencia(violaciones.getFirst()).getFirst()).containsKeys("wmc", "tcc", "atfd");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineConcept");
    }

    // --- casos legítimos vecinos ---

    /**
     * D-073 (provisoria): con ATFD la clase dios es inalcanzable en un dominio gobernado (FEATURE_ENVY y DATA_CLASS
     * cortan antes); la variante sin datos ajenos (WMC muy alto, TCC bajo, muchos mensajes públicos) pide revisión
     * humana y no bloquea (caso Tienda del revisor).
     */
    @Test
    void unaClaseComplejaPocoCohesivaSinDatosAjenosPideRevisionHumana() {
        List<Violation> violaciones = violacionesDe(despacho(10, false));

        assertThat(codigos(violaciones)).containsExactly("GOD_CLASS/WITHOUT_FOREIGN_DATA");
        assertThat(violaciones.getFirst().blocks()).isFalse();
        assertThat(evidencia(violaciones.getFirst()).getFirst()).containsKeys("wmc", "tcc", "publicMessages");
    }

    @Test
    void aceptaUnaClaseComplejaYCohesivaSinDatosAjenos() {
        assertThat(violacionesDe(despacho(10, false).replaceAll("c[0-9]+", "c0")
                .replaceAll("(    private int c0;\n)+", "    private int c0;\n"))).isEmpty();
    }

    @Test
    void aceptaUnaClaseComplejaPocoCohesivaConPocosMensajesPublicos() {
        String pocosPublicos = despacho(10, false).replaceFirst("public int calcular0", "private int calcular0")
                .replaceFirst("public int calcular1", "private int calcular1")
                .replaceFirst("public int calcular2", "private int calcular2")
                .replace("return c9;", "return c9 + calcular0(x) + calcular1(x) + calcular2(x);");
        assertThat(violacionesDe(pocosPublicos)).isEmpty();
    }

    @Test
    void aceptaUnaClaseChicaQueUsaDatosAjenos() {
        assertThat(violacionesDe(despacho(2, true))).isEmpty();
    }

    // --- evasión más barata (E-044, abierta): TCC cosmético, cada método toca un mismo contador ---

    @Test
    void unContadorCompartidoSubeLaCohesionYPasaQuedaDocumentado() {
        String cosmetico = despacho(10, true).replace("return c", "c0 = c0 + 0;\n        return c")
                .replace("return ficha.peso()", "c0 = c0 + 0;\n        return ficha.peso()");
        assertThat(violacionesDe(cosmetico)).isEmpty();
        assertThat(regla.description().asJsonObject().get("cheapestEvasion").toString()).contains("E-044");
    }
}
