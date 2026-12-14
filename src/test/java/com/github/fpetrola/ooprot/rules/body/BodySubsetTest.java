package com.github.fpetrola.ooprot.rules.body;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

class BodySubsetTest {

    private static final String MEDIO = """
            /** Un medio de pago. */
            public interface Medio {
                Dinero pagar(Dinero monto);
            }
            """;
    private static final String TARJETA = """
            /** Paga con crédito. */
            public class Tarjeta implements Medio {
                int cuotas;

                public Dinero pagar(Dinero monto) {
                    return monto;
                }
            }
            """;
    private static final String DINERO = """
            public record Dinero(int monto) {
                public Dinero sumar(Dinero otro) {
                    return new Dinero(monto + otro.monto);
                }

                public boolean equals(Object otro) {
                    return otro instanceof Dinero dinero && dinero.monto == monto
                            && otro.getClass() == getClass() && ((Dinero) otro).monto == monto;
                }

                public int hashCode() {
                    return monto;
                }
            }
            """;

    @TempDir
    Path raiz;

    private final BodySubset regla = new BodySubset(DominioDePrueba.PERFIL);

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "if (medio instanceof Tarjeta) { return monto; } return monto;                     | INSTANCEOF",
        "if (medio instanceof Tarjeta tarjeta) { return monto; } return monto;             | INSTANCEOF",
        "return switch (medio) { case Tarjeta t -> monto; default -> monto; };             | TYPE_PATTERN",
        "return ((Tarjeta) medio).pagar(monto);                                            | CAST",
        "return medio.getClass() == Tarjeta.class ? monto : monto;                         | GET_CLASS",
        "return medio.equals(new Tarjeta()) ? monto : monto;                               | EQUALS_NEW_OBJECT",
        "return new Tarjeta().equals(medio) ? monto : monto;                               | EQUALS_NEW_OBJECT",
        "return java.util.Objects.equals(medio, new Tarjeta()) ? monto : monto;            | EQUALS_NEW_OBJECT",
        "return medio == new Tarjeta() ? monto : monto;                                    | EQUALS_NEW_OBJECT",
        "return medio != new Tarjeta() ? monto : monto;                                    | EQUALS_NEW_OBJECT",
        "return Tarjeta.class.getSimpleName().isEmpty() ? monto : monto;                   | REFLECTION",
        "try { Class.forName(\"x\"); } catch (Exception e) { } return monto;              | REFLECTION",
        "return new Medio() { public Dinero pagar(Dinero otro) { return otro; } }.pagar(monto); | ANONYMOUS_CLASS",
        "class Local { } return monto;                                                     | LOCAL_CLASS",
        "record Par(int a) { } return monto;                                               | LOCAL_CLASS",
        "System.out.println(monto); return monto;                                          | SYSTEM",
        "System.exit(1); return monto;                                                     | SYSTEM",
        "return new Dinero((int) System.currentTimeMillis());                              | SYSTEM",
        "new Thread(() -> { }).start(); return monto;                                      | CONCURRENCY",
        "synchronized (this) { return monto; }                                             | CONCURRENCY",
        "java.util.concurrent.Executors.newSingleThreadExecutor(); return monto;           | CONCURRENCY",
        "return null;                                                                      | NULL_VALUE",
        "java.util.function.Supplier<Dinero> nada = () -> null; return monto;              | NULL_VALUE",
        "return new Dinero(java.util.UUID.randomUUID().hashCode());                        | STATIC_CALL",
        "return new Dinero(java.nio.file.Files.exists(java.nio.file.Path.of(\"x\")) ? 1 : 0); | STATIC_CALL",
        "return new Dinero(java.util.concurrent.ThreadLocalRandom.current().nextInt());    | CONCURRENCY"
    })
    void rechazaLoQueQuedaFueraDelSubconjunto(String cuerpo, String subcodigo) {
        List<Violation> violaciones = violaciones(cajeroCon(cuerpo));

        assertThat(codigos(violaciones)).contains("BODY_SUBSET/" + subcodigo);
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("fuera del subconjunto");
    }

    // --- revisión de la Fase 3: referencias, mensajes de instancia y supertipos de APIs prohibidas; null ---

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "java.util.function.IntConsumer salir = System::exit; salir.accept(1); return monto;           | SYSTEM",
        "java.util.function.LongSupplier r = System::currentTimeMillis; return monto;                  | SYSTEM",
        "java.util.stream.Stream.of(medio).map(Object::getClass).count(); return monto;                | GET_CLASS",
        "java.util.stream.Stream.<Runnable>of(() -> { }).map(Thread::new).forEach(Thread::start); return monto; | CONCURRENCY",
        "new java.util.Timer().cancel(); return monto;                                                  | CONCURRENCY",
        "java.util.List.of(monto).parallelStream().count(); return monto;                               | CONCURRENCY",
        "try { wait(); } catch (InterruptedException e) { } return monto;                               | CONCURRENCY",
        "return (null);                                                                                 | NULL_VALUE",
        "return medio == null ? null : monto;                                                           | NULL_VALUE",
        "Dinero d = null; return d;                                                                     | NULL_VALUE",
        "return java.util.Optional.<Dinero>empty().orElse(null);                                        | NULL_VALUE",
        "java.util.function.Supplier<Dinero> s = () -> { Dinero d = null; return d; }; return monto;    | NULL_VALUE",
        // arrastre de la Fase 3: sin retorno también es un valor nulo (el subcódigo era NULL_RETURN)
        "Dinero d = java.util.Optional.<Dinero>empty().orElse(null); return d != null ? monto : monto; | NULL_VALUE"
    })
    void rechazaReferenciasYMensajesDeApisProhibidasYNullDisfrazado(String cuerpo, String subcodigo) {
        assertThat(codigos(violaciones(cajeroCon(cuerpo)))).contains("BODY_SUBSET/" + subcodigo);
    }

    @Test
    void rechazaLosMensajesDeInstanciaAApisProhibidas() {
        assertThat(enMiembros(violaciones("""
                /** Cobra. */
                public class Cajero {
                    private Class<?> tipo;
                    private java.lang.reflect.Method metodo;
                    private java.util.concurrent.ExecutorService ejecutor;

                    public boolean esDelTipo(Medio medio) {
                        return tipo.isInstance(medio);
                    }

                    public Object invocar(Medio medio) throws Exception {
                        return metodo.invoke(medio);
                    }

                    public void encolar(Dinero monto) {
                        ejecutor.submit(() -> monto.sumar(monto));
                    }

                    public synchronized void cerrar() {
                    }
                }
                """))).contains("REFLECTION@esDelTipo/1", "REFLECTION@invocar/1", "CONCURRENCY@encolar/1", "CONCURRENCY@cerrar");
    }

    @Test
    void rechazaUnTipoDelDominioQueExtiendeUnaApiProhibidaYASuCreacion() {
        Map<String, String> clases = new java.util.HashMap<>(dominioCon(cajeroCon("new Hilo().start(); return monto;")));
        clases.put("Hilo", "/** Corre. */\npublic class Hilo extends Thread {\n}\n");
        DominioDePrueba dominio = DominioDePrueba.con(raiz, clases);

        assertThat(codigos(dominio.violaciones("Hilo", regla))).containsExactly("BODY_SUBSET/CONCURRENCY");
        assertThat(codigos(dominio.violaciones("Cajero", regla))).contains("BODY_SUBSET/CONCURRENCY");
    }

    @Test
    void rechazaElImportEstaticoDeUnaApiProhibidaYUnSegundoTipoEnElArchivo() {
        assertThat(codigos(violaciones("""
                import static java.lang.System.out;

                /** Cobra. */
                public class Cajero {
                    public void avisar() {
                        out.println("x");
                    }
                }

                class Otro {
                }
                """))).contains("BODY_SUBSET/SYSTEM", "BODY_SUBSET/SECONDARY_TYPE");
    }

    @Test
    void elEqualsDeUnValueObjectSoloPuedePreguntarPorSuPropioTipoYSinEfectos() {
        DominioDePrueba dominio = DominioDePrueba.con(raiz, Map.of("Medio", MEDIO, "Tarjeta", TARJETA, "Dinero", DINERO,
                "Precio", """
                        public final class Precio {
                            private final int monto;
                            private int consultas;

                            public Precio(int monto) {
                                this.monto = monto;
                            }

                            public Precio doble() {
                                return new Precio(monto * 2);
                            }

                            public boolean equals(Object otro) {
                                consultas++;
                                return otro instanceof Tarjeta || otro instanceof Precio precio && precio.monto == monto;
                            }

                            public int hashCode() {
                                return monto;
                            }
                        }
                        """));

        assertThat(codigos(dominio.violaciones("Precio", regla))).contains("BODY_SUBSET/INSTANCEOF");
    }

    /** Arrastre de la Fase 3: el equals clásico con getClass() comparado con el del otro y el cast al propio tipo. */
    @Test
    void elEqualsClasicoConGetClassYCastAlPropioTipoSeAcepta() {
        DominioDePrueba dominio = DominioDePrueba.con(raiz, Map.of("Medio", MEDIO, "Tarjeta", TARJETA, "Dinero", DINERO,
                "Precio", """
                        public final class Precio {
                            private final int monto;

                            public Precio(int monto) {
                                this.monto = monto;
                            }

                            public Precio doble() {
                                return new Precio(monto * 2);
                            }

                            @Override
                            public boolean equals(Object otro) {
                                if (this == otro) {
                                    return true;
                                }
                                if (otro == null || getClass() != otro.getClass()) {
                                    return false;
                                }
                                Precio precio = (Precio) otro;
                                return monto == precio.monto;
                            }

                            @Override
                            public int hashCode() {
                                return monto;
                            }
                        }
                        """));

        assertThat(codigos(dominio.violaciones("Precio", com.github.fpetrola.ooprot.rules.Profile.DOMAIN
                .rulesWith(DominioDePrueba.PERFIL)))).isEmpty();
    }

    @Test
    void elEqualsClasicoQueCasteaAOtroTipoSigueRechazado() {
        DominioDePrueba dominio = DominioDePrueba.con(raiz, Map.of("Medio", MEDIO, "Tarjeta", TARJETA, "Dinero", DINERO,
                "Precio", """
                        public final class Precio {
                            private final int monto;

                            public Precio(int monto) {
                                this.monto = monto;
                            }

                            public Precio doble() {
                                return new Precio(monto * 2);
                            }

                            @Override
                            public boolean equals(Object otro) {
                                if (otro == null || getClass() != otro.getClass()) {
                                    return false;
                                }
                                Tarjeta tarjeta = (Tarjeta) otro;
                                return tarjeta.equals(this);
                            }

                            @Override
                            public int hashCode() {
                                return monto;
                            }
                        }
                        """));

        assertThat(codigos(dominio.violaciones("Precio", regla))).contains("BODY_SUBSET/CAST");
    }

    @Test
    void unLiteralDeEnumDelDominioParaEnumMapYEnumSetNoEsReflexion() {
        Map<String, String> clases = new java.util.HashMap<>(dominioCon("""
                import java.util.EnumMap;
                import java.util.EnumSet;
                import java.util.Map;
                import java.util.Set;
                import java.util.regex.Pattern;

                /** Cobra. */
                public class Cajero {
                    private static final Pattern FORMATO = Pattern.compile("[0-9]+");
                    private final Map<Descuento, Dinero> ahorros = new EnumMap<>(Descuento.class);
                    private final Set<Descuento> usados = EnumSet.noneOf(Descuento.class);

                    public boolean valido(String codigo) {
                        return FORMATO.matcher(codigo).matches();
                    }
                }
                """));
        clases.put("Descuento", "public enum Descuento {\n    NINGUNO, ESTUDIANTE\n}\n");

        assertThat(DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla)).isEmpty();
    }

    /** {@code libro::equals}: JavaParser lee el receptor como tipo; es una variable y no es reflexión ni límite. */
    @Test
    void unaReferenciaSobreUnaVariableQueParseaComoTipoSeResuelve() {
        assertThat(violaciones(cajeroCon("return java.util.stream.Stream.of(monto).filter(monto::equals).findFirst().get();")))
                .isEmpty();
    }

    /** JavaParser no parsea enums ni interfaces locales: no es un error interno, es una clase local (D-052). */
    @Test
    void unEnumOUnaInterfazLocalEsUnaClaseLocalYNoUnErrorInterno() {
        assertThat(enMiembros(violaciones("""
                /** Cobra. */
                public class Cajero {
                    public int cobrar() {
                        enum Paso { ABRIR, CERRAR }
                        return Paso.values().length;
                    }

                    public int contar() {
                        interface Contador {
                            int contar();
                        }
                        return 0;
                    }
                }
                """))).contains("LOCAL_CLASS@cobrar/0", "LOCAL_CLASS@contar/0");
    }

    /** D-052: llaves en textos y comentarios, nombres repetidos y líneas del texto original. */
    @Test
    void losTiposLocalesSeLeenSinConfundirLlavesNiNombresYConLasLineasOriginales() {
        List<Violation> violaciones = violaciones("""
                /** Cobra. */
                public class Cajero {
                    public int a() {
                        enum Paso { A; String s() { return "}"; } }
                        return Paso.A.ordinal();
                    }

                    public int b() {
                        /* } */
                        enum Paso {
                            B;
                            int salir() { System.exit(2); return '}'; }
                        }
                        return Paso.B.salir();
                    }
                }
                """);

        assertThat(enMiembros(violaciones)).contains("LOCAL_CLASS@a/0", "LOCAL_CLASS@b/0");
        assertThat(violaciones).extracting(DominioDePrueba::evidencia).extracting(evidencia -> evidencia.getFirst())
                .anySatisfy(primera -> assertThat(primera).containsEntry("expression", "System.exit(2)").containsEntry("line", 14))
                .anySatisfy(primera -> assertThat(primera).containsEntry("member", "a/0").containsEntry("line", 6))
                .anySatisfy(primera -> assertThat(primera).containsEntry("member", "b/0").containsEntry("line", 12));
    }

    /** Si ni reubicando sus tipos locales el archivo parsea, el hallazgo es del archivo, no un error interno. */
    @Test
    void unArchivoConTiposLocalesQueNoSePuedeLeerEsUnaClaseLocalDelArchivo() {
        assertThat(codigos(violaciones("""
                /** Cobra. */
                public class Cajero {
                    public int a() {
                        enum Paso { A }
                        int x = ;
                        return 0;
                    }
                }
                """))).containsExactly("BODY_SUBSET/LOCAL_CLASS");
    }

    @Test
    void rechazaTambienEnInicializadoresDeCampos() {
        assertThat(codigos(DominioDePrueba.con(raiz, dominioCon("""
                /** Cobra. */
                public class Cajero {
                    private final Medio medio = (Medio) new Tarjeta();
                }
                """)).violaciones("Cajero", regla))).containsExactly("BODY_SUBSET/CAST");
    }

    // --- casos legítimos vecinos ---

    @ParameterizedTest
    @ValueSource(strings = {
        "return medio.pagar(monto);",
        "Dinero total = monto; for (int i = 0; i < 3; i++) { total = total.sumar(monto); } return total;",
        "return java.util.stream.Stream.of(monto, monto).reduce(monto, Dinero::sumar);",
        "return java.util.List.of(monto).isEmpty() ? new Dinero(Math.max(1, 2)) : monto;",
        "double tasa = 1.5; return new Dinero((int) (monto.monto() * tasa));",
        "java.util.function.Function<Dinero, Dinero> doble = otro -> otro.sumar(otro); return doble.apply(monto);",
        "return java.util.Optional.of(monto).orElse(new Dinero(Integer.parseInt(\"3\")));",
        "return new Dinero(java.time.LocalDate.now().getYear());",
        "return Dinero.cero();",
        "return Calculos.DOBLE.sumar(monto);",
        "return Calculos.doble(monto);",
        "return monto.equals(new Dinero(3)) ? monto : monto;",
        "return java.util.Objects.equals(monto, new Dinero(3)) ? monto : monto;"
    })
    void aceptaElSubconjuntoOrientadoAObjetos(String cuerpo) {
        assertThat(violaciones(cajeroCon(cuerpo))).isEmpty();
    }

    @Test
    void laIgualdadDeUnValueObjectPuedePreguntarPorElTipo() {
        assertThat(DominioDePrueba.con(raiz, dominioCon(cajeroCon("return monto;"))).violaciones("Dinero", regla)).isEmpty();
    }

    @Test
    void elEqualsDeUnConceptoNoTieneEsaExcepcion() {
        assertThat(codigos(violaciones("""
                /** Cobra. */
                public class Cajero {
                    public boolean equals(Object otro) {
                        return otro instanceof Cajero;
                    }
                }
                """))).containsExactly("BODY_SUBSET/INSTANCEOF");
    }

    // --- evasión más barata (E-012): reemplazar instanceof por una pregunta de tipo; Fase 8 ---

    /**
     * Enviarle un mensaje al rol y comparar el resultado no es una construcción de tipo: no es de {@code BODY_SUBSET}. La
     * pregunta de tipo con un mensaje (bandera o etiqueta) la rechaza {@code TYPE_DISPATCH} (tramo 8a, TypeDispatchTest).
     */
    @Test
    void laPreguntaDeTipoConUnMensajeNoEsDeBodySubsetLaVeTypeDispatch() {
        assertThat(violaciones(cajeroCon("return medio.pagar(monto).equals(monto) ? monto : monto;"))).isEmpty();
    }

    // --- E-059 (tramo 8a, D-139): preguntas de tipo sin construcción prohibida ---

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "try { return medio.pagar(monto); } catch (ClassCastException e) { return monto; }|CLASS_CAST_CATCH",
        "try { return medio.pagar(monto); } catch (java.lang.ClassCastException e) { return monto; }|CLASS_CAST_CATCH",
        "if (medio.toString().startsWith(\"Tarjeta\")) { return monto; } return medio.pagar(monto);|TEXT_OF_AN_OBJECT",
        "return medio.hashCode() == 7 ? monto : medio.pagar(monto);|TEXT_OF_AN_OBJECT",
        "if (Turno.MANANA.ordinal() == 0) { return monto; } return medio.pagar(monto);|ENUM_ORDINAL",
        "if (Turno.MANANA.name().equals(\"MANANA\")) { return monto; } return medio.pagar(monto);|ENUM_ORDINAL"
    })
    void lasPreguntasDeTipoSinConstruccionProhibidaQuedanFuera(String cuerpo, String subcodigo) {
        Map<String, String> clases = new java.util.HashMap<>(dominioCon(cajeroCon(cuerpo)));
        clases.put("Turno", "/** Una franja. */\npublic enum Turno {\n    MANANA, TARDE\n}\n");

        List<Violation> violaciones = DominioDePrueba.con(raiz, clases).violaciones("Cajero", regla);

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("BODY_SUBSET/" + subcodigo);
    }

    /** El texto de un value object o de un dato del JDK en una condición, y el toString fuera de una condición, pasan. */
    @ParameterizedTest
    @ValueSource(strings = {
        "if (monto.toString().isEmpty()) { return monto; } return medio.pagar(monto);",
        "String texto = medio.toString(); return medio.pagar(monto);",
        "if (String.valueOf(7).hashCode() == 7) { return monto; } return medio.pagar(monto);"
    })
    void elTextoDeUnValorOFueraDeUnaCondicionPasa(String cuerpo) {
        assertThat(violaciones(cajeroCon(cuerpo))).as(cuerpo).isEmpty();
    }

    // --- D-091: con el estado interno reasignable, asignar el de otro objeto es lo que queda fuera ---

    @ParameterizedTest
    @ValueSource(strings = {
        "otro.cobrado = monto; return monto;",
        "otro.veces++; return monto;",
        "otro.veces += 1; return monto;"
    })
    void asignarElCampoDeOtroObjetoQuedaFuera(String cuerpo) {
        List<Violation> violaciones = violaciones(cajeroConEstado(cuerpo));

        assertThat(codigos(violaciones)).containsExactly("BODY_SUBSET/FOREIGN_FIELD_ASSIGNMENT");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("de otro objeto", "defineMessage");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "this.cobrado = monto; return monto;",
        "cobrado = cobrado.sumar(monto); veces++; return monto;",
        "this.veces += otro.veces; return monto;"
    })
    void asignarElEstadoPropioNoQuedaFuera(String cuerpo) {
        assertThat(violaciones(cajeroConEstado(cuerpo))).isEmpty();
    }

    /** E-098 (revisión de la Fase 6, guion s60): con el estado reasignable, null tampoco entra en un campo propio. */
    @ParameterizedTest
    @ValueSource(strings = {
        "cobrado = null; return monto;",
        "this.cobrado = null; return monto;",
        "cobrado = (Dinero) null; return monto;",
        "cobrado = (null); return monto;",
        "cobrado = monto.equals(cobrado) ? null : monto; return monto;",
        "Dinero nada = null; cobrado = nada; return monto;"
    })
    void asignarNullAUnCampoPropioQuedaFuera(String cuerpo) {
        assertThat(codigos(violaciones(cajeroConEstado(cuerpo)))).contains("BODY_SUBSET/NULL_VALUE");
    }

    private static String cajeroConEstado(String cuerpo) {
        return """
                /** Cobra. */
                public class Cajero {
                    private Dinero cobrado = new Dinero(0);
                    private int veces = 0;

                    public Dinero cobrar(Cajero otro, Dinero monto) {
                        %s
                    }
                }
                """.formatted(cuerpo);
    }

    private static String cajeroCon(String cuerpo) {
        return """
                /** Cobra. */
                public class Cajero {
                    public Dinero cobrar(Medio medio, Dinero monto) {
                        %s
                    }
                }
                """.formatted(cuerpo);
    }

    private Map<String, String> dominioCon(String cajero) {
        return Map.of("Cajero", cajero, "Medio", MEDIO, "Tarjeta", TARJETA, "Dinero", DINERO.replace("public int hashCode",
                "public static Dinero cero() {\n        return new Dinero(0);\n    }\n\n    public int hashCode"),
                "Calculos", """
                        /** Calcula. */
                        public class Calculos {
                            public static final Dinero DOBLE = new Dinero(2);

                            public static Dinero doble(Dinero monto) {
                                return monto.sumar(monto);
                            }
                        }
                        """);
    }

    private List<Violation> violaciones(String cajero) {
        return DominioDePrueba.con(raiz, dominioCon(cajero)).violaciones("Cajero", regla);
    }
}
