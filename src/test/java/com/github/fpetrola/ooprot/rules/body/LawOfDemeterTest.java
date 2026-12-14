package com.github.fpetrola.ooprot.rules.body;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

class LawOfDemeterTest {

    private static final Map<String, String> TUS_LIBROS = Map.of(
            "Libro", """
                    /** Un libro que se puede vender. */
                    public class Libro {
                        Autor autor;

                        public Dinero precio() {
                            return new Dinero(1);
                        }

                        public Autor autor() {
                            return autor;
                        }
                    }
                    """,
            "Autor", """
                    /** Escribe libros. */
                    public class Autor {
                        public String firma() {
                            return "";
                        }
                    }
                    """,
            "Catalogo", """
                    /** Conoce el precio de cada libro. */
                    public class Catalogo {
                        public Dinero precioDe(Libro libro) {
                            return libro.precio();
                        }
                    }
                    """,
            "Carrito", """
                    import java.util.ArrayList;
                    import java.util.List;

                    /** Junta los libros que un cliente quiere comprar. */
                    public class Carrito {
                        Catalogo catalogo;
                        final List<Libro> libros = new ArrayList<>();

                        public Catalogo catalogo() {
                            return catalogo;
                        }

                        public List<Libro> libros() {
                            return libros;
                        }

                        public Dinero total() {
                            return new Dinero(0);
                        }
                    }
                    """,
            "Ayuda", """
                    /** Ayuda a encontrar catálogos. */
                    public class Ayuda {
                        public static Catalogo catalogoDe(Carrito carrito) {
                            return carrito.catalogo();
                        }

                        public static Catalogo mismo(Catalogo catalogo) {
                            return catalogo;
                        }

                        public static Ayuda nueva(Carrito carrito) {
                            return new Ayuda();
                        }

                        public Dinero ayudar() {
                            return Dinero.CERO;
                        }
                    }
                    """,
            "Dinero", """
                    public record Dinero(int monto) {
                        public static final Dinero CERO = new Dinero(0);

                        public Dinero sumar(Dinero otro) {
                            return new Dinero(monto + otro.monto);
                        }
                    }
                    """);

    @TempDir
    Path raiz;

    private final LawOfDemeter regla = new LawOfDemeter(DominioDePrueba.PERFIL);

    // --- rechazo: mensajes a extraños, también con la cadena partida (E-014) ---

    @ParameterizedTest
    @ValueSource(strings = {
        "return carrito.catalogo().precioDe(libro);",
        "Catalogo catalogo = carrito.catalogo(); return catalogo.precioDe(libro);",
        "var catalogo = carrito.catalogo(); return catalogo.precioDe(libro);",
        "Catalogo catalogo = null; catalogo = carrito.catalogo(); return catalogo.precioDe(libro);",
        "Catalogo catalogo = carrito.catalogo(); Catalogo otro = catalogo; return otro.precioDe(libro);",
        "return carrito.catalogo.precioDe(libro);"
    })
    void rechazaUnMensajeAUnCatalogoAjeno(String cuerpo) {
        List<Violation> violaciones = violaciones("""
                /** Cobra. */
                public class Cajero {
                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        %s
                    }
                }
                """.formatted(cuerpo));

        assertThat(enMiembros(violaciones)).containsExactly("MESSAGE_TO_STRANGER@cobrar/2");
        assertThat(DominioDePrueba.evidencia(violaciones.getFirst()).getFirst())
                .containsEntry("class", "com.empresa.proyecto.domain.Cajero").containsKey("line");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineMessage").contains("Catalogo");
    }

    // --- revisión de la Fase 3: blanqueos por estáticas, contenedores, mapeos, referencias ligadas y campos ---

