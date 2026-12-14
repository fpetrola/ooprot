package com.github.fpetrola.ooprot.rules.design;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.Comparison;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/** El normalizador de clones (D-162, tramo 12e): cada tipo de hueco y las diferencias que no son hueco. */
class CloneNormalizerTest {

    @TempDir
    Path raiz;

    private static final String CPU = "/** Ejecuta instrucciones. */\npublic final class Cpu {\n"
            + "    public static final int CERO = 0;\n    public static final int UNO = 1;\n"
            + "    private int a;\n    private int b;\n    private int c;\n"
            + "    public void incrementarA() { a = a + 1; }\n    public void incrementarB() { b = b + 1; }\n"
            + "    public void incrementarCon(int n) { a = a + n; }\n"
            + "    public void cargarCero() { a = 0; }\n"
            + "    public boolean aEsCero(boolean esperado) { return (a == 0) == esperado; }\n"
            + "    public void reiniciarA() { a = 0; }\n    public void reiniciarB() { b = 0; }\n"
            + "    public void sumarA() { a = a + b; }\n    public void restarB() { b = b - a; }\n"
            + "    public void incrementarUno() { a = a + 1; }\n    public void incrementarDos() { a = a + 2; }\n"
            + "    public void cargarD() { a = 4; }\n    public void cargarE() { a = 5; }\n    public void cargarF() { a = 6; }\n}\n";

    private static final String REGISTRO = "/** Nombra un registro. */\npublic final class Registro {\n"
            + "    public static final Registro D = new Registro(2);\n    public static final Registro E = new Registro(3);\n"
            + "    private final int codigo;\n    public Registro(int codigo) { this.codigo = codigo; }\n}\n";

    private static String instruccion(String nombre, String cuerpo) {
        return "/** Un paso. */\npublic final class " + nombre + " implements Instruccion {\n"
                + "    @Override\n    public void ejecutarEn(Cpu cpu) {\n        " + cuerpo + "\n    }\n}\n";
    }

    private <T> T conDominio(Map<String, String> clases, Function<Map<String, TypeDeclaration<?>>, T> consulta) {
        Dominios dominios = new Dominios(raiz);
        dominios.conFuente("Cpu.java", "package com.empresa.proyecto.domain;\n\n" + CPU);
        dominios.conFuente("Instruccion.java", "package com.empresa.proyecto.domain;\n\n/** Un paso. */\npublic interface"
                + " Instruccion {\n    void ejecutarEn(Cpu cpu);\n}\n");
        clases.forEach((nombre, codigo) -> dominios.conFuente(nombre + ".java",
                "package com.empresa.proyecto.domain;\n\n" + codigo));
        try (Workspace workspace = Workspace.at(raiz)) {
            return workspace.snapshot().inspectModel(tipos -> {
                Map<String, TypeDeclaration<?>> porNombre = new LinkedHashMap<>();
                tipos.forEach(tipo -> porNombre.put(tipo.getNameAsString(), tipo));
                return consulta.apply(porNombre);
            });
        }
    }

    private Comparison comparar(String cuerpoA, String cuerpoB) {
        return conDominio(Map.of("PasoA", instruccion("PasoA", cuerpoA), "PasoB", instruccion("PasoB", cuerpoB)),
                tipos -> new CloneNormalizer(tipos.values()).compare(
                        (ClassOrInterfaceDeclaration) tipos.get("PasoA"), (ClassOrInterfaceDeclaration) tipos.get("PasoB")));
    }

    private static List<String> huecos(Comparison comparacion) {
        return comparacion.holes().stream().map(hueco -> hueco.kind() + ":" + hueco.leftValue() + "/" + hueco.rightValue())
                .toList();
    }

    @Test
    void unLiteralDistintoDelMismoTipoEsUnHueco() {
        Comparison comparacion = comparar("cpu.aEsCero(true);", "cpu.aEsCero(false);");

        assertThat(comparacion.isClone()).isTrue();
        assertThat(huecos(comparacion)).containsExactly("literal:true/false");
    }

    @Test
    void literalesDeOtroTipoNoSonHueco() {
        Comparison comparacion = comparar("cpu.incrementarCon(1);", "cpu.incrementarCon('1');");

        assertThat(comparacion.isClone()).isFalse();
        assertThat(comparacion.difference()).get().asString().contains("otro tipo");
    }

    @Test
    void unaConstanteDelMismoTipoEsUnHueco() {
        assertThat(huecos(comparar("cpu.incrementarCon(Cpu.CERO);", "cpu.incrementarCon(Cpu.UNO);")))
                .containsExactly("constant:Cpu.CERO/Cpu.UNO");
    }

    @Test
    void unSelectorParaleloQueNombraUnCampoDelReceptorEsUnHueco() {
        assertThat(huecos(comparar("cpu.incrementarA();", "cpu.incrementarB();")))
                .containsExactly("parallel_selector:incrementarA/incrementarB");
    }

    @Test
    void unSelectorQueDifiereEnUnSegmentoQueNoNombraUnCampoNoEsHueco() {
        Comparison comparacion = comparar("cpu.incrementarUno();", "cpu.incrementarDos();");

        assertThat(comparacion.isClone()).isFalse();
        assertThat(comparacion.difference()).get().asString().contains("incrementarUno", "un solo segmento");
    }

