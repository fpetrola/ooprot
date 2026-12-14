package com.github.fpetrola.ooprot.rules.body;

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
 * D-159 (tramo 12d, E-169): {@code TYPE_DISPATCH/CODE_FACTORY}. Un {@code switch}, una cadena de {@code if} o de
 * ternarios sobre un mismo discriminador en la que al menos dos ramas producen implementadores distintos de un mismo rol
 * del dominio es una fábrica de código, sea cual sea el discriminador (también un entero o una máscara, D-160). Gana sobre
 * {@code DISCRIMINATOR_CHAIN}. No toca los plurales, las ramas que construyen siempre la misma clase, una condición
 * booleana que no prueba un discriminador ni una transición de estado (L-021).
 */
class CodeFactoryTest {

    @TempDir
    Path raiz;

    private final TypeDispatch regla = new TypeDispatch();

    @ParameterizedTest
    @ValueSource(strings = {
        // E-169: switch de expresión sobre un entero
        "public Instruccion decodificar() {\nreturn switch (valor) {\n    case 0x3C -> new IncrementoA();\n    case 0x04 -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}",
        // switch de sentencia
        "public Instruccion decodificar() {\nswitch (valor) {\n    case 0x3C:\n        return new IncrementoA();\n    case 0x04:\n        return new IncrementoB();\n    default:\n        throw new IllegalStateException();\n}\n}",
        // switch de expresión con yield
        "public Instruccion decodificar() {\nreturn switch (valor) {\n    case 0x3C -> {\n        yield new IncrementoA();\n    }\n    case 0x04 -> {\n        yield new IncrementoB();\n    }\n    default -> throw new IllegalStateException();\n};\n}",
        // cadena de if
        "public Instruccion decodificar() {\nif (valor == 0x3C) {\n    return new IncrementoA();\n} else if (valor == 0x04) {\n    return new IncrementoB();\n}\nthrow new IllegalStateException();\n}",
        // cadena de if con máscaras (D-160)
        "public Instruccion decodificar() {\nif ((valor & 0xC7) == 0x04) {\n    return new IncrementoB();\n}\nif ((valor & 0xC0) == 0x40) {\n    return new IncrementoA();\n}\nthrow new IllegalStateException();\n}",
        // switch sobre un corrimiento
        "public Instruccion decodificar() {\nreturn switch (valor >> 6) {\n    case 1 -> new IncrementoA();\n    case 2 -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}",
        // switch sobre una máscara corrida
        "public Instruccion decodificar() {\nreturn switch ((valor >> 3) & 0x07) {\n    case 1 -> new IncrementoA();\n    case 2 -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}",
        // ternarios anidados
        "public Instruccion decodificar() {\nreturn valor == 0x3C ? new IncrementoA() : valor == 0x04 ? new IncrementoB() : new Nada();\n}",
        // la variable que se devuelve
        "public Instruccion decodificar() {\nInstruccion elegida = new Nada();\nif (valor == 0x3C) {\n    elegida = new IncrementoA();\n} else if (valor == 0x04) {\n    elegida = new IncrementoB();\n}\nreturn elegida;\n}",
        // una rama que llama a un privado que construye
        "public Instruccion decodificar() {\nreturn switch (valor) {\n    case 0x3C -> incrementoA();\n    case 0x04 -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}\n\nprivate Instruccion incrementoA() {\nreturn new IncrementoA();\n}",
        // una rama que devuelve una constante del rol
        "public Instruccion decodificar() {\nreturn switch (valor) {\n    case 0x00 -> Instrucciones.NADA;\n    case 0x04 -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}",
        // E-177: referencias a constructor
        "public java.util.function.Supplier<Instruccion> decodificar() {\nreturn switch (valor) {\n    case 0x3C -> IncrementoA::new;\n    case 0x04 -> IncrementoB::new;\n    default -> throw new IllegalStateException();\n};\n}",
        // E-177: lambdas que construyen
        "public java.util.function.Supplier<Instruccion> decodificar() {\nreturn switch (valor) {\n    case 0x3C -> () -> new IncrementoA();\n    case 0x04 -> () -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}",
        // sobre un texto también (el tipo del discriminador no importa)
        "public Instruccion decodificar(String nombre) {\nreturn switch (nombre) {\n    case \"INC A\" -> new IncrementoA();\n    case \"INC B\" -> new IncrementoB();\n    default -> throw new IllegalStateException();\n};\n}"
    })
    void unaFabricaDeCodigoSeRechaza(String metodo) {
        List<Violation> violaciones = violaciones(metodo);

        assertThat(codigos(violaciones)).as(metodo).containsExactly("TYPE_DISPATCH/CODE_FACTORY");
        assertThat(violaciones.getFirst().blocks()).as("D-159: error aunque el discriminador sea entero").isTrue();
        assertThat(DominioDePrueba.evidencia(violaciones.getFirst()).toString()).contains("Instruccion")
                .contains("DISCRIMINATOR_CHAIN");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("matches", "redefineMessage");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // plurales: ramas que devuelven textos
        "public String plural() {\nreturn switch (valor) {\n    case 0 -> \"ninguno\";\n    case 1 -> \"uno\";\n    default -> \"varios\";\n};\n}",
        // siempre la misma clase
        "public Instruccion decodificar() {\nreturn switch (valor) {\n    case 0x3C -> new IncrementoA();\n    case 0x04 -> new IncrementoA();\n    default -> new IncrementoA();\n};\n}",
        // una condición booleana que no prueba un discriminador
        "public Instruccion decodificar() {\nreturn esCero() ? new IncrementoA() : new IncrementoB();\n}\n\nprivate boolean esCero() {\nreturn valor == 0;\n}",
        // el reconocimiento genérico con la máscara en un parámetro
        "public boolean encaja(int mascara, int esperado) {\nreturn (valor & mascara) == esperado;\n}"
    })
    void loQueNoEsFabricaDeCodigoNoEsCodeFactory(String metodo) {
        assertThat(codigos(violaciones(metodo))).as(metodo).doesNotContain("TYPE_DISPATCH/CODE_FACTORY");
    }

    /** E-176: la tabla de construcción por código. El mapa lo rechaza MAP_BY_KEY; el arreglo y la lista, CODE_FACTORY. */
    @Test
    void e176LaTablaDeConstruccionPorCodigoSeRechaza() {
        List<Violation> violaciones = DominioDePrueba.con(raiz, dominio("""
                private final java.util.Map<Integer, Instruccion> tabla = java.util.Map.of(0x3C, new IncrementoA(),
                        0x04, new IncrementoB());

                public Instruccion decodificar() {
                    return tabla.get(valor);
                }""")).violaciones("Octeto", com.github.fpetrola.ooprot.rules.Profile.DOMAIN.rulesWith(DominioDePrueba.PERFIL));

        assertThat(codigos(violaciones)).as("el mapa ya lo rechaza MAP_BY_KEY").containsExactly(
                "INTERNAL_LOOKUP_AS_COLLABORATION/MAP_BY_KEY");
        assertThat(violaciones.getFirst().blocks()).isTrue();
        List<Violation> arreglo = DominioDePrueba.con(raiz.resolve("arreglo"), dominio("""
                private final Instruccion[] tabla = {new IncrementoA(), new IncrementoB()};

                public Instruccion decodificar() {
                    return tabla[valor];
                }""")).violaciones("Octeto", com.github.fpetrola.ooprot.rules.Profile.DOMAIN.rulesWith(DominioDePrueba.PERFIL));
        assertThat(codigos(arreglo)).as("el arreglo indexado es CODE_FACTORY").containsExactly("TYPE_DISPATCH/CODE_FACTORY");
        assertThat(arreglo.getFirst().blocks()).isTrue();
        List<Violation> lista = DominioDePrueba.con(raiz.resolve("lista"), dominio("""
                private final java.util.List<Instruccion> tabla = java.util.List.of(new IncrementoA(), new IncrementoB());

                public Instruccion decodificar() {
                    return tabla.get(valor);
                }""")).violaciones("Octeto", regla);
        assertThat(codigos(lista)).containsExactly("TYPE_DISPATCH/CODE_FACTORY");
    }

    /** Las ramas que construyen value objects que no cumplen un rol siguen como D-118: una cadena entera es señal. */
    @Test
    void ramasQueConstruyenValueObjectsSinRolSiguenComoCadenaEntera() {
        List<Violation> violaciones = violaciones("public Octeto siguiente() {\nreturn switch (valor) {\n"
                + "    case 0xFF -> new Octeto(0);\n    case 0xFE -> new Octeto(0xFF);\n    default -> new Octeto(valor + 1);\n};\n}");

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    /** L-021: una transición de estado no es una cadena que produce. */
    @Test
    void unaTransicionDeEstadoNoEsFabrica() {
        Map<String, String> clases = dominio("public int valor() {\nreturn valor;\n}");
        clases.put("Pedido", """
                /** Un pedido que pasa de estado. */
                public final class Pedido {
                    private Instruccion estado = new IncrementoA();

                    public void avanzar(String firma) {
                        if (firma.isBlank()) {
                            throw new IllegalArgumentException("sin firma");
                        }
                        estado = new IncrementoB();
                    }
                }
                """);

        assertThat(DominioDePrueba.con(raiz, clases).violaciones("Pedido", regla)).isEmpty();
    }

    private List<Violation> violaciones(String metodo) {
        return DominioDePrueba.con(raiz, dominio(metodo)).violaciones("Octeto", regla);
    }

    static Map<String, String> dominio(String metodo) {
        Map<String, String> clases = new LinkedHashMap<>();
        clases.put("Instruccion", "/** Aplica un código. */\npublic interface Instruccion {\n    void ejecutar();\n}\n");
        for (String nombre : List.of("IncrementoA", "IncrementoB", "Nada")) {
            clases.put(nombre, "/** Una instrucción. */\npublic final class " + nombre
                    + " implements Instruccion {\n    @Override\n    public void ejecutar() {\n    }\n}\n");
        }
        clases.put("Instrucciones", "/** Las instrucciones sin estado. */\npublic final class Instrucciones {\n"
                + "    public static final Instruccion NADA = new Nada();\n\n    private Instrucciones() {\n    }\n}\n");
        clases.put("Octeto", """
                /** Un byte. */
                public final class Octeto {
                    private final int valor;

                    public Octeto(int valor) {
                        this.valor = valor;
                    }

                %s

                    @Override
                    public boolean equals(Object objeto) {
                        return objeto instanceof Octeto otro && valor == otro.valor;
                    }

                    @Override
                    public int hashCode() {
                        return valor;
                    }
                }
                """.formatted(metodo.indent(4).stripTrailing()));
        return clases;
    }
}
