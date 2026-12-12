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

        // E-038: el método de la clase anónima es código de valor() (1 + 1 por el método anónimo)
        assertThat(metodo(foto, "Anonima", "valor/0")).containsEntry("atfd", 0).containsEntry("cyclo", 2);
    }

    /**
     * Límites reales del symbol solver de JavaParser 3.28 (D-036): Java válido que javac compila pero
     * cuya inferencia de tipos el solver no completa. La medición falla cerrado; en una escritura que
     * compila, el pipeline lo informa como límite del analizador (D-042).
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "return Stream.of(new Reg(1, 2)).reduce(new Reg(0, 0), (a, b) -> new Reg(a.x() + b.x(), a.y())).y();",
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

    // --- Revisión de la Fase 3: lo que el solver no infiere se deduce por el receptor (Invocation, StaticType) ---

    private static final String DINERO = """
            package com.empresa.proyecto.domain;

            public record Dinero(int monto) {
                public static Dinero cero() {
                    return new Dinero(0);
                }

                public Dinero sumar(Dinero otro) {
                    return new Dinero(monto + otro.monto);
                }

                public Dinero por(int veces) {
                    return new Dinero(monto * veces);
                }
            }
            """;

    @ParameterizedTest
    @ValueSource(strings = {
        "return ds.stream().reduce(Dinero.cero(), Dinero::sumar);",
        "Map<String, Dinero> m = new HashMap<>(); m.merge(\"k\", d, Dinero::sumar); return d;",
        "Map<String, List<Dinero>> m = new HashMap<>(); m.computeIfAbsent(\"k\", l -> new ArrayList<>()).add(d); return d;"
    })
    void lasReferenciasYCadenasQueElSolverNoInfiereSeDeducenPorElReceptor(String cuerpo) {
        DomainSnapshot foto = dominio(Map.of("Dinero.java", DINERO, "Suma.java", """
                package com.empresa.proyecto.domain;

                import java.util.ArrayList;
                import java.util.HashMap;
                import java.util.List;
                import java.util.Map;

                public class Suma {
                    public Dinero sumar(List<Dinero> ds, Dinero d) {
                        %s
                    }
                }
                """.formatted(cuerpo)));

        assertThat(metodo(foto, "Suma", "sumar/2")).containsEntry("atfd", 0);
    }

    @Test
    void unaReferenciaAAccesoresImplicitosEnUnComparadorSeDeduce() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Orden.java", """
                package com.empresa.proyecto.domain;

                import java.util.Comparator;
                import java.util.List;

                public class Orden {
                    public int medir(List<Reg> rs) {
                        return rs.stream().sorted(Comparator.comparing(Reg::x).thenComparing(Reg::y)).findFirst().map(Reg::x).orElse(0);
                    }
                }
                """));

        assertThat(metodo(foto, "Orden", "medir/1")).containsEntry("atfd", 2);
    }

    @Test
    void superEnElCuerpoDeUnaConstanteDeEnumSeResuelveEnElEnum() {
        DomainSnapshot foto = dominio(Map.of("Dinero.java", DINERO, "Recargo.java", """
                package com.empresa.proyecto.domain;

                public enum Recargo {
                    NORMAL,
                    DOBLE {
                        @Override
                        public Dinero aplicarA(Dinero precio) {
                            return super.aplicarA(precio).por(2);
                        }
                    };

                    public Dinero aplicarA(Dinero precio) {
                        return precio;
                    }
                }
                """));

        assertThat(miembros(foto, "Recargo")).contains("aplicarA/1", "DOBLE.aplicarA/1");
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

    // --- Fase 3: variables de patrón fuera de un if con && (D-036) ---

    private static final String CON_OTRO = """
            package com.empresa.proyecto.domain;

            public class ConOtro {
                public Dato otro;
                public int c;

                public ConOtro() {
                }
            }
            """;

    @ParameterizedTest
    @ValueSource(strings = {
        "return o instanceof ConOtro d ? d.c : 0;",
        "int suma = 0; while (o instanceof ConOtro d && suma < d.c) { suma++; } return suma;",
        "if (!(o instanceof ConOtro d)) { return 0; } return d.c;",
        "if (!(o instanceof ConOtro d)) return 0; return d.c;"
    })
    void unaVariableDePatronDeInstanceofFueraDeUnIfConYSeResuelve(String cuerpo) {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "ConOtro.java", CON_OTRO, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        %s
                    }
                }
                """.formatted(cuerpo)));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 1)
                .containsEntry("foreignData", List.of(Map.of("class", DOMINIO + "ConOtro", "attribute", "c")));
    }

    @Test
    void unaCadenaSobreUnaVariableDePatronDeSwitchSeResuelve() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "ConOtro.java", CON_OTRO, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        return switch (o) {
                            case ConOtro d -> d.otro.a;
                            default -> 0;
                        };
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 2);
    }

    @Test
    void varDentroDeUnPatronDeRecordSeResuelve() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        if (o instanceof Reg(var x, var y)) {
                            return x + y;
                        }
                        return 0;
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 2);
    }

    @Test
    void unIndiceDespuesDelCloneDeUnArregloNoEsUnDato() {
        DomainSnapshot foto = dominio(Map.of("Arreglos.java", """
                package com.empresa.proyecto.domain;

                public class Arreglos {
                    public int primero(int[] xs) {
                        return xs.clone()[0];
                    }
                }
                """));

        assertThat(metodo(foto, "Arreglos", "primero/1")).containsEntry("atfd", 0);
    }

    /** D-036: un patrón de record lee cada componente que deconstruye, aunque la variable ligada no se use. */
    @Test
    void unPatronDeRecordCuentaElComponenteAunqueNoSeUseLaVariable() {
        DomainSnapshot foto = dominio(Map.of("Reg.java", REG, "Mirador.java", """
                package com.empresa.proyecto.domain;

                public class Mirador {
                    public int mirar(Object o) {
                        return switch (o) {
                            case Reg(int x, var _) -> x;
                            default -> 0;
                        };
                    }
                }
                """));

        assertThat(metodo(foto, "Mirador", "mirar/1")).containsEntry("atfd", 2);
    }

    // --- Fase 3: E-038 y E-039, todo el código del archivo se atribuye a su clase (D-036) ---

    @Test
    void elCodigoDeUnaClaseAnonimaEsCodigoDelMetodoQueLaContiene() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Ordenador.java", """
                package com.empresa.proyecto.domain;

                import java.util.Comparator;

                public class Ordenador {
                    private int pivote;

                    public Comparator<Dato> comparador() {
                        return new Comparator<>() {
                            private int veces;

                            public int compare(Dato uno, Dato otro) {
                                veces++;
                                return uno.a > otro.b && pivote > 0 ? 1 : 0;
                            }
                        };
                    }
                }
                """));

        // 1 + método anónimo (1) + && (1) + ternario (1); datos ajenos Dato.a y Dato.b; veces y pivote no son ajenos
        assertThat(metodo(foto, "Ordenador", "comparador/0")).containsEntry("cyclo", 4).containsEntry("atfd", 2)
                .containsEntry("fdp", 1);
        assertThat(deClase(foto, "Ordenador")).containsEntry("wmc", 4).containsEntry("atfd", 2);
    }

    @Test
    void elCodigoDeUnaClaseLocalEsCodigoDelMetodoQueLaContiene() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Local.java", """
                package com.empresa.proyecto.domain;

                public class Local {
                    public int calcular(Dato dato) {
                        class Ayuda {
                            int doble() {
                                return dato.a > 0 ? dato.a * 2 : 0;
                            }
                        }
                        return new Ayuda().doble();
                    }
                }
                """));

        assertThat(metodo(foto, "Local", "calcular/1")).containsEntry("cyclo", 3).containsEntry("atfd", 1);
    }

    @Test
    void elCodigoDeUnaClaseAnidadaSeMideEnLaClaseQueLaContiene() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Externa.java", """
                package com.empresa.proyecto.domain;

                public class Externa {
                    private int propio;

                    public int propio() {
                        return propio;
                    }

                    static class Interna {
                        private int suyo;

                        int envidia(Dato dato, Externa externa) {
                            return dato.a + dato.b > suyo ? externa.propio : 0;
                        }
                    }
                }
                """));

        assertThat(miembros(foto, "Externa")).containsExactly("propio/0", "Interna.envidia/2");
        assertThat(metodo(foto, "Externa", "Interna.envidia/2")).containsEntry("cyclo", 2).containsEntry("atfd", 2);
        assertThat(deClase(foto, "Externa")).containsEntry("wmc", 3).containsEntry("atfd", 2)
                .containsEntry("woc", 0.0);
    }

    @Test
    void laLogicaEnUnInicializadorDeCampoCuentaEnLaClase() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Funciones.java", """
                package com.empresa.proyecto.domain;

                import java.util.function.Function;

                public class Funciones {
                    private final Function<Dato, Integer> total = dato -> dato.a > 0 ? dato.a + dato.b : 0;
                    private final int simple = 3;
                }
                """));

        // la lambda (1) y el ternario (1); un inicializador sin decisiones no suma
        assertThat(deClase(foto, "Funciones")).containsEntry("wmc", 2).containsEntry("atfd", 2);
    }

    @Test
    void unBloqueDeInicializacionCuentaComoUnConstructor() {
        DomainSnapshot foto = dominio(Map.of("Dato.java", DATO, "Bloque.java", """
                package com.empresa.proyecto.domain;

                public class Bloque {
                    private static final Dato DATO = new Dato();
                    private int valor;

                    {
                        if (DATO.a > 0) {
                            valor = DATO.b;
                        }
                    }

                    static {
                        DATO.a = 1;
                    }
                }
                """));

        // bloque de instancia: 1 + if; bloque estático: 1
        assertThat(deClase(foto, "Bloque")).containsEntry("wmc", 3).containsEntry("atfd", 2);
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
