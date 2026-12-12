package com.github.fpetrola.ooprot.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Casos límite de las métricas (D-036) con Java moderno: accesores implícitos de records,
 * referencias a constructores, variables de patrón, {@code length} de un arreglo calculado, clases
 * anónimas como receptor y sobrecargas de igual aridad. Cada caso arma su propio dominio.
 */
class MetricasEnCasosLimiteTest {

    private static final String DOMINIO = "com.empresa.proyecto.domain.";

    private static final String REG = """
            package com.empresa.proyecto.domain;

            public record Reg(int x, int y) {
            }
            """;

    private static final String DATO = """
            package com.empresa.proyecto.domain;

            public class Dato {
                public int a;
                public int b;

                public Dato() {
                }
            }
            """;

    @TempDir
    Path raiz;

    private final MetricsCalculator calculadora = new MetricsCalculator();

    // --- Punto 1: accesores implícitos de records ---

    @Test
    void losAccesoresImplicitosDeUnRecordSonDatosAjenosParaQuienLosLlama() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Consumidor.java", """
                package com.empresa.proyecto.domain;

                public class Consumidor {
                    public int sumar(Reg r) {
                        return r.x() + r.y();
                    }
                }
                """));

        assertThat(metodo(foto, "Consumidor", "sumar/1"))
                .containsEntry("atfd", 2).containsEntry("laa", 0.0).containsEntry("fdp", 1)
                .containsEntry("foreignData", List.of(
                        Map.of("class", DOMINIO + "Reg", "attribute", "x"),
                        Map.of("class", DOMINIO + "Reg", "attribute", "y")));
        assertThat(deClase(foto, "Consumidor")).containsEntry("atfd", 2);
    }

    @Test
    void unaReferenciaAlAccesorImplicitoTambienEsUnDatoAjeno() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Consumidor.java", """
                package com.empresa.proyecto.domain;

                import java.util.List;

                public class Consumidor {
                    public int total(List<Reg> regs) {
                        return regs.stream().mapToInt(Reg::x).sum();
                    }
                }
                """));

        assertThat(metodo(foto, "Consumidor", "total/1")).containsEntry("atfd", 1);
    }

    @Test
    void enUnRecordSinMetodosLosAccesoresImplicitosSonMiembrosPublicosNoFuncionales() {
        assertThat(deClase(dominio(Map.of("Reg.java", REG)), "Reg")).containsEntry("woc", 0.0);
    }

    @Test
    void unAccesorExplicitoDeUnComponenteNoSeCuentaDosVeces() {
        DomainSnapshot foto = dominio(Map.of("Par.java", """
                package com.empresa.proyecto.domain;

                public record Par(int x, int y) {
                    public int x() {
                        return x;
                    }

                    public int suma() {
                        return x + y;
                    }
                }
                """));

        // miembros públicos: x() (explícito, accesor), y() (implícito), suma(): WOC 1/3
        assertThat((Double) deClase(foto, "Par").get("woc")).isEqualTo(1.0 / 3);
    }

    // --- Punto 2: Java válido que no tiene que fallar cerrado ---

    @Test
    void lasReferenciasAConstructoresNoSonAccesosADatos() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Fabrica.java", """
                package com.empresa.proyecto.domain;

                import java.util.ArrayList;
                import java.util.List;
                import java.util.function.IntFunction;
                import java.util.function.Supplier;

                public class Fabrica {
                    public Object armar() {
                        Supplier<Dato> dato = Dato::new;
                        Supplier<List<String>> lista = ArrayList::new;
                        IntFunction<int[]> arreglo = int[]::new;
                        return List.of(dato.get(), lista.get(), arreglo.apply(2));
                    }
                }
                """));

        assertThat(metodo(foto, "Fabrica", "armar/0")).containsEntry("atfd", 0).containsEntry("laa", null);
    }

    @Test
    void lasVariablesDePatronDeInstanceofSeResuelven() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public boolean mirar(Object o) {
                        return o instanceof Dato d && d.b > 0;
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 1);
    }

    @Test
    void lasVariablesDePatronDeUnSwitchConGuardaSeResuelven() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        return switch (o) {
                            case Dato d when d.a > 0 -> d.b;
                            default -> 0;
                        };
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 2);
    }

    @Test
    void unAccesorLlamadoSobreUnaVariableDePatronDeSwitchEsUnDatoAjeno() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        return switch (o) {
                            case Reg r -> r.x();
                            default -> 0;
                        };
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 1);
    }

    @Test
    void deconstruirUnRecordConUnPatronLeeSusComponentes() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        if (o instanceof Reg(int x, var y)) {
                            return x;
                        }
                        return switch (o) {
                            case Reg(int a, int b) when a > b -> a;
                            default -> 0;
                        };
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 2).containsEntry("fdp", 1);
    }

    @Test
    void elLargoDeUnArregloCalculadoNoEsUnDato() {
        DomainSnapshot foto = dominio(Map.of("Arreglos.java", """
                package com.empresa.proyecto.domain;

