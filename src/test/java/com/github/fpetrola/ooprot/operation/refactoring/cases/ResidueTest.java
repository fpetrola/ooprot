package com.github.fpetrola.ooprot.operation.refactoring.cases;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.BlockStmt;

/**
 * Fase 9b, paso 3: el residuo. Después de especializar, cualquier uso del código que no se pudo evaluar impide el
 * refactoring (falla cerrado): cada fila de la tabla de 9b.3 que se ve en un cuerpo deja su subcódigo con la expresión.
 * Un alias local del estado ({@code EstadoEnvio e = estado}) deja residuo: no se traslada mal.
 */
class ResidueTest {

    private static final JavaParser PARSER = new JavaParser(new ParserConfiguration()
            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));

    private static final OrdinalCases CASOS = new OrdinalCases("EstadoEnvio", "etapa",
            Map.of("ASIGNADO", 0L, "RETIRADO", 1L, "EN_CAMINO", 2L, "ENTREGADO", 3L), Map.of());

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "return siguiente.etapa == 1;                            | CODE_OF_ANOTHER_INSTANCE | siguiente.etapa",
        "return new EstadoEnvio(4);                              | CODE_WITHOUT_CASE        | new EstadoEnvio(4)",
        "return estado == otro;                                  | CASE_COMPARISON          | estado == otro",
        "return estado.equals(otro);                             | CASE_COMPARISON          | estado.equals(otro)",
        "return otro.equals(estado);                             | CASE_COMPARISON          | otro.equals(estado)",
        "return java.util.Objects.equals(estado, otro);          | CASE_COMPARISON          | java.util.Objects.equals(estado, otro)",
        "return estado.hashCode();                               | CASE_COMPARISON          | estado.hashCode()",
        "return vistos.contains(estado);                         | CASE_COMPARISON          | vistos.contains(estado)",
        "return \"estado: \" + estado;                           | TEXT_OF_THE_CODE         | \"estado: \" + estado",
        "return estado.toString();                               | TEXT_OF_THE_CODE         | estado.toString()",
        "return String.valueOf(estado);                          | TEXT_OF_THE_CODE         | String.valueOf(estado)",
        "return EstadoEnvio.desde(2);                            | STATIC_MEMBER            | EstadoEnvio.desde(2)",
        "return estado.avanzarA(otro);                           | CODE_OF_ANOTHER_INSTANCE | estado.avanzarA(otro)",
        "return 1 + switch (0) { default -> throw new IllegalStateException(); }; | CODE_OF_ANOTHER_INSTANCE | switch(0)"
    })
    void cadaUsoQueNoSePudoEvaluarDejaSuSubcodigoConLaExpresion(String sentencia, String subcodigo, String expresion) {
        Residue residuo = residuoDe(sentencia);

        assertThat(residuo.subcodes()).containsExactly(subcodigo);
        assertThat(residuo.items()).first().satisfies(item -> {
            assertThat(item.get("method")).isEqualTo("Envio.consultar");
            assertThat(item.get("case")).isEqualTo("ASIGNADO");
            assertThat(String.valueOf(item.get("expression"))).startsWith(expresion);
            assertThat(item.get("reason")).asString().isNotBlank();
        });
    }

    @Test
    void unEnvioDeUnMensajeDelRolNoEsResiduo() {
        assertThat(residuoDe("return estado.retirar();").isEmpty()).isTrue();
    }

    /**
     * Revisión de los pasos 1 a 7, lista blanca: pasar el caso como argumento solo vale si el método es del dominio y su
     * parámetro es del código; a un método del JDK (colecciones, {@code Objects.hash}, {@code List.of}) cambia su
     * igualdad o su hash.
     */
    @Test
    void pasarElCasoComoArgumentoSoloValeSiElMetodoDelDominioRecibeElCodigo() {
        BlockStmt cuerpo = PARSER.parseBlock("{ registrar(estado);\nvistos.add(estado);\nreturn java.util.Objects.hash(estado)"
                + " == java.util.List.of(estado).size() ? 1 : 0; }").getResult().orElseThrow();
        cuerpo.findAll(NameExpr.class, nombre -> nombre.getNameAsString().equals("estado"))
                .forEach(estado -> CaseMark.mark(estado, "ASIGNADO"));
        Residue residuo = new Residue();
        residuo.scan(cuerpo, CASOS, CodePositions.inSpecializedBody(CASOS, Set.of(), "estado", false,
                (llamada, posicion) -> llamada.toString().startsWith("registrar"), cuerpo), false, "Envio.consultar",
                "ASIGNADO");

        assertThat(residuo.subcodes()).containsExactly("CASE_COMPARISON");
        assertThat(residuo.items()).extracting(item -> item.get("expression")).map(String::valueOf)
                .containsExactlyInAnyOrder("vistos.add(estado)", "java.util.Objects.hash(estado)",
                        "java.util.List.of(estado)");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "return hashCode() % 2 == 0;                          | CASE_COMPARISON",
        "return equals(EstadoEnvio.ASIGNADO);                 | CASE_COMPARISON",
        "return toString().isEmpty();                         | TEXT_OF_THE_CODE",
        "return java.util.stream.Stream.of(this).anyMatch(this::equals); | CASE_COMPARISON",
        "return java.util.Objects.hash(this) % 2 == 0;        | CASE_COMPARISON",
        "Object yo = this; return yo != null;                | CASE_COMPARISON"})
    void dentroDelCodigoDeTipoLaIgualdadElHashYElTextoDelPropioCasoSonResiduo(String sentencias, String subcodigo) {
        BlockStmt cuerpo = new CaseSpecializer(CASOS.insideType("RETIRADO", Set.of()))
                .specialize(PARSER.parseBlock("{\n" + sentencias + "\n}").getResult().orElseThrow());
        Residue residuo = new Residue();
        residuo.scan(cuerpo, CASOS, Set.of(), true, "EstadoEnvio.par", "RETIRADO");

        assertThat(residuo.subcodes()).contains(subcodigo);
    }

    @Test
    void elCasoQueSeDevuelveSeAsignaAlEstadoOSeDeclaraConElCodigoNoEsResiduo() {
        BlockStmt cuerpo = new CaseSpecializer(CASOS.inOwner("RETIRADO", "estado", Set.of())).specialize(PARSER.parseBlock(
                "{ EstadoEnvio previo = estado;\nestado = etapaSiguiente ? EstadoEnvio.EN_CAMINO : estado;\nreturn previo; }")
                .getResult().orElseThrow());
        Residue residuo = new Residue();
        residuo.scan(cuerpo, CASOS, CodePositions.inSpecializedBody(CASOS, Set.of(), "estado", true,
                (llamada, posicion) -> false, cuerpo), false, "Envio.avanzar", "RETIRADO");

        assertThat(residuo.isEmpty()).as(residuo.items().toString()).isTrue();
    }

    @Test
    void unaPruebaQueQuedoSinPodarEsResiduo() {
        Residue residuo = new Residue();
        BlockStmt cuerpo = PARSER.parseBlock("{ if (true) { hacer(); } }").getResult().orElseThrow();
        residuo.scan(cuerpo, CASOS, Set.of(), false, "Envio.consultar", "ASIGNADO");

        assertThat(residuo.subcodes()).containsExactly("UNFOLDABLE_TEST");
    }

    /**
     * Revisión de los pasos 1 a 7 (caso {@code finally_}): la poda no razona sobre {@code try}; un {@code return} dentro
     * del bloque con un {@code finally} dejaba código inalcanzable y el rechazo era de javac. Ahora es una precondición.
     */
    @Test
    void unTryQuedaComoPruebaQueNoSePudoPodar() {
        Residue residuo = new Residue();
        BlockStmt cuerpo = PARSER.parseBlock("{ try { return a; } finally { b.avisar(); }\nreturn c; }").getResult()
                .orElseThrow();
        residuo.scan(cuerpo, CASOS, Set.of(), false, "Envio.consultar", "ASIGNADO");

        assertThat(residuo.subcodes()).containsExactly("UNFOLDABLE_TEST");
    }

    @Test
    void dentroDelCodigoDeTipoElCodigoSueltoEsResiduo() {
        Residue residuo = new Residue();
        BlockStmt cuerpo = PARSER.parseBlock("{ return etapa; }").getResult().orElseThrow();
        residuo.scan(cuerpo, CASOS, Set.of(), true, "EstadoEnvio.codigo", "ASIGNADO");

        assertThat(residuo.subcodes()).containsExactly("CODE_OF_ANOTHER_INSTANCE");
    }

    @Test
    void unAliasLocalDelEstadoDejaResiduoYNoSeTrasladaMal() {
        MethodDeclaration metodo = PARSER.parseBodyDeclaration("""
                public boolean yaSalio() {
                    EstadoEnvio e = estado;
                    if (e == EstadoEnvio.EN_CAMINO) {
                        return true;
                    }
                    return false;
                }
                """).getResult().orElseThrow().asMethodDeclaration();
        BlockStmt especializado = new CaseSpecializer(CASOS.inOwner("ASIGNADO", "estado", Set.of("e")))
                .specialize(metodo.getBody().orElseThrow());

        Residue residuo = new Residue();
        residuo.scan(especializado, CASOS, Set.of(), false, "Envio.yaSalio", "ASIGNADO");

        assertThat(residuo.subcodes()).containsExactly("CASE_COMPARISON");
        assertThat(residuo.items()).first().extracting(item -> item.get("expression")).asString().contains("e ==");
    }

    @Test
    void lasPruebasSobreElCampoDeEstadoSePlieganEnElDueno() {
        MethodDeclaration metodo = PARSER.parseBodyDeclaration("""
                public boolean yaSalio() {
                    return estado == EstadoEnvio.EN_CAMINO || estado.equals(EstadoEnvio.ENTREGADO);
                }
                """).getResult().orElseThrow().asMethodDeclaration();

        for (Map.Entry<String, String> caso : Map.of("ASIGNADO", "false", "EN_CAMINO", "true", "ENTREGADO", "true")
                .entrySet()) {
            BlockStmt especializado = new CaseSpecializer(CASOS.inOwner(caso.getKey(), "estado", Set.of()))
                    .specialize(metodo.getBody().orElseThrow());
            assertThat(especializado.toString()).as(caso.getKey()).contains("return " + caso.getValue() + ";");
        }
    }

    /**
     * 9b.3, primera fuente: un {@code new Tipo(expr)} que se pliega a un código con constante pasa a ser el objeto de ese
     * caso; si se pliega a un código sin constante (después del último), es {@code CODE_WITHOUT_CASE}. El reconocedor
     * todavía no admite ese {@code new} dentro del código de tipo (variante T12, paso 9): se prueba sobre el oráculo.
     */
    @Test
    void laConstruccionDelCodigoSiguientePasaAlObjetoDelCasoYElUltimoNoTieneCaso() {
        BlockStmt siguiente = PARSER.parseBlock("{ return new EstadoEnvio(etapa + 1); }").getResult().orElseThrow();

        BlockStmt retirado = new CaseSpecializer(CASOS.insideType("ASIGNADO", Set.of())).specialize(siguiente);
        Residue enElMedio = new Residue();
        enElMedio.scan(retirado, CASOS, Set.of(), true, "EstadoEnvio.siguiente", "ASIGNADO");
        OrdinalCases.materialize(retirado, "ASIGNADO", constante -> StateNamesDePrueba.de(constante));
        BlockStmt despuesDelUltimo = new CaseSpecializer(CASOS.insideType("ENTREGADO", Set.of())).specialize(siguiente);
        Residue alFinal = new Residue();
        alFinal.scan(despuesDelUltimo, CASOS, Set.of(), true, "EstadoEnvio.siguiente", "ENTREGADO");

        assertThat(enElMedio.isEmpty()).isTrue();
        assertThat(retirado.toString()).contains("return new Retirado();");
        assertThat(alFinal.subcodes()).containsExactly("CODE_WITHOUT_CASE");
        assertThat(alFinal.items()).first().extracting(item -> item.get("expression")).isEqualTo("new EstadoEnvio(4)");
    }

    @Test
    void elReceptorPropioSeMaterializaComoThis() {
        BlockStmt mismo = new CaseSpecializer(CASOS.insideType("RETIRADO", Set.of()))
                .specialize(PARSER.parseBlock("{ return etapa == 1 ? this : RETIRADO; }").getResult().orElseThrow());
        OrdinalCases.materialize(mismo, "RETIRADO", StateNamesDePrueba::de);

        assertThat(mismo.toString()).contains("return this;");
    }

    /** {@code EN_CAMINO} da {@code EnCamino}. */
    private static final class StateNamesDePrueba {
        static String de(String constante) {
            StringBuilder nombre = new StringBuilder();
            for (String palabra : constante.split("_")) {
                nombre.append(palabra.charAt(0)).append(palabra.substring(1).toLowerCase(java.util.Locale.ROOT));
            }
            return nombre.toString();
        }
    }

    @Test
    void elResiduoJuntaTodosLosImpedimentosComoRechazosPorSubcodigo() {
        Residue residuo = residuoDe("return estado.equals(otro) && \"x\".equals(\"\" + estado);");

        assertThat(residuo.subcodes()).containsExactlyInAnyOrder("CASE_COMPARISON", "TEXT_OF_THE_CODE");
        assertThat(residuo.asRejections(subcodigo -> "Hacer otra cosa.")).hasSize(2)
                .allSatisfy(rechazo -> assertThat(rechazo.toString()).startsWith("PRECONDITION_FAILED/"));
    }

    /** El cuerpo de un método del dueño con {@code estado} ya sustituido por el caso {@code ASIGNADO}. */
    private static Residue residuoDe(String sentencia) {
        BlockStmt cuerpo = PARSER.parseBlock("{\n" + sentencia + "\n}").getResult().orElseThrow();
        List<NameExpr> estados = cuerpo.findAll(NameExpr.class, nombre -> nombre.getNameAsString().equals("estado"));
        estados.forEach(estado -> CaseMark.mark(estado, "ASIGNADO"));
        Residue residuo = new Residue();
        residuo.scan(cuerpo, CASOS, Set.of("retirar"), false, "Envio.consultar", "ASIGNADO");
        return residuo;
    }
}
