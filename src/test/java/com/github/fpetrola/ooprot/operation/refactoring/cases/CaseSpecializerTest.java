package com.github.fpetrola.ooprot.operation.refactoring.cases;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.printer.DefaultPrettyPrinter;

/**
 * Fase 9b, paso 2: el especializador sobre fragmentos, sin pipeline. Un oráculo de prueba dice cuánto vale el código
 * ({@code etapa}) en el caso y qué objeto es {@code new Estado(k)}; el especializador sustituye, pliega y poda. Cada
 * resultado se compara con el texto impreso canónico.
 */
class CaseSpecializerTest {

    private static final JavaParser PARSER = new JavaParser(new ParserConfiguration()
            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));

    @ParameterizedTest
    @CsvSource({"0, a", "1, b", "2, c", "3, c"})
    void unaCadenaDeIfYElseIfQuedaEnLaRamaDelCaso(int etapa, String rama) {
        assertThat(especializar(etapa, """
                if (etapa == 0) {
                    return "a";
                } else if (etapa == 1) {
                    return "b";
                } else {
                    return "c";
                }
                """)).isEqualTo(cuerpo("return \"" + rama + "\";"));
    }

    @Test
    void unaGuardaConDistintoSePliegaConLaAritmeticaDelCodigo() {
        String guarda = """
                if (siguiente != etapa + 1) {
                    throw new IllegalStateException("Transición de estado inválida");
                }
                return siguiente;
                """;

        assertThat(especializar(0, guarda.replace("siguiente", "1"))).isEqualTo(cuerpo("return 1;"));
        assertThat(especializar(2, guarda.replace("siguiente", "1")))
                .isEqualTo(cuerpo("throw new IllegalStateException(\"Transición de estado inválida\");"));
    }

    @Test
    void laNegacionYLasInvariantesSePliegan() {
        assertThat(especializar(2, "if (!(etapa >= 0) || etapa > 3) { throw new IllegalArgumentException(); }\nhacer();"))
                .isEqualTo(cuerpo("hacer();"));
    }

    @ParameterizedTest
    @CsvSource({"0, true", "1, false", "3, true"})
    void elOLogicoDeDosCasos(int etapa, String resultado) {
        assertThat(especializar(etapa, "return etapa == 0 || etapa == 3;")).isEqualTo(cuerpo("return " + resultado + ";"));
    }

    @Test
    void elOLogicoConUnLadoDesconocidoSeQuedaConEseLado() {
        assertThat(especializar(1, "return etapa == 0 || listo;")).isEqualTo(cuerpo("return listo;"));
        assertThat(especializar(0, "return etapa == 0 || listo;")).isEqualTo(cuerpo("return true;"));
        assertThat(especializar(0, "return etapa == 0 && listo;")).isEqualTo(cuerpo("return listo;"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0 | return \"temprano\";",
        "1 | return \"temprano\";",
        "2 | hacer();\\notra();",
        "3 | return \"tarde\";"
    })
    void unSwitchDeSentenciaConEtiquetasAgrupadasYDefault(int etapa, String esperado) {
        assertThat(especializar(etapa, """
                switch (etapa) {
                    case 0:
                    case 1:
                        return "temprano";
                    case 2:
                        hacer();
                        break;
                    default:
                        return "tarde";
                }
                otra();
                """)).isEqualTo(cuerpo(esperado.replace("\\n", "\n")));
    }

    @Test
    void unSwitchDeSentenciaSinElCasoNiDefaultDesaparece() {
        assertThat(especializar(5, "switch (etapa) { case 0 -> hacer(); case 1 -> { otra(); } }\nfin();"))
                .isEqualTo(cuerpo("fin();"));
        assertThat(especializar(1, "switch (etapa) { case 0 -> hacer(); case 1 -> { otra(); } }\nfin();"))
                .isEqualTo(cuerpo("otra();\nfin();"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0 | return \"a\";",
        "1 | return \"a\";",
        "2 | return \"b\";",
        "3 | throw new IllegalStateException(\"x\");"
    })
    void unSwitchDeExpresionConFlechasBloqueYThrow(int etapa, String esperado) {
        assertThat(especializar(etapa, """
                return switch (etapa) {
                    case 0, 1 -> "a";
                    case 2 -> {
                        yield "b";
                    }
                    default -> throw new IllegalStateException("x");
                };
                """)).isEqualTo(cuerpo(esperado));
    }

    @ParameterizedTest
    @CsvSource({"0, a", "1, b", "2, c"})
    void losTernariosAnidados(int etapa, String rama) {
        assertThat(especializar(etapa, "return etapa == 0 ? \"a\" : etapa == 1 ? \"b\" : \"c\";"))
                .isEqualTo(cuerpo("return \"" + rama + "\";"));
    }

    @Test
    void laConstruccionDelCodigoSiguienteEsElObjetoDeEseCaso() {
        assertThat(especializar(1, "return new Estado(etapa + 1);")).isEqualTo(cuerpo("return new Caso2();"));
    }

    @Test
    void elCodigoMuertoDespuesDeUnThrowSePoda() {
        assertThat(especializar(3, """
                if (etapa == 3) {
                    throw new IllegalStateException("final");
                }
                hacer();
                return 1;
                """)).isEqualTo(cuerpo("throw new IllegalStateException(\"final\");"));
    }

    @Test
    void unCasoQuePuedeQuedarVacio() {
        assertThat(especializar(1, "if (etapa == 0) {\n    hacer();\n}")).isEqualTo("{\n}");
    }

    @Test
    void dosRamasConLaMismaVariableLocalQuedanEnBloquesSeparados() {
        String resultado = especializar(0, """
                if (etapa == 0) {
                    int x = 1;
                    hacer(x);
                }
                if (etapa < 2) {
                    int x = 2;
                    hacer(x);
                }
                """);

        assertThat(resultado).contains("int x = 1;", "int x = 2;").doesNotContain("if");
        assertThat(PARSER.parseBlock(resultado).isSuccessful()).isTrue();
    }

    @Test
    void loQueNoDependeDelCasoQuedaIgual() {
        assertThat(especializar(0, "if (listo) {\n    hacer();\n}\nreturn total + 1;"))
                .isEqualTo(cuerpo("if (listo) {\n    hacer();\n}\nreturn total + 1;"));
    }

    @Test
    void elDestinoDeUnaAsignacionNoSeSustituye() {
        assertThat(especializar(0, "etapa = etapa + 1;")).isEqualTo(cuerpo("etapa = 1;"));
    }

    /**
     * Revisión de las correcciones de la 9b (caso {@code rv_c05}): un {@code switch} que no depende del caso conserva
     * sus ramas como hijas, así que quien recorre el cuerpo después (los campos que lee, los nombres libres) las ve.
     */
    @Test
    void unSwitchQueNoDependeDelCasoSigueSiendoRecorrible() {
        BlockStmt cuerpo = PARSER.parseBlock("{ switch (cuotas) { case 7: return importe.sumar(comision); default: return comision; } }")
                .getResult().orElseThrow();

        DeadCodePruning.prune(cuerpo);

        assertThat(cuerpo.findAll(com.github.javaparser.ast.expr.NameExpr.class).stream()
                .map(com.github.javaparser.ast.expr.NameExpr::getNameAsString)).contains("comision", "importe", "cuotas");
    }

    /**
     * Después de un {@code switch} con {@code default} cuyas ramas vuelven todas, o de un {@code if} con {@code else}
     * cuyas dos ramas vuelven, lo que sigue es inalcanzable para javac y se poda (caso {@code rv_c05}).
     */
    @Test
    void loQueSigueAUnSwitchOAUnIfQueSiempreVuelvenSePoda() {
        BlockStmt conSwitch = PARSER.parseBlock("{ { switch (cuotas) { case 7: return importe; default: return comision; } }"
                + " return otro; }").getResult().orElseThrow();
        BlockStmt conIf = PARSER.parseBlock("{ { if (cuotas > 1) { return importe; } else { throw new IllegalStateException(); } }"
                + " return otro; }").getResult().orElseThrow();
        BlockStmt conBreak = PARSER.parseBlock("{ switch (cuotas) { case 7: break; default: return comision; } return otro; }")
                .getResult().orElseThrow();

        DeadCodePruning.prune(conSwitch);
        DeadCodePruning.prune(conIf);
        DeadCodePruning.prune(conBreak);

        assertThat(conSwitch.toString()).doesNotContain("otro");
        assertThat(conIf.toString()).doesNotContain("otro");
        assertThat(conBreak.toString()).contains("return otro;");
    }

    private static String especializar(int etapa, String sentencias) {
        BlockStmt cuerpo = PARSER.parseBlock("{\n" + sentencias + "\n}").getResult().orElseThrow();
        BlockStmt especializado = new CaseSpecializer(oraculo(etapa)).specialize(cuerpo);
        return new DefaultPrettyPrinter().print(especializado);
    }

    /** {@code etapa} vale el código del caso; {@code new Estado(k)} es {@code new Casok()}. */
    private static CaseOracle oraculo(int etapa) {
        return expresion -> {
            if (expresion instanceof NameExpr nombre && nombre.getNameAsString().equals("etapa")) {
                return Optional.<Expression>of(new IntegerLiteralExpr(String.valueOf(etapa)));
            }
            if (expresion instanceof ObjectCreationExpr creacion && creacion.getType().getNameAsString().equals("Estado")
                    && creacion.getArguments().size() == 1 && creacion.getArgument(0).isIntegerLiteralExpr()) {
                return Optional.of(PARSER.parseExpression("new Caso" + creacion.getArgument(0) + "()").getResult()
                        .orElseThrow());
            }
            return Optional.empty();
        };
    }

    private static String cuerpo(String sentencias) {
        return new DefaultPrettyPrinter().print(PARSER.parseBlock("{\n" + sentencias + "\n}").getResult().orElseThrow());
    }
}