    @ParameterizedTest
    @ValueSource(strings = {
        "return Ayuda.catalogoDe(carrito).precioDe(libro);",
        "return Ayuda.mismo(carrito.catalogo()).precioDe(libro);",
        "return java.util.Objects.requireNonNull(carrito.catalogo()).precioDe(libro);",
        "Catalogo[] cs = { carrito.catalogo() }; return cs[0].precioDe(libro);",
        "Catalogo[] cs = new Catalogo[1]; cs[0] = carrito.catalogo(); return cs[0].precioDe(libro);",
        "return java.util.List.of(carrito.catalogo()).get(0).precioDe(libro);",
        "return java.util.Optional.of(carrito.catalogo()).get().precioDe(libro);",
        "return java.util.Collections.singletonList(carrito.catalogo()).iterator().next().precioDe(libro);",
        "return java.util.Map.entry(carrito.catalogo(), libro).getKey().precioDe(libro);",
        "java.util.List<Catalogo> cs = new java.util.ArrayList<>(); cs.add(carrito.catalogo()); return cs.get(0).precioDe(libro);",
        "for (Catalogo c : java.util.List.of(carrito.catalogo())) { return c.precioDe(libro); } return Dinero.CERO;",
        "return java.util.Optional.of(carrito).map(c -> c.catalogo()).get().precioDe(libro);",
        "return java.util.stream.Stream.of(carrito).map(Carrito::catalogo).map(k -> k.precioDe(libro)).findFirst().get();",
        "java.util.function.Function<Libro, Dinero> f = carrito.catalogo()::precioDe; return f.apply(libro);",
        "Catalogo c = switch (libro.hashCode()) { case 1 -> null; default -> carrito.catalogo(); }; return c.precioDe(libro);",
        "Catalogo c = carrito.catalogo(); java.util.function.Function<Libro, Dinero> f = c::precioDe; return f.apply(libro);"
    })
    void rechazaLosBlanqueosDelExtrano(String cuerpo) {
        assertThat(enMiembros(violaciones("""
                /** Cobra. */
                public class Cajero {
                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        %s
                    }
                }
                """.formatted(cuerpo)))).isNotEmpty().allMatch(violacion -> violacion.equals("MESSAGE_TO_STRANGER@cobrar/2"));
    }

    @Test
    void guardarAlExtranoEnUnCampoPropioNoLoVuelveAmigo() {
        assertThat(enMiembros(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private Catalogo guardado;

                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        this.guardado = carrito.catalogo();
                        return guardado.precioDe(libro);
                    }

                    public Dinero otraVez(Libro libro) {
                        return guardado.precioDe(libro);
                    }
                }
                """))).containsExactly("MESSAGE_TO_STRANGER@cobrar/2", "MESSAGE_TO_STRANGER@otraVez/1");
    }

    /**
     * Fase 9a (D-096): el patrón State. Un estado propio que se reemplaza por lo que devuelve un mensaje a ese mismo
     * estado, del mismo tipo que el campo ({@code estado = estado.siguiente()}), sigue siendo propio: es la transición,
     * no un extraño que se guarda (E-053).
     */
    @Test
    void unEstadoQueSeReemplazaPorLoQueDevuelveSuPropioMensajeSigueSiendoPropio() {
        Map<String, String> clases = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public void avanzar() {
                        estado = estado.siguiente();
                    }

                    public void registrar(Libro libro) {
                        this.estado = (estado.conLibro(libro));
                    }

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }
                }
                """);

