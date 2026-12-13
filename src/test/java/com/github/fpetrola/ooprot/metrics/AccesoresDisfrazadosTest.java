package com.github.fpetrola.ooprot.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Accesores que no tienen la forma mínima de D-036 (E-026 a E-032, Fase 4, D-058): por la forma, un
 * método que solo devuelve un campo (con paréntesis, un cast, un envoltorio trivial, una variable
 * intermedia o parámetros que no usa) o que solo guarda parámetros en campos (también fluido) es un
 * accesor. Quien lo llama lee un dato ajeno (ATFD) y no cuenta como funcional en WOC.
 */
class AccesoresDisfrazadosTest {

    private static final String FUENTE = """
            package com.empresa.proyecto.domain;

            import java.math.BigDecimal;
            import java.util.ArrayList;
            import java.util.Collections;
            import java.util.List;
            import java.util.Objects;
            import java.util.Optional;

            public class Fuente extends Base {
                private BigDecimal total;
                private int unidades;
                private String nombre;
                private List<String> items = new ArrayList<>();
                private java.util.Map<String, Integer> tabla = new java.util.HashMap<>();
                private String[] partes = new String[2];
                private static final int PRIMERO = 0;

                public Fuente(BigDecimal total) {
                    this.total = total;
                }

                %s

                private BigDecimal mismo(BigDecimal valor) {
                    return valor;
                }
            }
            """;

    private static final String BASE = """
            package com.empresa.proyecto.domain;

            public class Base {
                protected int heredado;
            }
            """;

    @TempDir
    Path raiz;

