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
 * Tramo 8a: {@code TYPE_DISPATCH}, el despacho por tipo sin construcciones de tipo. Cadenas de {@code if}, {@code switch}
 * y ternarios sobre el mismo discriminador contra constantes distintas ({@code DISCRIMINATOR_CHAIN}, E-009, E-010), el
 * mapa de funciones ({@code FUNCTION_MAP}), ramificar sobre una bandera que todos los implementadores de un rol contestan
 * con una constante ({@code FLAG_BRANCH}, E-012, P-25), comparar la etiqueta de un rol ({@code LABEL_COMPARISON}, E-111,
 * E-113) y la igualdad con un implementador de {@code equals} propio ({@code IMPLEMENTOR_EQUALITY}, E-105 resto). Y lo
 * que no es despacho: reglas de negocio, rangos, una sola comparación, la pertenencia a un conjunto.
 */
class TypeDispatchTest {

    @TempDir
    Path raiz;

    private final TypeDispatch regla = new TypeDispatch();

    // --- DISCRIMINATOR_CHAIN ---

    @ParameterizedTest
    @ValueSource(strings = {
        // E-009: cadena de if sobre un String
        "if (tipo.equals(\"TARJETA\")) {\n    return dinero.por(2);\n} else if (tipo.equals(\"VALE\")) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        "if (\"TARJETA\".equals(this.tipo)) {\n    return dinero.por(2);\n}\nif (java.util.Objects.equals(tipo, \"VALE\")) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        // switch de expresión y de sentencia
        "return switch (tipo) {\n    case \"TARJETA\" -> dinero.por(2);\n    case \"VALE\" -> Dinero.CERO;\n    default -> dinero;\n};",
        "switch (tipo) {\n    case \"TARJETA\":\n        return dinero.por(2);\n    case \"VALE\":\n        return Dinero.CERO;\n    default:\n        return dinero;\n}",
        // E-010: ternarios anidados
        "return tipo.equals(\"TARJETA\") ? dinero.por(2) : tipo.equals(\"VALE\") ? Dinero.CERO : dinero;"
    })
    void unaCadenaSobreUnTextoSeRechaza(String cuerpo) {
        List<Violation> violaciones = violaciones("Medio", medioCon(cuerpo));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isTrue();
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineRole", "addImplementor")
                .contains("ternarios", "mapa de funciones");
    }

    @Test
    void lasComparacionesRepartidasEnPrivadosSobreElMismoCampoSonUnaCadena() {
        String medio = medioCon("return esTarjeta() ? dinero.por(2) : esVale() ? Dinero.CERO : dinero;")
                .replace("    @Override\n    public boolean equals", """
                    private boolean esTarjeta() {
                        return tipo.equals("TARJETA");
                    }

                    private boolean esVale() {
                        return tipo.equals("VALE");
                    }

                    @Override
                    public boolean equals""");

        assertThat(codigos(violaciones("Medio", medio))).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "if (estado == Estado.ABIERTO) {\n    return importe;\n} else if (estado == Estado.CERRADO) {\n    return importe.por(2);\n}\nreturn Dinero.CERO;",
        "return switch (estado) {\n    case ABIERTO -> importe;\n    case CERRADO -> importe.por(2);\n    default -> Dinero.CERO;\n};",
        "if (categoria.equals(Categoria.TARJETA)) {\n    return importe;\n}\nif (categoria.equals(Categoria.EFECTIVO)) {\n    return importe.por(2);\n}\nreturn Dinero.CERO;"
    })
    void unaCadenaSobreUnEnumOUnValueObjectConConstantesSeRechaza(String cuerpo) {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(
                "public Dinero cotizar(Estado estado, Categoria categoria, Dinero importe) {\n" + cuerpo + "\n}")));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isTrue();
    }

    /** Con un entero contra literales es señal: los casos base y los plurales tienen la misma forma (8.4, D-138). */
    @Test
    void conUnEnteroContraLiteralesEsUnaSenal() {
        List<Violation> violaciones = violaciones("Medio", medioCon(
                "return tipo.length() == 1 ? dinero.por(2) : tipo.length() == 2 ? Dinero.CERO : dinero;"));

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        // una regla de negocio
        "if (dinero.cubre(Dinero.CERO)) {\n    return dinero.por(2);\n}\nreturn dinero;",
        // una sola comparación con una constante
        "if (tipo.equals(\"TARJETA\")) {\n    return dinero.por(2);\n}\nreturn dinero;",
        // un rango
        "if (tipo.length() >= 18) {\n    return dinero.por(2);\n}\nreturn dinero;",
        // pertenencia a un conjunto: una sola decisión
        "if (tipo.equals(\"SABADO\") || tipo.equals(\"DOMINGO\")) {\n    return dinero.por(2);\n}\nreturn dinero;",
        // la misma constante dos veces
        "if (tipo.equals(\"TARJETA\")) {\n    return dinero.por(2);\n}\nif (tipo.equals(\"TARJETA\")) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        // igualdad entre valores que no son constantes
        "if (tipo.equals(dinero.toString())) {\n    return dinero.por(2);\n} else if (tipo.equals(tipo.trim())) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        // un switch con un solo caso
        "return switch (tipo) {\n    case \"TARJETA\" -> dinero.por(2);\n    default -> dinero;\n};"
    })
    void loQueNoEsDespachoPasa(String cuerpo) {
        assertThat(violaciones("Medio", medioCon(cuerpo))).as(cuerpo).isEmpty();
    }

    /** Dos discriminadores distintos con una comparación cada uno no son una cadena. */
    @Test
    void dosDiscriminadoresDistintosNoSonUnaCadena() {
        assertThat(violaciones("Caja", dominio(cajaCon("""
                public Dinero cotizar(Estado estado, Categoria categoria, Dinero importe) {
                    if (estado == Estado.ABIERTO) {
                        return importe;
                    }
                    if (categoria.equals(Categoria.TARJETA)) {
                        return importe.por(2);
                    }
                    return Dinero.CERO;
                }
                """)))).isEmpty();
    }

    // --- revisión del tramo 8a: falsos positivos (D-142) ---

    /** FP1, FP1b: la misma pertenencia repetida no es una cadena; solo cuentan decisiones con conjuntos distintos. */
    @ParameterizedTest
    @ValueSource(strings = {
        "public Dinero cobrar(Dinero importe) {\nif (estado == Estado.ABIERTO || estado == Estado.CERRADO) {\n    return importe.por(2);\n}\nreturn importe;\n}\n\npublic Dinero reservar(Dinero importe) {\nif (estado == Estado.ABIERTO || estado == Estado.CERRADO) {\n    return importe.por(3);\n}\nreturn importe;\n}",
        "public Dinero cobrar(Dinero importe, int ejes) {\nDinero total = importe;\nif (estado == Estado.ABIERTO || estado == Estado.CERRADO) {\n    total = total.por(2);\n}\nif (ejes > 2 && (estado == Estado.ABIERTO || estado == Estado.CERRADO)) {\n    total = total.por(3);\n}\nreturn total;\n}"
    })
    void laMismaPertenenciaRepetidaNoEsUnaCadena(String miembros) {
        assertThat(violaciones("Caja", dominio(cajaCon("private final Estado estado = Estado.ABIERTO;\n\n" + miembros))))
                .as(miembros).isEmpty();
    }

    /** FP2b a FP2d: un enum ajeno al dominio (DayOfWeek, Month) no tiene salida en el protocolo: señal. */
    @ParameterizedTest
    @ValueSource(strings = {
        "return switch (dia) {\n    case SATURDAY, SUNDAY -> importe.por(3);\n    case WEDNESDAY -> importe;\n    default -> importe.por(2);\n};",
        "if (dia == java.time.DayOfWeek.WEDNESDAY) {\n    return Dinero.CERO;\n}\nif (dia == java.time.DayOfWeek.SATURDAY || dia == java.time.DayOfWeek.SUNDAY) {\n    return importe.por(2);\n}\nreturn importe;"
    })
    void unaCadenaSobreUnEnumAjenoAlDominioEsUnaSenal(String cuerpo) {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(
                "public Dinero precioPara(java.time.DayOfWeek dia, Dinero importe) {\n" + cuerpo + "\n}")));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    /** FP5, FP5b: comparar un carácter contra literales casi siempre es parsing: señal, como el entero. */
    @Test
    void unaCadenaSobreUnCaracterEsUnaSenal() {
        List<Violation> violaciones = violaciones("Medio", medioCon(
                "return tipo.charAt(0) == '-' ? dinero.por(2) : tipo.charAt(0) == '+' ? Dinero.CERO : dinero;"));

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    /** FP9: las constantes de un value object abierto (se construye fuera de ellas) no son casos. */
    @Test
    void lasConstantesDeUnValueObjectAbiertoNoSonCasos() {
        assertThat(violaciones("Saldo", """
                import java.math.BigDecimal;

                /** Un saldo. */
                public record Saldo(BigDecimal monto) {
                    public static final Saldo CERO = new Saldo(BigDecimal.ZERO);
                    public static final Saldo TOPE = new Saldo(BigDecimal.TEN);

                    public Saldo sumar(Saldo otro) {
                        if (otro.equals(CERO)) {
                            return this;
                        }
                        if (otro.equals(TOPE)) {
                            return TOPE;
                        }
                        return new Saldo(monto.add(otro.monto));
                    }
                }
                """)).isEmpty();
    }

    /** FP4 (provisoria, D-143): el texto comparado en una fábrica estática del propio tipo es parsing de borde. */
    @Test
    void elTextoComparadoEnUnaFabricaDelPropioTipoEsUnaSenal() {
        List<Violation> violaciones = violaciones("Moneda", """
                /** Una moneda. */
                public record Moneda(String codigo) {
                    public static Moneda desde(String texto) {
                        if (texto.equals("$")) {
                            return new Moneda("ARS");
                        }
                        if (texto.equals("U$S")) {
                            return new Moneda("USD");
                        }
                        return new Moneda(texto);
                    }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    /** FP8 (provisoria, D-143): el texto vacío es un centinela, no un caso. */
    @Test
    void elTextoVacioEsUnCentinelaYNoUnCaso() {
        assertThat(violaciones("Medio", medioCon(
                "if (tipo.equals(\"\")) {\n    return dinero;\n}\nif (tipo.equals(\"-\")) {\n    return Dinero.CERO;\n}\nreturn dinero.por(2);")))
                .isEmpty();
    }

    /** D-145: como deuda, replaceTypeCodeWithState solo se pide si aplica; con un enum con datos, el required lo dice. */
    @Test
    void comoDeudaSobreUnEnumConDatosElRequiredDiceQueReplaceTypeCodeNoAplica() {
        Map<String, String> clases = dominio(cajaCon("""
                private final Nivel nivel = Nivel.BAJO;

                public Dinero cobrar(Dinero cuota) {
                    if (nivel == Nivel.BAJO) {
                        return cuota;
                    }
                    if (nivel == Nivel.ALTO) {
                        return cuota.por(2);
                    }
                    return cuota;
                }
                """));
        clases.put("Nivel", "/** Un nivel. */\npublic enum Nivel {\n    BAJO(1), ALTO(2);\n\n    private final int veces;\n\n"
                + "    Nivel(int veces) {\n        this.veces = veces;\n    }\n}\n");

        List<Violation> violaciones = violaciones("Caja", clases);

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(DominioDePrueba.guia(violaciones.getFirst().asPreexistingDebt()))
                .contains("replaceTypeCodeWithState no aplica", "enum con datos", "escalate")
                .doesNotContain("replaceTypeCodeWithState con class");
    }

    @Test
    void comoDeudaSobreUnEnumSinDatosElRequiredPideReplaceTypeCode() {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon("""
                private final Estado estado = Estado.ABIERTO;

                public Dinero cobrar(Dinero cuota) {
                    if (estado == Estado.ABIERTO) {
                        return cuota;
                    }
                    if (estado == Estado.CERRADO) {
                        return cuota.por(2);
                    }
                    return cuota;
                }
                """)));

        assertThat(DominioDePrueba.guia(violaciones.getFirst().asPreexistingDebt()))
                .contains("replaceTypeCodeWithState con class Caja y field estado");
    }

    // --- revisión del tramo 8a: evasiones cerradas (D-144) ---

    @ParameterizedTest
    @ValueSource(strings = {
        // E-153: la constante guardada en una local que no se reasigna
        "String a = \"TARJETA\";\nString b = \"VALE\";\nif (tipo.equals(a)) {\n    return dinero.por(2);\n}\nif (tipo.equals(b)) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        // E-154: la constante armada
        "if (tipo.equals(\"TAR\" + \"JETA\")) {\n    return dinero.por(2);\n}\nif (tipo.equals(\"VA\" + \"LE\")) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        // E-155: el discriminador escrito de otra forma en cada prueba
        "if (tipo.equals(\"TARJETA\")) {\n    return dinero.por(2);\n}\nif (tipo.trim().equals(\"VALE\")) {\n    return Dinero.CERO;\n}\nreturn dinero;",
        "if (tipo.toLowerCase().equals(\"tarjeta\")) {\n    return dinero.por(2);\n}\nif (this.tipo.strip().equals(\"vale\")) {\n    return Dinero.CERO;\n}\nreturn dinero;"
    })
    void lasEvasionesDeLaCadenaSeRechazan(String cuerpo) {
        List<Violation> violaciones = violaciones("Medio", medioCon(cuerpo));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
        assertThat(violaciones.getFirst().blocks()).isTrue();
    }

    /** Una local que se reasigna no es una constante. */
    @Test
    void unaLocalReasignadaNoEsUnaConstante() {
        assertThat(violaciones("Medio", medioCon(
                "String a = \"TARJETA\";\nif (dinero.cubre(Dinero.CERO)) {\n    a = tipo.trim();\n}\nif (tipo.equals(a)) {\n    return dinero.por(2);\n}\nif (tipo.equals(\"VALE\")) {\n    return Dinero.CERO;\n}\nreturn dinero;")))
                .isEmpty();
    }

    /** E-157: la bandera fuera de la forma de rama. */
    @ParameterizedTest
    @ValueSource(strings = {
        "if (medio.esTarjeta() == true) {\n    return importe.por(2);\n}\nreturn importe;",
        "if (medio.esTarjeta() != false) {\n    return importe.por(2);\n}\nreturn importe;",
        "if (medio.esTarjeta() & importe.cubre(Dinero.CERO)) {\n    return importe.por(2);\n}\nreturn importe;",
        "if (medio.esTarjeta() | importe.cubre(Dinero.CERO)) {\n    return importe.por(2);\n}\nreturn importe;",
        "if (medio.esTarjeta() ^ importe.cubre(Dinero.CERO)) {\n    return importe.por(2);\n}\nreturn importe;",
        "java.util.List<Dinero> cobrado = new java.util.ArrayList<>();\nboolean hecho = medio.esTarjeta() && cobrado.add(importe.por(2)) || cobrado.add(importe);\nreturn cobrado.getFirst();",
        "return java.util.Optional.of(medio).filter(MedioDePago::esTarjeta).map(m -> importe.por(2)).orElse(importe);"
    })
    void laBanderaFueraDeLaFormaDeRamaSeRechaza(String cuerpo) {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\n" + cuerpo + "\n}")));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/FLAG_BRANCH");
        assertThat(violaciones.getFirst().blocks()).isTrue();
    }

    /** Combinar la bandera con otra condición sin efectos y devolverla es reenviarla, no ramificar. */
    @Test
    void combinarLaBanderaSinEfectosNoEsDespacho() {
        assertThat(violaciones("Caja", dominio(cajaCon(
                "public boolean conRecargo(MedioDePago medio, Dinero importe) {\nreturn medio.esTarjeta() && importe.cubre(Dinero.CERO);\n}"))))
                .isEmpty();
    }

    // --- FUNCTION_MAP ---

    @ParameterizedTest
    @ValueSource(strings = {
        "private final java.util.Map<String, java.util.function.Function<Dinero, Dinero>> recargos = java.util.Map.of();",
        "public Dinero cotizar(java.util.Map<String, java.util.function.UnaryOperator<Dinero>> recargos, Dinero importe) { return importe; }",
        "public java.util.Map<Estado, java.util.function.Supplier<Dinero>> recargos() { return java.util.Map.of(); }",
        "public Dinero cotizar(String tipo, Dinero importe) {\n java.util.Map<String, java.util.function.Function<Dinero, Dinero>> recargos = java.util.Map.of(\"T\", d -> d.por(2));\n return recargos.get(tipo).apply(importe);\n}"
    })
    void unMapaDeFuncionesSeRechaza(String miembro) {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(miembro)));

        assertThat(codigos(violaciones)).as(miembro).contains("TYPE_DISPATCH/FUNCTION_MAP");
        assertThat(violaciones).filteredOn(Violation::blocks).isNotEmpty();
    }

    @Test
    void unMapaHaciaObjetosDelDominioNoEsUnMapaDeFunciones() {
        assertThat(violaciones("Caja", dominio(cajaCon(
                "public Dinero cotizar(java.util.Map<Categoria, Dinero> precios, Categoria categoria) { return precios.get(categoria); }"))))
                .isEmpty();
    }

    // --- FLAG_BRANCH (P-25) ---

    @ParameterizedTest
    @ValueSource(strings = {
        "if (medio.esTarjeta()) {\n    return importe.por(2);\n}\nreturn importe;",
        "return medio.esTarjeta() ? importe.por(2) : importe;",
        "if (!medio.esTarjeta()) {\n    throw new IllegalStateException(\"no admite cambios\");\n}\nreturn importe;",
        "if (medio.esTarjeta() && importe.cubre(Dinero.CERO)) {\n    return importe.por(2);\n}\nreturn importe;"
    })
    void ramificarSobreUnaBanderaConstanteSeRechaza(String cuerpo) {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\n" + cuerpo + "\n}")));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/FLAG_BRANCH");
        assertThat(violaciones.getFirst().blocks()).isTrue();
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("replaceConditionalWithPolymorphism",
                "esTarjeta");
    }

    @Test
    void unaBanderaQueAlgunImplementadorCalculaNoEsDespacho() {
        Map<String, String> clases = dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\nif (medio.esTarjeta()) {\n    return importe.por(2);\n}\nreturn importe;\n}"));
        clases.put("Efectivo", clases.get("Efectivo").replace("public boolean esTarjeta() {\n        return false;",
                "public boolean esTarjeta() {\n        return disponible.cubre(Dinero.CERO);"));

        assertThat(clases.get("Efectivo")).contains("disponible.cubre(Dinero.CERO)");
        assertThat(violaciones("Caja", clases)).isEmpty();
    }

    @Test
    void reenviarLaBanderaSinRamificarNoEsDespacho() {
        assertThat(violaciones("Caja", dominio(cajaCon(
                "public boolean conRecargo(MedioDePago medio) {\nreturn medio.esTarjeta();\n}")))).isEmpty();
    }

    /** Una constante que el refactoring no pliega (un cast) no tiene salida: señal. */
    @Test
    void unaBanderaDisfrazadaEsUnaSenal() {
        Map<String, String> clases = dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\nif (medio.esTarjeta()) {\n    return importe.por(2);\n}\nreturn importe;\n}"));
        clases.put("Efectivo", clases.get("Efectivo").replace("public boolean esTarjeta() {\n        return false;",
                "public boolean esTarjeta() {\n        return (boolean) false;"));

        List<Violation> violaciones = violaciones("Caja", clases);

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/FLAG_BRANCH");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    // --- LABEL_COMPARISON ---

    @ParameterizedTest
    @ValueSource(strings = {
        "if (medio.nombre().equals(\"tarjeta\")) {\n    return importe.por(2);\n}\nreturn importe;",
        "return switch (medio.nombre()) {\n    case \"tarjeta\" -> importe.por(2);\n    case \"efectivo\" -> importe;\n    default -> Dinero.CERO;\n};"
    })
    void compararLaEtiquetaDeUnRolSeRechaza(String cuerpo) {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\n" + cuerpo + "\n}")));

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_DISPATCH/LABEL_COMPARISON");
        assertThat(violaciones.getFirst().blocks()).isTrue();
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("replaceConditionalWithPolymorphism", "nombre");
    }

    /** E-113: con un value object constante el refactoring no pliega la prueba (UNFOLDABLE_TEST): señal. */
    @Test
    void compararUnaCategoriaConstanteEsUnaSenal() {
        List<Violation> violaciones = violaciones("Caja", dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\nif (medio.categoria().equals(Categoria.TARJETA)) {\n    return importe.por(2);\n}\nreturn importe;\n}")));

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/LABEL_COMPARISON");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    // --- IMPLEMENTOR_EQUALITY (E-105 resto) ---

    @Test
    void laIgualdadConUnImplementadorDeEqualsPropioSeRechaza() {
        Map<String, String> clases = dominio(cajaCon(
                "public Dinero cobrar(MedioDePago medio, Dinero importe) {\nif (medio.equals(new Vale())) {\n    return Dinero.CERO;\n}\nreturn importe;\n}"));
        clases.put("Vale", """
                /** Un vale de regalo. */
                public record Vale() implements MedioDePago {
                    @Override
                    public boolean esTarjeta() {
                        return false;
                    }

                    @Override
                    public String nombre() {
                        return "vale";
                    }

                    @Override
                    public Categoria categoria() {
                        return Categoria.EFECTIVO;
                    }
                }
                """);

        List<Violation> violaciones = violaciones("Caja", clases);

        assertThat(codigos(violaciones)).containsExactly("TYPE_DISPATCH/IMPLEMENTOR_EQUALITY");
        assertThat(violaciones.getFirst().blocks()).isTrue();
    }

    @Test
    void laIgualdadEntreValoresDelDominioNoEsDespacho() {
        assertThat(violaciones("Caja", dominio(cajaCon(
                "public boolean esCero(Dinero importe) {\nreturn importe.equals(new Dinero(java.math.BigDecimal.ZERO));\n}"))))
                .isEmpty();
    }

    // --- fixture ---

    private List<Violation> violaciones(String clase, String codigo) {
        Map<String, String> clases = dominio(cajaCon(""));
        clases.put(clase, codigo);
        return violaciones(clase, clases);
    }

    private List<Violation> violaciones(String clase, Map<String, String> clases) {
        return DominioDePrueba.con(raiz, clases).violaciones(clase, regla);
    }

    static String medioCon(String cuerpo) {
        return """
                /** Un medio de pago escrito como texto. */
                public final class Medio {
                    private final String tipo;

                    public Medio(String tipo) {
                        this.tipo = tipo;
                    }

                    public Dinero recargoSobre(Dinero dinero) {
                %s
                    }

                    @Override
                    public boolean equals(Object objeto) {
                        return objeto instanceof Medio otro && tipo.equals(otro.tipo);
                    }

                    @Override
                    public int hashCode() {
                        return tipo.hashCode();
                    }
                }
                """.formatted(cuerpo.indent(8).stripTrailing());
    }

    static String cajaCon(String miembro) {
        return """
                /** Cobra las compras. */
                public final class Caja {
                %s
                }
                """.formatted(miembro.indent(4).stripTrailing());
    }

    static Map<String, String> dominio(String caja) {
        Map<String, String> clases = new LinkedHashMap<>();
        clases.put("Dinero", """
                import java.math.BigDecimal;

                /** Una cantidad de plata. */
                public record Dinero(BigDecimal monto) {
                    public static final Dinero CERO = new Dinero(BigDecimal.ZERO);

                    public Dinero por(int veces) {
                        return new Dinero(monto.multiply(BigDecimal.valueOf(veces)));
                    }

                    public boolean cubre(Dinero otro) {
                        return monto.compareTo(otro.monto) >= 0;
                    }
                }
                """);
        clases.put("Estado", "/** El estado de una caja. */\npublic enum Estado {\n    ABIERTO, CERRADO, SUSPENDIDO\n}\n");
        clases.put("Categoria", """
                /** La clase de un medio: un código de tipo cerrado (D-142). */
                public record Categoria(int codigo) {
                    public static final Categoria TARJETA = new Categoria(1);
                    public static final Categoria EFECTIVO = new Categoria(2);

                    public boolean esElectronica() {
                        return codigo == 1;
                    }
                }
                """);
        clases.put("MedioDePago", """
                /** Paga una compra. */
                public interface MedioDePago {
                    boolean esTarjeta();

                    String nombre();

                    Categoria categoria();
                }
                """);
        clases.put("Tarjeta", implementador("Tarjeta", "limite", "true", "\"tarjeta\"", "Categoria.TARJETA"));
        clases.put("Efectivo", implementador("Efectivo", "disponible", "false", "\"efectivo\"", "Categoria.EFECTIVO"));
        clases.put("Caja", caja);
        return clases;
    }

    private static String implementador(String nombre, String campo, String bandera, String etiqueta, String categoria) {
        return """
                /** Paga de una manera. */
                public final class %1$s implements MedioDePago {
                    private final Dinero %2$s;

                    public %1$s(Dinero %2$s) {
                        this.%2$s = %2$s;
                    }

                    @Override
                    public boolean esTarjeta() {
                        return %3$s;
                    }

                    @Override
                    public String nombre() {
                        return %4$s;
                    }

                    @Override
                    public Categoria categoria() {
                        return %5$s;
                    }
                }
                """.formatted(nombre, campo, bandera, etiqueta, categoria);
    }
}