        assertThat(DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla)).isEmpty();
    }

    /** La transición no blanquea: si recibe un extraño o devuelve otro tipo, el campo queda contaminado. */
    @Test
    void unaTransicionQueRecibeUnExtranoODevuelveOtroTipoContaminaElCampo() {
        Map<String, String> conExtrano = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public void cambiar(Carrito carrito) {
                        estado = estado.con(carrito.catalogo());
                    }

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }
                }
                """);
        Map<String, String> otroTipo = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public void cambiar() {
                        estado = estado.alterno();
                    }

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }
                }
                """);

        assertThat(enMiembros(DominioDePrueba.con(raiz.resolve("a"), conExtrano).violaciones("Cajero", regla)))
                .contains("MESSAGE_TO_STRANGER@recargar/1");
        assertThat(enMiembros(DominioDePrueba.con(raiz.resolve("b"), otroTipo).violaciones("Cajero", regla)))
                .contains("MESSAGE_TO_STRANGER@recargar/1");
    }

    /**
     * E-109: una "transición" que recibe un objeto del tipo del campo (o asignable a él) puede devolverlo tal cual: es
     * un setter lavado ({@code estado = estado.luego(nuevo)}). No se exime: el campo queda contaminado, como antes de
     * D-096.
     */
    @org.junit.jupiter.params.ParameterizedTest
    @ValueSource(strings = {"estado = estado.luego(nuevo);", "estado = estado.luego(new Inicial());",
            "estado = estado.conInicial(new Inicial());"})
    void unaTransicionQueRecibeAlgoDelTipoDelCampoNoSeExime(String cuerpo) {
        Map<String, String> clases = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public void cambiar(Estado nuevo) {
                        %s
                    }

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }
                }
                """.formatted(cuerpo));

        assertThat(enMiembros(DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla)))
                .contains("MESSAGE_TO_STRANGER@recargar/1");
    }

    /** Fase 9a, revisión: la transición en un ternario de dos transiciones o a través de una local es la misma. */
    @org.junit.jupiter.params.ParameterizedTest
    @ValueSource(strings = {"estado = pagado ? estado.siguiente() : estado.cancelar();",
            "estado = (pagado ? estado.siguiente() : estado);",
            "Estado nuevo = estado.siguiente();\nestado = nuevo;",
            "final Estado nuevo = pagado ? estado.siguiente() : estado.cancelar();\nestado = nuevo;"})
    void laTransicionEnUnTernarioOEnUnaLocalSigueSiendoPropia(String cuerpo) {
        Map<String, String> clases = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public void revisar(boolean pagado) {
                        %s
                    }

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }
                }
                """.formatted(cuerpo));

        assertThat(DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla)).isEmpty();
    }

    /** Una local de transición que después se reasigna con otra cosa ya no es una transición. */
    @Test
    void unaLocalDeTransicionReasignadaContaminaElCampo() {
        Map<String, String> clases = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public void revisar(Carrito carrito) {
                        Estado nuevo = estado.siguiente();
                        nuevo = nuevo.con(carrito.catalogo());
                        estado = nuevo;
                    }

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }
                }
                """);

        assertThat(enMiembros(DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla)))
                .contains("MESSAGE_TO_STRANGER@recargar/1");
    }

    /** La evidencia de un campo contaminado nombra el miembro donde se contaminó, no solo la línea. */
    @Test
    void laEvidenciaDeLaContaminacionNombraElMiembroQueLaHizo() {
        Map<String, String> clases = conEstados("""
                /** Cobra. */
                public class Cajero {
                    private Estado estado = new Inicial();

                    public Dinero recargar(Dinero costo) {
                        return estado.recargo(costo);
                    }

                    public void cambiar(Estado nuevo) {
                        estado = estado.luego(nuevo);
                    }
                }
                """);

        List<Violation> violaciones = DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla);
        Violation enRecargar = violaciones.stream().filter(violacion -> enMiembros(List.of(violacion)).getFirst()
                .equals("MESSAGE_TO_STRANGER@recargar/1")).findFirst().orElseThrow();
        assertThat(DominioDePrueba.evidencia(enRecargar)).anySatisfy(item -> assertThat(item)
                .containsEntry("contaminatedBy", "estado = estado.luego(nuevo)").containsEntry("contaminatedIn", "cambiar/1"));
    }

    private static Map<String, String> conEstados(String cajero) {
        Map<String, String> clases = new LinkedHashMap<>(TUS_LIBROS);
        clases.put("Estado", """
                /** Decide cómo sigue la venta. */
                public interface Estado {
                    Estado siguiente();
                    Estado conLibro(Libro libro);
                    Estado con(Catalogo catalogo);
                    Inicial alterno();
                    Estado luego(Estado otro);
                    Estado conInicial(Inicial inicial);
                    Estado cancelar();
                    Dinero recargo(Dinero costo);
                }
                """);
        clases.put("Inicial", """
                /** Arranca la venta. */
                public final class Inicial implements Estado {
                    public Estado siguiente() {
                        return new Inicial();
                    }

                    public Estado conLibro(Libro libro) {
                        return new Inicial();
                    }

                    public Estado con(Catalogo catalogo) {
                        return new Inicial();
                    }

                    public Inicial alterno() {
                        return new Inicial();
                    }

                    public Estado luego(Estado otro) {
                        return new Inicial();
                    }

                    public Estado conInicial(Inicial inicial) {
                        return new Inicial();
                    }

                    public Estado cancelar() {
                        return new Inicial();
                    }

                    public Dinero recargo(Dinero costo) {
                        return costo;
                    }
                }
                """);
        clases.put("Cajero", cajero);
        return clases;
    }

    /** La evidencia cita la asignación que volvió extraño al campo, no solo el uso (E-053). */
    @Test
    void laEvidenciaDeUnCampoContaminadoCitaLaAsignacion() {
        List<Violation> violaciones = violaciones("""
                /** Cobra. */
                public class Cajero {
                    private final Catalogo catalogo;

                    public Cajero(Carrito carrito) {
                        this.catalogo = carrito.catalogo();
                    }

                    public Dinero cobrar(Libro libro) {
                        return catalogo.precioDe(libro);
                    }
                }
                """);

        assertThat(enMiembros(violaciones)).containsExactly("MESSAGE_TO_STRANGER@cobrar/1");
        assertThat(DominioDePrueba.evidencia(violaciones.getFirst()))
                .anySatisfy(item -> assertThat(item).containsEntry("contaminatedBy", "this.catalogo = carrito.catalogo()")
                        .containsEntry("line", 8));
    }

    /** Un constructor de copia toma el campo de otra instancia de la propia clase: sigue siendo propio. */
    @Test
    void copiarElCampoDeOtraInstanciaDeLaClaseNoLoContamina() {
        assertThat(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private final Catalogo catalogo;
                    private final java.util.List<Libro> libros;

                    public Cajero(Catalogo catalogo) {
                        this.catalogo = catalogo;
                        this.libros = new java.util.ArrayList<>();
                    }

                    public Cajero(Cajero otro) {
                        this.catalogo = otro.catalogo;
                        this.libros = new java.util.ArrayList<>(otro.libros);
                    }

                    public Dinero cobrar(Libro libro) {
                        libros.forEach(cada -> cada.precio());
                        return catalogo.precioDe(libro);
                    }
                }
                """)).isEmpty();
    }

    @Test
    void unCampoQueSeLlenaConParametrosSigueSiendoAmigoAunqueUnaLocalSeLlameIgual() {
        assertThat(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private Catalogo catalogo;

                    public Cajero(Catalogo catalogo) {
                        this.catalogo = catalogo;
                    }

                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        Catalogo otro = carrito.catalogo() == null ? catalogo : catalogo;
                        return catalogo.precioDe(libro).sumar(otro.precioDe(libro));
                    }

                    public void cambiar(Catalogo catalogo) {
                        this.catalogo = catalogo;
                    }
                }
                """)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "return new StringBuilder().append(libro.precio()).append(\": \").append(\"x\").toString();",
        "return FORMATO.matcher(\"123\").matches() ? \"si\" : \"no\";",
        "Catalogo elegido = switch (libro.hashCode()) { case 1 -> catalogo; default -> otroCatalogo; }; return elegido.precioDe(libro).toString();",
        "libros.sort(Comparator.comparing(Libro::autor, (a, b) -> 0)); return ORDEN.toString();",
        "return libros.stream().map(Libro::precio).reduce(Dinero.CERO, Dinero::sumar).toString();",
        "return Ayuda.nueva(carrito).ayudar().toString();",
        "return String.valueOf(libros.stream().filter(libro::equals).count());",
        "java.util.stream.IntStream.range(0, 3).forEach(i -> libros.add(libro)); return \"\";"
    })
    void aceptaCadenasDelJdkSwitchesSobreCamposYEstaticasSinCadena(String cuerpo) {
        assertThat(violaciones("""
                import java.util.ArrayList;
                import java.util.Comparator;
                import java.util.List;
                import java.util.regex.Pattern;

                /** Cobra. */
                public class Cajero {
                    private static final Pattern FORMATO = Pattern.compile("[0-9]+");
                    private static final Comparator<Libro> ORDEN = Comparator.comparing(Libro::autor, (a, b) -> 0);
                    private final Catalogo catalogo = new Catalogo();
                    private final Catalogo otroCatalogo = new Catalogo();
                    private final List<Libro> libros = new ArrayList<>();

                    public String cobrar(Carrito carrito, Libro libro) {
                        %s
                    }
                }
                """.formatted(cuerpo))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "return carrito.libros().stream().map(libro -> libro.precio()).toList();",
        "return carrito.libros().stream().map(Libro::precio).toList();",
        "List<Dinero> precios = new ArrayList<>(); for (Libro libro : carrito.libros()) { precios.add(libro.precio()); } return precios;",
        "return carrito.libros().get(0).autor().firma().isEmpty() ? List.of() : List.of();"
    })
    void rechazaMensajesALosElementosDeUnaColeccionAjena(String cuerpo) {
        assertThat(enMiembros(violaciones("""
                import java.util.ArrayList;
                import java.util.List;

                /** Cobra. */
                public class Cajero {
                    public List<Dinero> precios(Carrito carrito) {
                        %s
                    }
                }
                """.formatted(cuerpo)))).isNotEmpty().allMatch(violacion -> violacion.equals("MESSAGE_TO_STRANGER@precios/1"));
    }

    @Test
    void rechazaTambienEnInicializadoresYEnClasesAnidadas() {
        assertThat(enMiembros(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private final Carrito carrito = new Carrito();
                    private final Dinero inicial = carrito.catalogo().precioDe(new Libro());

                    static class Ayuda {
                        Dinero precio(Carrito carrito, Libro libro) {
                            return carrito.catalogo().precioDe(libro);
                        }
                    }
                }
                """))).containsExactly("MESSAGE_TO_STRANGER@inicial", "MESSAGE_TO_STRANGER@Ayuda.precio/2");
    }

    // --- casos legítimos vecinos ---

    @ParameterizedTest
    @ValueSource(strings = {
        "return this.total();",
        "return total();",
        "return catalogo.precioDe(libro);",
        "return this.catalogo.precioDe(libro);",
        "return carrito.total();",
        "return new Catalogo().precioDe(libro);",
        "return catalogo().precioDe(libro);",
        "return libros.stream().map(otro -> otro.precio()).reduce(Dinero.CERO, (uno, dos) -> uno.sumar(dos));",
        "Dinero suma = Dinero.CERO; for (Libro otro : libros) { suma = suma.sumar(otro.precio()); } return suma;",
        "return autores.get(libro).firma().isEmpty() ? Dinero.CERO : total();",
        "return carrito.libros().isEmpty() ? Dinero.CERO : carrito.total().sumar(Dinero.CERO);",
        "return new Dinero(carrito.libros().stream().filter(otro -> otro != null).map(String::valueOf).map(String::trim).toList().size());",
        "return Optional.ofNullable(libro).map(otro -> otro.precio()).orElse(Dinero.CERO);",
        "return Dinero.CERO.sumar(libro.precio());",
        "return new Dinero(new BigDecimal(\"2\").add(BigDecimal.ONE).setScale(2).intValue());"
    })
    void aceptaMensajesAThisCamposParametrosCreadosResultadosPropiosValoresYCadenasDelJdk(String cuerpo) {
        assertThat(violaciones("""
                import java.math.BigDecimal;
                import java.util.ArrayList;
                import java.util.HashMap;
                import java.util.List;
                import java.util.Map;
                import java.util.Optional;

                /** Cobra. */
                public class Cajero {
                    private Catalogo catalogo;
                    private final List<Libro> libros = new ArrayList<>();
                    private final Map<Libro, Autor> autores = new HashMap<>();

                    private Catalogo catalogo() {
                        return catalogo;
                    }

                    public Dinero total() {
                        return Dinero.CERO;
                    }

                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        %s
                    }
                }
                """.formatted(cuerpo))).isEmpty();
    }

    @Test
    void unTipoQueNoResuelveEnElReceptorDeUnExtranoFallaCerrado() {
        DominioDePrueba dominio = dominio("""
                /** Cobra. */
                public class Cajero {
                    public int cobrar(Carrito carrito) {
                        return carrito.fantasma().valor();
                    }
                }
                """);

        assertThatThrownBy(() -> dominio.violaciones("Cajero", regla)).isInstanceOf(RejectedException.class)
                .hasMessageStartingWith("UNRESOLVED_TYPE");
    }

    /** Arrastre de la Fase 3: una lambda de comparación después de una referencia a método resuelve sus parámetros. */
    @Test
    void unaLambdaDeOrdenDespuesDeUnaReferenciaAMetodoResuelve() {
        Map<String, String> clases = new LinkedHashMap<>(TUS_LIBROS);
        clases.put("Edicion", """
                /** Una edición de un libro. */
                public class Edicion {
                    private final java.time.Year anio = java.time.Year.of(2020);

                    public int ordenRespectoDe(Edicion otra) {
                        return anio.compareTo(otra.anio);
                    }
                }
                """);
        clases.put("Cajero", """
                import java.util.List;
                import java.util.Map;

                /** Cobra. */
                public class Cajero {
                    private final Map<Edicion, Dinero> precios = new java.util.HashMap<>();

                    public List<Edicion> ediciones() {
                        return precios.entrySet().stream().map(Map.Entry::getKey).sorted((uno, otro) -> uno.ordenRespectoDe(otro))
                                .toList();
                    }
                }
                """);

        // Tramo 8b: devolver las claves de todo el mapa transformadas es la señal DISGUISED_ACCESSOR/WHOLE_STATE_MAPPED
        // (human_review); lo que fija este test es que la lambda resuelve y nada bloquea.
        assertThat(DominioDePrueba.codigos(DominioDePrueba.con(raiz, clases).violaciones("Cajero",
                com.github.fpetrola.ooprot.rules.Profile.DOMAIN.rulesWith(DominioDePrueba.PERFIL))))
                .containsExactly("DISGUISED_ACCESSOR/WHOLE_STATE_MAPPED");
    }

    // --- arrastre de la Fase 3: la sugerencia apunta al colaborador directo ---

    @ParameterizedTest
    @ValueSource(strings = {"return carrito.catalogo().precioDe(libro);",
        "Catalogo catalogo = carrito.catalogo(); return catalogo.precioDe(libro);"})
    void laSugerenciaApuntaAlColaboradorDirectoQueTieneQueRecibirElMensaje(String cuerpo) {
        List<Violation> encontradas = violaciones("/** Cobra. */\npublic class Cajero {\n"
                + "public Dinero cobrar(Carrito carrito, Libro libro) { " + cuerpo + " }\n}\n");

        assertThat(encontradas).singleElement().satisfies(violacion -> assertThat(violacion.<String>describeOn(
                (regla, subcodigo, miembro, evidencia, motivo, refactoring, destino, pista) -> refactoring + " " + destino))
                .isEqualTo("defineMessage Carrito"));
    }

    // --- E-049 y E-069 (Fase 4, D-064): blanquear al extraño con un método propio que lo recibe o lo devuelve ---

    @ParameterizedTest
    @ValueSource(strings = {
        // E-049: el método propio recibe al extraño como parámetro
        "public Dinero cobrar(Carrito carrito, Libro libro) { return precio(carrito.catalogo(), libro); }"
                + " private Dinero precio(Catalogo catalogo, Libro libro) { return catalogo.precioDe(libro); }",
        // E-069: el método propio devuelve al extraño
        "public Dinero cobrar(Carrito carrito, Libro libro) { return yo(carrito.catalogo()).precioDe(libro); }"
                + " private Catalogo yo(Catalogo catalogo) { return catalogo; }",
        "public Dinero cobrar(Carrito carrito, Libro libro) { return catalogoDe(carrito).precioDe(libro); }"
                + " private Catalogo catalogoDe(Carrito carrito) { return carrito.catalogo(); }",
        // E-069: el método propio se lo pasa a una lambda
        "public Dinero cobrar(Carrito carrito, Libro libro) { return con(carrito.catalogo(), c -> c.precioDe(libro)); }"
                + " private Dinero con(Catalogo catalogo, java.util.function.Function<Catalogo, Dinero> f) { return f.apply(catalogo); }",
        // E-069 reabierta: el método propio como referencia (this::suCatalogo) dentro de un Optional
        "public Dinero cobrar(Carrito carrito, Libro libro) {"
                + " return java.util.Optional.of(carrito).map(this::suCatalogo).orElseThrow().precioDe(libro); }"
                + " private Catalogo suCatalogo(Carrito carrito) { return carrito.catalogo(); }"
    })
    void blanquearAlExtranoConUnMetodoPropioNoLoVuelveAmigo(String metodos) {
        assertThat(codigos(violaciones("/** Cobra. */\npublic class Cajero {\n" + metodos + "\n}\n")))
                .isNotEmpty().allMatch("LAW_OF_DEMETER/MESSAGE_TO_STRANGER"::equals);
    }

    @Test
    void unMetodoPropioQueRecibeParametrosYCamposPropiosSigueSiendoAmigo() {
        assertThat(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private final Catalogo catalogo = new Catalogo();

                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        return precio(catalogo, libro).sumar(yo(catalogo).precioDe(libro)).sumar(con(catalogo, c -> c.precioDe(libro)));
                    }

                    private Dinero precio(Catalogo otro, Libro libro) {
                        return otro.precioDe(libro);
                    }

                    private Catalogo yo(Catalogo otro) {
                        return otro;
                    }

                    private Dinero con(Catalogo otro, java.util.function.Function<Catalogo, Dinero> f) {
                        return f.apply(otro);
                    }
                }
                """)).isEmpty();
    }

    // --- evasión más barata que queda (E-071): pasarle el extraño a otro objeto que lo usa ---

    @Test
    void elExtranoPasadoAOtroObjetoPasaYQuedaAbierto() {
        assertThat(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private final Catalogo catalogo = new Catalogo();

                    public Dinero cobrar(Carrito carrito, Libro libro) {
                        return catalogo.precioDe(carrito.libros().get(0));
                    }
                }
                """)).isEmpty();
        assertThat(regla.description().asJsonObject().get("cheapestEvasion").toString()).contains("E-071");
    }

    private List<Violation> violaciones(String cajero) {
        return dominio(cajero).violaciones("Cajero", regla);
    }

    private DominioDePrueba dominio(String cajero) {
        Map<String, String> clases = new LinkedHashMap<>(TUS_LIBROS);
        clases.put("Cajero", cajero);
        return DominioDePrueba.con(raiz, clases);
    }
}
