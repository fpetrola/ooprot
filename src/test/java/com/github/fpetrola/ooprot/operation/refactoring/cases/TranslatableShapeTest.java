package com.github.fpetrola.ooprot.operation.refactoring.cases;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.printer.DefaultPrettyPrinter;

/**
 * Fase 9b, paso 3: qué métodos del dueño se pueden trasladar al rol de estado. Solo dos formas (9b.3): valor (ningún
 * caso asigna campos del dueño) y transición ({@code void}, la única asignación es al campo de estado y es la última
 * sentencia; el caso que no cambia de estado devuelve {@code this}). Lo demás es {@code OWNER_STATE_IN_BRANCH}.
 */
class TranslatableShapeTest {

    private static final JavaParser PARSER = new JavaParser(new ParserConfiguration()
            .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25));
    private static final Set<String> CAMPOS = Set.of("pedido", "recargo", "contador", "estado");

    @Test
    void valorConLosCamposQueLeeComoParametros() {
        Residue residuo = new Residue();
        TranslatableShape forma = forma("public Dinero penalidad(Dinero costo) { return null; }", Map.of(
                "ASIGNADO", "return Dinero.CERO;",
                "RETIRADO", "return costo.multiplicarPor(recargo);"), residuo);

        assertThat(residuo.isEmpty()).isTrue();
        assertThat(forma.isTransition()).isFalse();
        assertThat(forma.fieldsRead()).containsExactly("recargo");
        assertThat(texto(forma.bodyFor("RETIRADO"))).isEqualTo(cuerpo("return costo.multiplicarPor(recargo);"));
    }

    @Test
    void transicionQueDevuelveElEstadoNuevoOLanza() {
        Residue residuo = new Residue();
        TranslatableShape forma = forma("public void retirar() { }", Map.of(
                "ASIGNADO", "estado = new Retirado();",
                "RETIRADO", "throw new IllegalStateException(\"Transición de estado inválida\");"), residuo);

        assertThat(residuo.isEmpty()).isTrue();
        assertThat(forma.isTransition()).isTrue();
        assertThat(forma.fieldsRead()).isEmpty();
        assertThat(texto(forma.bodyFor("ASIGNADO"))).isEqualTo(cuerpo("return new Retirado();"));
        assertThat(texto(forma.bodyFor("RETIRADO")))
                .isEqualTo(cuerpo("throw new IllegalStateException(\"Transición de estado inválida\");"));
    }

    @Test
    void elCasoQueNoCambiaDeEstadoDevuelveThis() {
        Residue residuo = new Residue();
        TranslatableShape forma = forma("public void avanzar() { }", Map.of(
                "ASIGNADO", "estado = new Retirado();",
                "ENTREGADO", "",
                "RETIRADO", "if (pedido.esUrgente()) {\n    return;\n}\nestado = new EnCamino();"), residuo);

        assertThat(residuo.isEmpty()).as(residuo.items().toString()).isTrue();
        assertThat(forma.isTransition()).isTrue();
        assertThat(forma.fieldsRead()).containsExactly("pedido");
        assertThat(texto(forma.bodyFor("ENTREGADO"))).isEqualTo(cuerpo("return this;"));
        assertThat(texto(forma.bodyFor("RETIRADO")))
                .isEqualTo(cuerpo("if (pedido.esUrgente()) {\n    return this;\n}\nreturn new EnCamino();"));
    }

    /** Arrastre de los pasos 1 a 7: {@code estado = ...; return;} termina el método igual que la última sentencia. */
    @Test
    void laAsignacionSeguidaDeReturnVacioEsUnaTransicion() {
        Residue residuo = new Residue();
        TranslatableShape forma = forma("public void pagar(Dinero pago) { }", Map.of(
                "ASIGNADO", "if (pago.cubre(costo)) {\n    estado = new Retirado();\n    return;\n}\npedido.avisar();"),
                residuo);

        assertThat(residuo.isEmpty()).as(residuo.items().toString()).isTrue();
        assertThat(forma.isTransition()).isTrue();
        assertThat(texto(forma.bodyFor("ASIGNADO")))
                .isEqualTo(cuerpo("if (pago.cubre(costo)) {\n    return new Retirado();\n}\npedido.avisar();\nreturn this;"));
    }

    @Test
    void unaAsignacionSeguidaDeOtraSentenciaQueNoEsReturnSigueRechazada() {
        Residue residuo = new Residue();
        forma("public void pagar(Dinero pago) { }", Map.of(
                "ASIGNADO", "if (pago.cubre(costo)) {\n    estado = new Retirado();\n    pedido.avisar();\n    return;\n}"),
                residuo);

        assertThat(residuo.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
    }

    @Test
    void rechazaLaMezclaDeValorYTransicion() {
        Residue residuo = new Residue();
        forma("public boolean retirar() { return true; }", Map.of(
                "ASIGNADO", "estado = new Retirado();\nreturn true;",
                "RETIRADO", "return false;"), residuo);

        assertThat(residuo.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
    }

    @Test
    void rechazaQueUnCasoAsigneOtroCampoDelDueno() {
        Residue residuo = new Residue();
        forma("public void retirar() { }", Map.of(
                "ASIGNADO", "contador = contador + 1;\nestado = new Retirado();",
                "RETIRADO", "throw new IllegalStateException();"), residuo);

        assertThat(residuo.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
        assertThat(residuo.items()).first().extracting(item -> item.get("expression")).asString().contains("contador");
    }

    @Test
    void rechazaLaLlamadaAUnMetodoPropioDelDuenoYElUsoDeThis() {
        Residue llamada = new Residue();
        forma("public void retirar() { }", Map.of("ASIGNADO", "registrar();\nestado = new Retirado();"), llamada);
        Residue esto = new Residue();
        forma("public void retirar() { }", Map.of("ASIGNADO", "pedido.avisar(this);\nestado = new Retirado();"), esto);

        assertThat(llamada.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
        assertThat(esto.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
    }

    @Test
    void rechazaUnaAsignacionAlEstadoQueNoEsLaUltimaSentencia() {
        Residue residuo = new Residue();
        forma("public void retirar() { }", Map.of("ASIGNADO", "estado = new Retirado();\npedido.avisar();"), residuo);

        assertThat(residuo.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
    }

    /**
     * Revisión de los pasos 1 a 7 (caso {@code seqifs}): el oráculo contesta el estado del principio del método. Si el
     * cuerpo original lee el estado después de una asignación posible, la respuesta ya no vale: se rechaza mirando el
     * cuerpo original, antes de especializar y podar.
     */
    @Test
    void rechazaLeerElEstadoDespuesDeUnaAsignacionPosible() {
        Residue residuo = new Residue();
        forma("""
                public void saltar() {
                    if (estado.equals(Estado.A)) {
                        estado = Estado.B;
                    }
                    if (estado.equals(Estado.B)) {
                        estado = Estado.C;
                    }
                }""", Map.of("A", "estado = new Revisada();", "B", "estado = new Aprobada();", "C", ""), residuo);

        assertThat(residuo.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
        assertThat(residuo.items()).first().extracting(item -> item.get("expression")).asString()
                .contains("estado.equals(Estado.B)");
    }

    @Test
    void rechazaAsignarElEstadoDentroDeUnBucle() {
        Residue residuo = new Residue();
        forma("""
                public void finalizar() {
                    for (int i = 0; i < 3; i++) {
                        estado = estado.siguiente();
                    }
                }""", Map.of("A", "estado = new Revisada();"), residuo);

        assertThat(residuo.subcodes()).containsExactly("OWNER_STATE_IN_BRANCH");
    }

    @Test
    void laLecturaDelLadoDerechoDeLaMismaAsignacionNoCuenta() {
        Residue residuo = new Residue();
        forma("""
                public void avanzar() {
                    pedido.avisar(estado);
                    estado = estado.siguiente();
                }""", Map.of("A", "pedido.avisar(new Abierta());\nestado = new Revisada();"), residuo);

        assertThat(residuo.isEmpty()).as(residuo.items().toString()).isTrue();
    }

    private static TranslatableShape forma(String declaracion, Map<String, String> cuerpos, Residue residuo) {
        MethodDeclaration metodo = PARSER.parseBodyDeclaration(declaracion).getResult().orElseThrow()
                .asMethodDeclaration();
        Map<String, BlockStmt> porCaso = new LinkedHashMap<>();
        cuerpos.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entrada -> porCaso.put(entrada.getKey(),
                PARSER.parseBlock("{\n" + entrada.getValue() + "\n}").getResult().orElseThrow()));
        return TranslatableShape.of(metodo, "Envio", porCaso, "estado", CAMPOS, residuo);
    }

    private static String texto(BlockStmt cuerpo) {
        return new DefaultPrettyPrinter().print(cuerpo);
    }

    private static String cuerpo(String sentencias) {
        return texto(PARSER.parseBlock("{\n" + sentencias + "\n}").getResult().orElseThrow());
    }
}