                public class Arreglos {
                    public int largo(int[] xs) {
                        return xs.clone().length;
                    }
                }
                """));

        assertThat(metodo(foto, "Arreglos", "largo/1")).containsEntry("atfd", 0);
    }

    @Test
    void unMetodoDeUnaClaseAnonimaComoReceptorNoEsUnAccesoADatos() {
        DomainSnapshot foto = dominio(Map.of("Anonima.java", """
                package com.empresa.proyecto.domain;

                public class Anonima {
                    public int valor() {
                        return new Object() {
                            int f() {
                                return 1;
                            }
                        }.f();
                    }
                }
                """));

        assertThat(metodo(foto, "Anonima", "valor/0")).containsEntry("atfd", 0).containsEntry("cyclo", 1);
    }

    /**
     * Límites reales del symbol solver de JavaParser 3.28 (D-036): Java válido que javac compila pero
     * cuya inferencia de tipos el solver no completa. La medición falla cerrado; en una escritura que
     * compila, el pipeline lo informa como límite del analizador (D-042).
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "return Stream.of(new Reg(1, 2)).reduce(new Reg(0, 0), (a, b) -> new Reg(a.x() + b.x(), a.y())).y();",
        "return rs.stream().sorted(Comparator.comparing(Reg::x).thenComparing(Reg::y)).findFirst().map(Reg::x).orElse(0);",
        "return rs.stream().map(r -> Map.entry(r.x(), r)).filter(e -> e.getValue().y() > 0).mapToInt(e -> e.getKey()).sum();"
    })
    void laInferenciaQueElSolverNoCompletaFallaCerrado(String cuerpo) {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Limite.java", """
                package com.empresa.proyecto.domain;

                import java.util.Comparator;
                import java.util.List;
                import java.util.Map;
                import java.util.stream.Stream;

                public class Limite {
                    public int medir(List<Reg> rs) {
                        %s
                    }
                }
                """.formatted(cuerpo)));

        assertThatThrownBy(() -> foto.inspect(new ClassName("Limite"), calculadora::measure))
                .isInstanceOf(UnresolvedSymbolException.class);
    }

    @Test
    void unTipoInexistenteSigueFallandoCerrado() {
        DomainSnapshot foto = dominio(Map.of("Roto.java", """
                package com.empresa.proyecto.domain;

                public class Roto {
                    public int romper(Fantasma f) {
                        return f.valor;
                    }
                }
                """));

        assertThatThrownBy(() -> foto.inspect(new ClassName("Roto"), calculadora::measure))
                .isInstanceOf(UnresolvedSymbolException.class);
    }

    // --- Punto 5: sobrecargas de igual aridad ---

    @Test
    void lasSobrecargasDeIgualAridadSeDistinguenPorLosTiposDeSusParametros() {
        DomainSnapshot foto = dominio(Map.of("Sobrecargada.java", """
                package com.empresa.proyecto.domain;

                public class Sobrecargada {
                    public int medir(int x) {
                        return x;
                    }

                    public int medir(String s) {
                        return s.isEmpty() ? 0 : 1;
                    }

                    public int otra() {
                        return 0;
                    }
                }
                """));

        assertThat(miembros(foto, "Sobrecargada")).containsExactly("medir/1(int)", "medir/1(String)", "otra/0");
    }

    private DomainSnapshot dominio(Map<String, String> fuentes) {
        Dominios dominios = new Dominios(raiz);
        fuentes.forEach(dominios::conFuente);
        try (Workspace workspace = Workspace.at(raiz)) {
            return workspace.snapshot();
        }
    }

    private Map<String, Object> deClase(DomainSnapshot foto, String clase) {
        return foto.inspect(new ClassName(clase), calculadora::measure).orElseThrow().asDetailedJsonObject();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> metodos(DomainSnapshot foto, String clase) {
        return (List<Map<String, Object>>) deClase(foto, clase).get("methods");
    }

    private List<Object> miembros(DomainSnapshot foto, String clase) {
        return metodos(foto, clase).stream().map(metodo -> metodo.get("member")).toList();
    }

    private Map<String, Object> metodo(DomainSnapshot foto, String clase, String miembro) {
        return metodos(foto, clase).stream()
                .filter(metodo -> miembro.equals(metodo.get("member")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no está el método " + miembro + " en " + metodos(foto, clase)));
    }
}
