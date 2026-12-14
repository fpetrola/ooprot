package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

import tools.jackson.databind.json.JsonMapper;

/** {@code PARAMETERIZABLE_CLONES} (D-162, D-163, tramo 12e): hermanas iguales salvo un dato. */
class ParameterizableClonesTest {

    @TempDir
    Path raiz;

    private static final String FLAGS = "import java.util.Objects;\n\n/** Guarda las banderas. */\npublic final class Flags {\n"
            + "    private final boolean zero;\n    private final boolean carry;\n"
            + "    public Flags(boolean zero, boolean carry) { this.zero = zero; this.carry = carry; }\n"
            + "    public boolean matchesZero(boolean wanted) { return zero == wanted; }\n"
            + "    public boolean matchesCarry(boolean wanted) { return carry == wanted; }\n"
            + "    @Override public boolean equals(Object o) { return o instanceof Flags f && zero == f.zero && carry == f.carry; }\n"
            + "    @Override public int hashCode() { return Objects.hash(zero, carry); }\n}\n";

    private static String condicion(String nombre, String cuerpo) {
        return "/** Una condición. */\npublic final class " + nombre + " implements Condition {\n"
                + "    @Override\n    public boolean holdsFor(Flags flags) {\n        " + cuerpo + "\n    }\n}\n";
    }

    private static Map<String, String> condiciones(Map<String, String> cuerpos) {
        Map<String, String> clases = new HashMap<>();
        clases.put("Flags", FLAGS);
        clases.put("Condition", "/** Una condición. */\npublic interface Condition {\n    boolean holdsFor(Flags flags);\n}\n");
        cuerpos.forEach((nombre, cuerpo) -> clases.put(nombre, condicion(nombre, cuerpo)));
        return clases;
    }

    private List<Violation> violaciones(Map<String, String> clases) {
        return violaciones(clases, RuleSettings.defaults());
    }