    /**
     * Tramo 12g (D-170): con los registros como objetos, el segmento ya no nombra un campo del receptor sino una
     * constante de un tipo del dominio ({@code addBToA} / {@code addCToA} con {@code Register.B} y {@code Register.C}):
     * también es selector paralelo, si los dos segmentos nombran constantes del mismo tipo.
     */
    @Test
    void unSelectorParaleloQueNombraConstantesDeUnMismoTipoDelDominioEsUnHueco() {
        Map<String, String> clases = Map.of("Registro", REGISTRO, "PasoA", instruccion("PasoA", "cpu.cargarD();"),
                "PasoB", instruccion("PasoB", "cpu.cargarE();"), "PasoC", instruccion("PasoC", "cpu.cargarF();"));
        List<Comparison> comparaciones = conDominio(clases, tipos -> {
            CloneNormalizer normalizador = new CloneNormalizer(tipos.values());
            return List.of(normalizador.compare((ClassOrInterfaceDeclaration) tipos.get("PasoA"),
                            (ClassOrInterfaceDeclaration) tipos.get("PasoB")),
                    normalizador.compare((ClassOrInterfaceDeclaration) tipos.get("PasoA"),
                            (ClassOrInterfaceDeclaration) tipos.get("PasoC")));
        });

        assertThat(huecos(comparaciones.get(0))).containsExactly("parallel_selector:cargarD/cargarE");
        assertThat(comparaciones.get(1).isClone()).as("F no es constante de ningún tipo").isFalse();
    }

    @Test
    void unSelectorQueDifiereEnMasDeUnSegmentoNoEsHueco() {
        assertThat(comparar("cpu.sumarA();", "cpu.restarB();").isClone()).isFalse();
    }

    @Test
    void otroTipoConstruidoOtraEstructuraUOtroNumeroDeSentenciasNoSonHueco() {
        assertThat(comparar("cpu.incrementarCon(new Integer(1));", "cpu.incrementarCon(new Long(1));").isClone()).isFalse();
        assertThat(comparar("cpu.incrementarA();", "if (true) { cpu.incrementarA(); }").isClone()).isFalse();
        assertThat(comparar("cpu.incrementarA();", "cpu.incrementarA(); cpu.incrementarA();").isClone()).isFalse();
    }

    @Test
    void cuerposIgualesSonClonesSinHuecosYElJavadocNoCuenta() {
        Comparison comparacion = comparar("cpu.incrementarA();", "// otro comentario\n        cpu.incrementarA();");

        assertThat(comparacion.isClone()).isTrue();
        assertThat(comparacion.holes()).isEmpty();
    }

    @Test
    void unCampoPropioDistintoDelMismoTipoEsUnHuecoDeColaborador() {
        String a = "/** Mueve. */\npublic final class MoverA implements Instruccion {\n"
                + "    private final Cpu origen = new Cpu();\n    private final Cpu destino = new Cpu();\n"
                + "    public void ejecutarEn(Cpu cpu) { this.origen.incrementarA(); }\n}\n";
        String b = a.replace("MoverA", "MoverB").replace("this.origen.", "this.destino.");

        Comparison comparacion = conDominio(Map.of("MoverA", a, "MoverB", b), tipos -> new CloneNormalizer(tipos.values())
                .compare((ClassOrInterfaceDeclaration) tipos.get("MoverA"), (ClassOrInterfaceDeclaration) tipos.get("MoverB")));

        assertThat(huecos(comparacion)).containsExactly("collaborator:this.origen/this.destino");
    }

    @Test
    void dosMensajesDeUnaClaseQueDifierenEnElCampoQueNombran() {
        Map<String, Boolean> pares = conDominio(Map.of(), tipos -> {
            TypeDeclaration<?> cpu = tipos.get("Cpu");
            CloneNormalizer normalizador = new CloneNormalizer(tipos.values());
            Map<String, Boolean> resultado = new LinkedHashMap<>();
            for (String[] par : new String[][] {{"reiniciarA", "reiniciarB"}, {"sumarA", "restarB"},
                    {"incrementarA", "incrementarB"}}) {
                MethodDeclaration a = cpu.getMethodsByName(par[0]).getFirst();
                MethodDeclaration b = cpu.getMethodsByName(par[1]).getFirst();
                resultado.put(par[0], normalizador.compareMessages(cpu, a, b).isClone());
            }
            return resultado;
        });

        assertThat(pares).containsEntry("reiniciarA", true).containsEntry("sumarA", false)
                .containsEntry("incrementarA", true);
    }

    @Test
    void segmentosCamelCase() {
        assertThat(CloneNormalizer.segments("loadAImmediate")).containsExactly("load", "A", "Immediate");
        assertThat(CloneNormalizer.segments("addBToA")).containsExactly("add", "B", "To", "A");
        assertThat(CloneNormalizer.singleDifferingSegment("matchesZero", "matchesCarry")).isEqualTo(1);
        assertThat(CloneNormalizer.singleDifferingSegment("addBToA", "subtractBFromA")).isEqualTo(-1);
    }
}