    @ParameterizedTest
    @ValueSource(strings = {
            "public BigDecimal m() { return (total); }",                         // E-026
            "public BigDecimal m(boolean ignorado) { return total; }",           // E-027
            "public BigDecimal m() { BigDecimal r = total; return r; }",         // E-028
            "public int m() { return unidades + 0; }",                           // E-029
            "public String m() { return \"\" + nombre; }",
            "public BigDecimal m() { return Objects.requireNonNull(total); }",
            "public Optional<BigDecimal> m() { return Optional.of(this.total); }",
            "public List<String> m() { return List.copyOf(items); }",
            "public List<String> m() { return Collections.unmodifiableList(items); }",
            "public List<String> m() { return new ArrayList<>(items); }",
            "public Object m() { return (Object) total; }",
            "public Fuente m(BigDecimal v) { this.total = v; return this; }",    // E-030
            "public void m(BigDecimal v) { this.total = (v); }",                 // E-031
            "public void m(BigDecimal v) { total = Objects.requireNonNull(v); }",
            "public void m(BigDecimal v, int u) { this.total = v; this.unidades = u; }",
            "public int m() { return heredado; }",                               // E-032
            // E-072 (D-069): relleno, alias, ramas, envoltorios que se deshacen
            "public BigDecimal m() { items.size(); return total; }",
            "public BigDecimal m() { BigDecimal a; a = total; BigDecimal b = a; return b; }",
            "public BigDecimal m() { return items.isEmpty() ? total : total; }",
            "public BigDecimal m() { if (total != null) { return total; } throw new IllegalStateException(); }",
            "public BigDecimal m() { try { return total; } finally { } }",
            "public BigDecimal m() { return switch (1) { default -> total; }; }",
            "public BigDecimal m() { java.util.function.Supplier<BigDecimal> s = () -> total; return s.get(); }",
            "public BigDecimal m() { return Optional.of(total).get(); }",
            "public BigDecimal m() { return Optional.of(total).orElseThrow(); }",
            "public BigDecimal m() { return List.of(total).get(0); }",
            "public BigDecimal m() { return java.util.stream.Stream.of(total).findFirst().orElseThrow(); }",
            "public BigDecimal m() { return Objects.requireNonNullElse(total, total); }",
            "public BigDecimal m() { for (BigDecimal t : List.of(total)) { return t; } throw new IllegalStateException(); }",
            "public BigDecimal m() { BigDecimal[] c = { total }; return c[0]; }",
            "public Object[] m() { return new Object[] { total, items }; }",
            "public java.util.Map<String, Object> m() { return java.util.Map.of(\"total\", total, \"items\", items); }",
            // E-074: vistas de colecciones
            "public java.util.Map<String, Integer> m() { return tabla; }",
            "public java.util.Set<java.util.Map.Entry<String, Integer>> m() { return tabla.entrySet(); }",
            "public java.util.Set<String> m() { return tabla.keySet(); }",
            "public java.util.Collection<Integer> m() { return tabla.values(); }",
            "public List<Integer> m() { return tabla.values().stream().toList(); }",
            "public java.util.Map<String, Integer> m() { return new java.util.TreeMap<>(tabla); }",
            "public java.util.Map<String, Integer> m() { return tabla.entrySet().stream().collect(java.util.stream.Collectors.toMap(e -> e.getKey(), e -> e.getValue())); }",
            // E-073: identidades sobre valores
            "public BigDecimal m() { return total.add(BigDecimal.ZERO); }",
            "public BigDecimal m() { return total.multiply(BigDecimal.ONE); }",
            "public BigDecimal m() { return total.negate().negate(); }",
            "public double m() { return total.doubleValue(); }",
            "public BigDecimal m() { return total.setScale(2); }",
            "public String m() { return total.toString(); }",
            "public String m() { return nombre.trim(); }",
            "public String m() { return String.valueOf(nombre); }",
            "public String m() { return nombre.substring(0); }",
            "public int m() { return -(-unidades); }",
            "public int m() { return unidades / 1; }",
            "public int m() { return Math.max(unidades, unidades); }",
            "public Integer m() { return Integer.valueOf(unidades); }",
            "public int m() { int u = 0; u += unidades; return u; }",
            // E-082 a E-084 (D-076): valor por defecto, otra expresión del propio tipo, identidades
            "public BigDecimal m() { return total != null ? total : new BigDecimal(0); }",
            "public BigDecimal m() { return Optional.ofNullable(total).orElseGet(() -> new BigDecimal(0)); }",
            "public BigDecimal m() { return Objects.requireNonNullElse(total, new BigDecimal(0)); }",
            "public BigDecimal m() { Fuente yo = this; return yo.total; }",
            "public BigDecimal m(Fuente otra) { return otra.total; }",
            "public BigDecimal m() { return new Fuente(total).total; }",
            "public BigDecimal m() { return Optional.of(total).map(t -> t).get(); }",
            "public BigDecimal m() { java.util.function.Function<BigDecimal, BigDecimal> f = t -> t; return f.apply(total); }",
            "public BigDecimal m() { return mismo(total); }",
            // E-087 (D-077): la colección propia como registro posicional, con índice o clave fija
            "public String m() { return items.get(0); }",
            "public String m() { return items.get(PRIMERO); }",
            "public Integer m() { return tabla.get(\"total\"); }",
            "public String m() { return partes[1]; }",
            // E-074 ampliada (revisión de la Fase 5): más vistas y copias de la colección entera
            "public List<String> m() { return items.subList(0, items.size()); }",
            "public List<String> m() { return items.reversed(); }",
            "public Object[] m() { return items.toArray(new String[0]); }",
            "public String[] m() { return items.toArray(String[]::new); }",
            "public java.util.ListIterator<String> m() { return items.listIterator(); }",
            "public List<String> m() { return items.stream().sorted((a, b) -> 0).toList(); }",
            "public java.util.stream.Stream<String> m() { return items.stream(); }"
    })
    void unAccesorDisfrazadoEsUnDatoParaQuienLoLlamaYNoEsFuncional(String metodo) {
        DomainSnapshot foto = dominio(metodo);

        assertThat(new Accessor(metodoM(foto)).isAccessor()).as(metodo).isTrue();
        assertThat(deClase(foto, "Fuente")).as(metodo).containsEntry("woc", 0.0);
        assertThat((Integer) lector(foto).get("atfd")).as(metodo).isPositive();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "public BigDecimal m(BigDecimal otro) { return total.add(otro); }",
            "public String m(int i) { return items.get(i); }",
            "public boolean m() { return items.isEmpty(); }",
            "public void m(int u) { unidades += u; }",
            "public Fuente m() { return new Fuente(total); }",
            "public void m(BigDecimal v) { this.total = v.add(total); }",
            "public int m(int u) { return unidades + u; }",
            "public BigDecimal m(BigDecimal cantidad) { return total.multiply(cantidad); }",
            "public Integer m(String clave) { return tabla.get(clave); }",
            "public boolean m(int minimo) { return unidades >= minimo; }",
            "public int m(int otra) { return unidades - otra; }",
            "public int m(int otra) { return Math.max(unidades, otra); }",
            "public int m() { int suma = 0; for (String i : items) { suma += i.length(); } return suma; }",
            "public String m(String buscado) { for (String i : items) { if (i.equals(buscado)) { return i; } } throw new IllegalStateException(); }",
            "public BigDecimal m() { return BigDecimal.ZERO; }",
            "public Fuente m() { return this; }",
            "public int m() { return items.size(); }",
            // D-077: un elemento de una colección propia no es un accesor (la colección entera sí, y la elección fija)
            "public String m(int posicion) { return partes[posicion]; }",
            "public String m() { return items.getLast(); }",
            "public String m() { return items.isEmpty() ? \"\" : items.getFirst(); }",
            "public Fuente m(Fuente otra) { return otra; }"
    })
    void unaOperacionQueCalculaOGuardaAlgoDerivadoNoEsAccesor(String metodo) {
        DomainSnapshot foto = dominio(metodo);

        assertThat(new Accessor(metodoM(foto)).isAccessor()).as(metodo).isFalse();
        assertThat(deClase(foto, "Fuente")).as(metodo).containsEntry("woc", 1.0);
    }

    private DomainSnapshot dominio(String metodo) {
        Dominios dominios = new Dominios(raiz);
        dominios.conFuente("Base.java", BASE).conFuente("Fuente.java", FUENTE.formatted(metodo))
                .conFuente("Lector.java", """
                        package com.empresa.proyecto.domain;

                        public class Lector {
                            public Object leer(Fuente f) {
                                return f.m(%s);
                            }
                        }
                        """.formatted(metodo.contains("m()") ? "" : argumentos(metodo)));
        try (Workspace workspace = Workspace.at(raiz)) {
            return workspace.snapshot();
        }
    }

    private static String argumentos(String metodo) {
        String parametros = metodo.substring(metodo.indexOf("m(") + 2, metodo.indexOf(')'));
        return String.join(", ", java.util.Arrays.stream(parametros.split(",")).map(String::strip)
                .map(parametro -> switch (parametro.substring(0, parametro.indexOf(' '))) {
                    case "boolean" -> "true";
                    case "int" -> "1";
                    default -> "null";
                }).toList());
    }

    private com.github.javaparser.ast.body.MethodDeclaration metodoM(DomainSnapshot foto) {
        return foto.inspect(new ClassName("Fuente"), tipo -> tipo.getMethodsByName("m").getFirst()).orElseThrow();
    }

    private Map<String, Object> deClase(DomainSnapshot foto, String clase) {
        return foto.inspect(new ClassName(clase), new MetricsCalculator()::measure).orElseThrow().asDetailedJsonObject();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> lector(DomainSnapshot foto) {
        return ((List<Map<String, Object>>) deClase(foto, "Lector").get("methods")).getFirst();
    }
}