    private List<Violation> violaciones(Map<String, String> clases, RuleSettings perfil) {
        return DominioDePrueba.con(raiz, clases).violacionesDelModelo(new ParameterizableClones(perfil));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> huecos(Violation violacion) {
        return (List<Map<String, Object>>) DominioDePrueba.evidencia(violacion).getFirst().get("holes");
    }

    @Test
    void lasCuatroCondicionesDelZ80SonUnGrupoConDosHuecos() {
        List<Violation> violaciones = violaciones(condiciones(Map.of("IfZero", "return flags.matchesZero(true);",
                "IfNotZero", "return flags.matchesZero(false);", "IfCarry", "return flags.matchesCarry(true);",
                "IfNoCarry", "return flags.matchesCarry(false);")));

        assertThat(codigos(violaciones)).hasSize(4).allMatch(codigo -> codigo.equals("PARAMETERIZABLE_CLONES/RECEIVER_HOLES"));
        assertThat(violaciones.getFirst().blocks()).isTrue();
        assertThat(huecos(violaciones.getFirst())).extracting(hueco -> hueco.get("kind"))
                .containsExactly("parallel_selector", "literal");
        assertThat(huecos(violaciones.getFirst()).getFirst()).containsEntry("method", "holdsFor/1");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("parameterizeClasses", "redefineMessage");
    }

    @Test
    void unaClasePorOperandoConUnSelectorParalelo() {
        Map<String, String> clases = new HashMap<>();
        clases.put("Cpu", "/** Ejecuta. */\npublic final class Cpu {\n    private int a;\n    private int b;\n"
                + "    public void loadAImmediate() { a = 1; }\n    public void loadBImmediate() { b = 1; }\n}\n");
        clases.put("Instruction", "/** Un paso. */\npublic interface Instruction {\n    void executeOn(Cpu cpu);\n}\n");
        for (String registro : List.of("A", "B")) {
            clases.put("Load" + registro + "Immediate", "/** Carga. */\npublic final class Load" + registro
                    + "Immediate implements Instruction {\n    public void executeOn(Cpu cpu) { cpu.load" + registro
                    + "Immediate(); }\n}\n");
        }

        List<Violation> violaciones = violaciones(clases);

        assertThat(violaciones).hasSize(2);
        assertThat(huecos(violaciones.getFirst())).extracting(hueco -> hueco.get("values"))
                .containsExactly(List.of("loadAImmediate", "loadBImmediate"));
    }

    @Test
    void cascaronesQueDifierenEnMasDeUnSegmentoNoSonClones() {
        Map<String, String> clases = new HashMap<>();
        clases.put("Cpu", "/** Ejecuta. */\npublic final class Cpu {\n    private int a;\n    private int b;\n"
                + "    public void addBToA() { a = a + b; }\n    public void subtractBFromA() { a = a - b; }\n}\n");
        clases.put("Instruction", "/** Un paso. */\npublic interface Instruction {\n    void executeOn(Cpu cpu);\n}\n");
        clases.put("AddAB", "/** Suma. */\npublic final class AddAB implements Instruction {\n"
                + "    public void executeOn(Cpu cpu) { cpu.addBToA(); }\n}\n");
        clases.put("SubtractB", "/** Resta. */\npublic final class SubtractB implements Instruction {\n"
                + "    public void executeOn(Cpu cpu) { cpu.subtractBFromA(); }\n}\n");

        assertThat(violaciones(clases)).isEmpty();
    }

    @Test
    void lasTransicionesDeUnStateLegitimoConstruyenOtroTipoYNoSonClones() {
        Map<String, String> clases = new HashMap<>();
        clases.put("Estado", "/** Un estado. */\npublic interface Estado {\n    Estado siguiente();\n}\n");
        clases.put("Pendiente", estado("Pendiente", "new EnCamino()"));
        clases.put("EnCamino", estado("EnCamino", "new Entregado()"));
        clases.put("Entregado", estado("Entregado", "this"));

        assertThat(violaciones(clases)).isEmpty();
    }

    private static String estado(String nombre, String siguiente) {
        return "/** Un estado. */\npublic final class " + nombre + " implements Estado {\n"
                + "    public Estado siguiente() { return " + siguiente + "; }\n}\n";
    }

    @Test
    void lasRespuestasConstantesNoSonClones() {
        assertThat(violaciones(condiciones(Map.of("Siempre", "return true;", "Nunca", "return false;")))).isEmpty();
    }

    @Test
    void unaEstrategiaConFormulasDistintasNoEsClonPeroUnaQueDifiereEnUnaConstanteDeNegocioSi() {
        Map<String, String> clases = new HashMap<>();
        clases.put("Monto", "import java.math.BigDecimal;\n\n/** Un monto. */\npublic final class Monto {\n"
                + "    private final BigDecimal valor;\n    public Monto(BigDecimal valor) { this.valor = valor; }\n"
                + "    public Monto por(BigDecimal factor) { return new Monto(valor.multiply(factor)); }\n"
                + "    public Monto menos(BigDecimal resta) { return new Monto(valor.subtract(resta)); }\n"
                + "    @Override public boolean equals(Object o) { return o instanceof Monto m && valor.equals(m.valor); }\n"
                + "    @Override public int hashCode() { return valor.hashCode(); }\n}\n");
        clases.put("Ajuste", "/** Ajusta. */\npublic interface Ajuste {\n    Monto aplicadoA(Monto monto);\n}\n");
        clases.put("Recargo", ajuste("Recargo", "monto.por(new java.math.BigDecimal(\"1.10\"))"));
        clases.put("Descuento", ajuste("Descuento", "monto.menos(new java.math.BigDecimal(\"1.10\"))"));

        assertThat(violaciones(clases)).isEmpty();

        clases.put("Descuento", ajuste("Descuento", "monto.por(new java.math.BigDecimal(\"0.85\"))"));
        assertThat(violaciones(clases)).hasSize(2);
    }

    private static String ajuste(String nombre, String expresion) {
        return "/** Ajusta. */\npublic final class " + nombre + " implements Ajuste {\n"
                + "    public Monto aplicadoA(Monto monto) { return " + expresion + "; }\n}\n";
    }

    @Test
    void unGrupoAprobadoPorUnHumanoNoSeInforma() {
        RuleSettings perfil = RuleSettings.from(JsonMapper.builder().build()
                .readTree("{\"parameterizableClones\": {\"approvedGroups\": [\"IfZero, IfNotZero\"]}}"));

        assertThat(violaciones(condiciones(Map.of("IfZero", "return flags.matchesZero(true);",
                "IfNotZero", "return flags.matchesZero(false);")), perfil)).isEmpty();
    }

    @Test
    void masDeDosLugaresDeHuecoYaNoEsUnDato() {
        assertThat(violaciones(condiciones(Map.of("IfZero", "return flags.matchesZero(true) && flags.matchesCarry(true) && flags.matchesZero(true);",
                "IfNotZero", "return flags.matchesZero(false) && flags.matchesCarry(false) && flags.matchesZero(false);"))))
                .isEmpty();
    }

    @Test
    void clonesQueDifierenEnUnColaboradorPropio() {
        Map<String, String> clases = condiciones(Map.of());
        for (String nombre : List.of("ConOrigen", "ConDestino")) {
            clases.put(nombre, "/** Una condición. */\npublic final class " + nombre + " implements Condition {\n"
                    + "    private final Flags origen = new Flags(true, false);\n"
                    + "    private final Flags destino = new Flags(false, true);\n"
                    + "    @Override\n    public boolean holdsFor(Flags flags) {\n        return flags.equals(this."
                    + (nombre.equals("ConOrigen") ? "origen" : "destino") + ");\n    }\n}\n");
        }

        List<Violation> violaciones = violaciones(clases);

        assertThat(violaciones).hasSize(2);
        assertThat(huecos(violaciones.getFirst())).extracting(hueco -> hueco.get("kind")).containsExactly("collaborator");
    }
}
