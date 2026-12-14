package com.github.fpetrola.ooprot.rules.structure;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** {@code PRIMITIVE_RECOGNITION} (D-152): un texto usado para reconocer algo del dominio. */
class PrimitiveRecognitionTest {

    @TempDir
    Path raiz;

    private final PrimitiveRecognition regla = new PrimitiveRecognition();

    private static String parada(String operacion) {
        return "import java.util.Objects;\n\npublic final class Parada {\n"
                + "    private final String ciudad;\n    private final int kilometro;\n\n"
                + "    public Parada(String ciudad, int kilometro) {\n        this.ciudad = ciudad;\n        this.kilometro = kilometro;\n    }\n\n"
                + "    public int kilometrosHasta(Parada destino) {\n        return destino.kilometro - kilometro;\n    }\n\n"
                + "    " + operacion + "\n\n"
                + "    @Override\n    public boolean equals(Object objeto) {\n"
                + "        return objeto instanceof Parada otra && Objects.equals(ciudad, otra.ciudad) && kilometro == otra.kilometro;\n    }\n\n"
                + "    @Override\n    public int hashCode() {\n        return Objects.hash(ciudad, kilometro);\n    }\n}\n";
    }

    private List<Violation> violaciones(Map<String, String> clases) {
        return DominioDePrueba.con(raiz, clases).violacionesDelModelo(regla);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean estaEn(String nombre) { return ciudad.equalsIgnoreCase(nombre); }",
        "public boolean estaEn(String nombre) { return ciudad.equals(nombre); }",
        "public boolean estaEn(String nombre) { return nombre.equals(ciudad); }",
        "public boolean estaEn(String nombre) { return this.ciudad.equals(nombre); }",
        "public boolean estaEn(String nombre) { return Objects.equals(ciudad, nombre); }",
        "public boolean estaEn(String nombre) { return ciudad.compareTo(nombre) == 0; }",
        "public boolean estaEn(String nombre) { return ciudad.trim().toLowerCase().equals(nombre.trim().toLowerCase()); }",
        "public boolean estaEn(String nombre) { return java.text.Normalizer.normalize(ciudad, java.text.Normalizer.Form.NFD).equals(nombre); }",
        "public boolean estaEn(String nombre) { return limpio(ciudad).equals(limpio(nombre)); }\n    private String limpio(String texto) { return texto.strip().toLowerCase(); }",
        "public boolean mismaCiudadQue(Parada otra) { return ciudad.equalsIgnoreCase(otra.ciudad); }"
    })
    void rechazaUnCampoDeTextoComparadoParaReconocer(String operacion) {
        List<Violation> violaciones = violaciones(Map.of("Parada", parada(operacion)));

        assertThat(codigos(violaciones)).containsExactly("PRIMITIVE_RECOGNITION/FIELD_COMPARED");
        assertThat(violaciones.getFirst().blocks()).isTrue();
        String guia = DominioDePrueba.guia(violaciones.getFirst());
        assertThat(guia).contains("value object", "replacePrimitiveWithObject", "ciudad");
    }

    @Test
    void rechazaElParametroDeTextoQueTerminaComparadoContraUnCampo() {
        Map<String, String> clases = new HashMap<>();
        clases.put("Parada", parada("public boolean estaEn(String nombre) { return ciudad.equalsIgnoreCase(nombre); }"));
        clases.put("Recorrido", "import java.util.List;\n\n/** Une ciudades a través de paradas. */\npublic final class Recorrido {\n"
                + "    private final List<Parada> paradas;\n\n    public Recorrido(List<Parada> paradas) {\n        this.paradas = paradas;\n    }\n\n"
                + "    public boolean pasaPor(String ciudad) {\n        return indiceDe(ciudad) >= 0;\n    }\n\n"
                + "    private int indiceDe(String ciudad) {\n        for (int i = 0; i < paradas.size(); i++) {\n"
                + "            if (paradas.get(i).estaEn(ciudad)) {\n                return i;\n            }\n        }\n        return -1;\n    }\n\n"
                + "    public boolean pasaPorRosario() {\n        return indiceDe(\"Rosario\") >= 0;\n    }\n}\n");

        List<Violation> violaciones = violaciones(clases);

        assertThat(enMiembros(violaciones)).containsExactlyInAnyOrder("FIELD_COMPARED@estaEn/1",
                "PARAMETER_COMPARED@indiceDe/1", "PARAMETER_COMPARED@pasaPor/1");
    }

    // --- casos legítimos vecinos ---

    @Test
    void aceptaElValueObjectQueEncierraLaReglaDeReconocimiento() {
        assertThat(violaciones(Map.of("Ciudad", "import java.util.Objects;\n\npublic final class Ciudad {\n"
                + "    private final String nombre;\n\n    public Ciudad(String nombre) {\n        this.nombre = nombre;\n    }\n\n"
                + "    public boolean reconoce(String texto) {\n        return texto != null && normalizar(nombre).equals(normalizar(texto));\n    }\n\n"
                + "    public boolean esLaMisma(Ciudad otra) {\n        return reconoce(otra.nombre);\n    }\n\n"
                + "    private String normalizar(String texto) {\n        return texto.trim().toLowerCase();\n    }\n\n"
                + "    @Override\n    public boolean equals(Object objeto) {\n        return objeto instanceof Ciudad otra && nombre.equals(otra.nombre);\n    }\n\n"
                + "    @Override\n    public int hashCode() {\n        return Objects.hash(nombre);\n    }\n}\n"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public String enUnaLinea() { return ciudad + \" km \" + kilometro; }",
        "public boolean esLaCapital() { return ciudad.equals(\"Buenos Aires\"); }",
        "public int compareTo(Parada otra) { return ciudad.compareTo(otra.ciudad); }",
        "public boolean esDeLaRuta(String prefijo) { return ciudad.startsWith(prefijo); }",
        "public static Parada desde(String texto) { return new Parada(texto.trim(), 0); }"
    })
    void noJuzgaLoQueSoloMuestraElTextoNiLoQueEsDeOtraRegla(String operacion) {
        assertThat(violaciones(Map.of("Parada", parada(operacion)))).isEmpty();
    }

    @Test
    void noJuzgaConceptos() {
        assertThat(violaciones(Map.of("Socio", "/** Participa del club. */\npublic class Socio {\n"
                + "    private String nombre;\n\n    public boolean seLlama(String otro) {\n        return nombre.equals(otro);\n    }\n}\n")))
                .isEmpty();
    }
}
