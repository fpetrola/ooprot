package com.github.fpetrola.ooprot.operation.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code parameterizeClasses} (D-168, tramo 12f): un grupo de clones pasa a una sola clase que recibe el dato al
 * construirse; value object o concepto; reescribe las construcciones y borra los clones. Cada precondición deja
 * {@code src/} igual; un selector paralelo manda a la ruta del mensaje unificado; el resultado pasa el perfil o se
 * rechaza con la regla.
 */
class ParameterizeClassesTest {

    private static final String CPU = "/**\n * Ejecuta las instrucciones del programa con sus registros.\n */\n"
            + "public final class Cpu {\n\n    private Octeto a;\n    private Octeto b;\n\n"
            + "    public Cpu(Octeto a, Octeto b) {\n        this.a = a;\n        this.b = b;\n    }\n\n"
            + "    public void incrementarA() {\n        a = a.siguiente();\n    }\n\n"
            + "    public void incrementarB() {\n        b = b.siguiente();\n    }\n\n"
            + "    public boolean aEsCero(boolean esperado) {\n        return a.esCero() == esperado;\n    }\n\n"
            + "    public boolean aEs(Octeto valor) {\n        return a.equals(valor);\n    }\n}\n";

    private static final String OCTETO = "import java.util.Objects;\n\n/**\n * Guarda un byte de la memoria o de un registro.\n */\n"
            + "public final class Octeto {\n\n    public static final Octeto CERO = new Octeto(0);\n"
            + "    public static final Octeto UNO = new Octeto(1);\n\n    private final int valor;\n\n"
            + "    public Octeto(int valor) {\n        this.valor = valor;\n    }\n\n"
            + "    public Octeto siguiente() {\n        return new Octeto((valor + 1) % 256);\n    }\n\n"
            + "    public boolean esCero() {\n        return valor == 0;\n    }\n\n"
            + "    @Override\n    public boolean equals(Object objeto) {\n        return objeto instanceof Octeto otro && valor == otro.valor;\n    }\n\n"
            + "    @Override\n    public int hashCode() {\n        return Objects.hash(valor);\n    }\n}\n";

    private static final String CONDICION = "/**\n * Decide si un salto condicional se toma.\n */\npublic interface Condicion {\n\n"
            + "    boolean cumpleEn(Cpu cpu);\n}\n";

    private static final String INSTRUCCION = "/**\n * Ejecuta un paso del programa sobre la CPU.\n */\npublic interface Instruccion {\n\n"
            + "    void ejecutarEn(Cpu cpu);\n}\n";

    @TempDir
    Path raiz;

    private Dominios dominios;
    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void armar() {
        dominios = new Dominios(raiz).conFuente("Cpu.java", fuente(CPU)).conFuente("Octeto.java", fuente(OCTETO))
                .conFuente("Condicion.java", fuente(CONDICION)).conFuente("Instruccion.java", fuente(INSTRUCCION));
    }

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    private static String fuente(String codigo) {
        return "package com.empresa.proyecto.domain;\n\n" + codigo;
    }

    private static String condicion(String nombre, String responsabilidad, String cuerpo) {
        return fuente("/**\n * " + responsabilidad + "\n */\npublic final class " + nombre + " implements Condicion {\n\n"
                + "    @Override\n    public boolean cumpleEn(Cpu cpu) {\n        " + cuerpo + "\n    }\n}\n");
    }

    private void conClones(String cuerpoCero, String cuerpoNoCero) {
        dominios.conFuente("SiCero.java", condicion("SiCero", "Se cumple cuando el registro A vale cero.", cuerpoCero))
                .conFuente("SiNoCero.java", condicion("SiNoCero", "Se cumple cuando el registro A no vale cero.",
                        cuerpoNoCero));
    }

    private void conPrograma(String cuerpo) {
        dominios.conFuente("Programa.java", fuente("/**\n * Decide los saltos del programa.\n */\npublic final class Programa {\n\n"
                + "    public boolean saltaEn(Cpu cpu) {\n        " + cuerpo + "\n    }\n}\n"));
    }

    private void abrir() {
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    private Respuesta parametrizar(List<String> clases, String nombre, List<Map<String, Object>> parametros) {
        return escritor.ejecutar(new ParameterizeClasses(), Map.of("classes", clases, "newName", nombre, "parameters",
                parametros, "responsibility", "Se cumple cuando el registro A es o no es cero."));
    }

    private Respuesta rechazoSinEscribir(List<String> clases, String nombre, List<Map<String, Object>> parametros) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = parametrizar(clases, nombre, parametros);
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected");
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }

    @Test
    void clonesSinEstadoConUnLiteralPasanAUnValueObjectYSeReescribenLasConstrucciones() {
        conClones("return cpu.aEsCero(true);", "return cpu.aEsCero(false);");
        conPrograma("return new SiCero().cumpleEn(cpu) || new SiNoCero().cumpleEn(cpu);");
        abrir();

        Respuesta respuesta = parametrizar(List.of("SiCero", "SiNoCero"), "CeroDeA", List.of(Map.of("name", "esperado")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        String nueva = escritor.fuente("CeroDeA");
        assertThat(nueva).contains("public final class CeroDeA implements Condicion", "private final boolean esperado;",
                "public CeroDeA(boolean esperado)", "return cpu.aEsCero(esperado);", "public boolean equals(Object objeto)",
                "Se cumple cuando el registro A es o no es cero.");
        assertThat(escritor.fuente("Programa")).contains("new CeroDeA(true).cumpleEn(cpu) || new CeroDeA(false).cumpleEn(cpu)");
        assertThat(escritor.fuente("SiCero")).isEmpty();
        assertThat(escritor.fuente("SiNoCero")).isEmpty();
    }

    /**
     * Tramo 12g: el dominio del Z80 vive en un subpaquete ({@code domain.z80}); las construcciones de los clones se
     * buscan por el nombre calificado real de la clase, no por el del paquete raíz del dominio.
     */
    @Test
    void enUnSubpaqueteTambienSeReescribenLasConstrucciones() {
        dominios = new Dominios(raiz);
        for (Map.Entry<String, String> fuente : Map.of("Cpu", CPU, "Octeto", OCTETO, "Condicion", CONDICION).entrySet()) {
            dominios.conFuente("z80/" + fuente.getKey() + ".java", enZ80(fuente.getValue()));
        }
        dominios.conFuente("z80/SiCero.java", enZ80(condicion("SiCero", "Se cumple cuando el registro A vale cero.",
                        "return cpu.aEsCero(true);").substring(fuente("").length())))
                .conFuente("z80/SiNoCero.java", enZ80(condicion("SiNoCero", "Se cumple cuando el registro A no vale cero.",
                        "return cpu.aEsCero(false);").substring(fuente("").length())))
                .conFuente("z80/Programa.java", enZ80("/**\n * Decide los saltos del programa.\n */\npublic final class Programa {\n\n"
                        + "    public boolean saltaEn(Cpu cpu) {\n        return new SiCero().cumpleEn(cpu) || new SiNoCero().cumpleEn(cpu);\n    }\n}\n"));
        abrir();

        Respuesta respuesta = parametrizar(List.of("SiCero", "SiNoCero"), "CeroDeA", List.of(Map.of("name", "esperado")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("z80/Programa"))
                .contains("new CeroDeA(true).cumpleEn(cpu) || new CeroDeA(false).cumpleEn(cpu)");
        assertThat(escritor.fuente("z80/SiCero")).isEmpty();
    }

    private static String enZ80(String codigo) {
        return "package com.empresa.proyecto.domain.z80;\n\n" + codigo;
    }

    @Test
    void clonesConEstadoYUnaConstantePasanAUnConcepto() {
        String clon = "/**\n * %s\n */\npublic final class %s implements Condicion {\n\n"
                + "    private final Octeto tope = new Octeto(9);\n\n"
                + "    @Override\n    public boolean cumpleEn(Cpu cpu) {\n        return cpu.aEs(Octeto.%s) || cpu.aEs(tope);\n    }\n}\n";
        dominios.conFuente("SiCero.java", fuente(String.format(clon, "Se cumple cuando A vale cero o el tope.", "SiCero", "CERO")))
                .conFuente("SiUno.java", fuente(String.format(clon, "Se cumple cuando A vale uno o el tope.", "SiUno", "UNO")));
        conPrograma("return new SiCero().cumpleEn(cpu) && new SiUno().cumpleEn(cpu);");
        abrir();

        Respuesta respuesta = parametrizar(List.of("SiCero", "SiUno"), "ValorDeA", List.of(Map.of("name", "valor")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        String nueva = escritor.fuente("ValorDeA");
        assertThat(nueva).contains("private final Octeto valor;", "public ValorDeA(Octeto valor)",
                "return cpu.aEs(valor) || cpu.aEs(tope);").doesNotContain("equals(Object");
        assertThat(escritor.fuente("Programa")).contains("new ValorDeA(Octeto.CERO)", "new ValorDeA(Octeto.UNO)");
    }

    @Test
    void unConceptoConUnDatoPrimitivoEsPrimitiveParameter() {
        String clon = "/**\n * %s\n */\npublic final class %s implements Condicion {\n\n"
                + "    private final Octeto tope = new Octeto(9);\n\n"
                + "    @Override\n    public boolean cumpleEn(Cpu cpu) {\n        return cpu.aEsCero(%s) || cpu.aEs(tope);\n    }\n}\n";
        dominios.conFuente("SiCero.java", fuente(String.format(clon, "Se cumple cuando A vale cero.", "SiCero", "true")))
                .conFuente("SiNoCero.java", fuente(String.format(clon, "Se cumple cuando A no vale cero.", "SiNoCero", "false")));
        abrir();

        Respuesta respuesta = rechazoSinEscribir(List.of("SiCero", "SiNoCero"), "CeroDeA", List.of(Map.of("name", "esperado")));

        assertThat(subcodigos(respuesta)).containsExactly("PRIMITIVE_PARAMETER");
    }

    @Test
    void unSelectorParaleloMandaAlMensajeUnificadoDelReceptor() {
        String clon = "/**\n * Incrementa el registro %s.\n */\npublic final class Incremento%s implements Instruccion {\n\n"
                + "    @Override\n    public void ejecutarEn(Cpu cpu) {\n        cpu.incrementar%s();\n    }\n}\n";
        dominios.conFuente("IncrementoA.java", fuente(String.format(clon, "A", "A", "A")))
                .conFuente("IncrementoB.java", fuente(String.format(clon, "B", "B", "B")));
        abrir();

        Respuesta respuesta = rechazoSinEscribir(List.of("IncrementoA", "IncrementoB"), "Incremento",
                List.of(Map.of("name", "registro")));

        assertThat(subcodigos(respuesta)).containsExactly("PARALLEL_SELECTOR");
        assertThat(respuesta.lista("violations").getFirst().get("required").toString())
                .contains("defineMessage", "redefineMessage", "parameterizeClasses");
    }

    @Test
    void lasPrecondicionesVanTodasJuntasYNoEscribenNada() {
        conClones("return cpu.aEsCero(true);", "return cpu.aEsCero(false);");
        conPrograma("Condicion condicion = new SiCero();\n        return condicion.cumpleEn(cpu) || cpu instanceof Object"
                + " && SiNoCero.class != null;");
        abrir();

        Respuesta respuesta = rechazoSinEscribir(List.of("SiCero", "SiNoCero"), "Cpu", List.of(Map.of("name", "esperado"),
                Map.of("name", "otro")));

        assertThat(subcodigos(respuesta)).containsExactly("PARAMETER_COUNT", "NAME_COLLISION", "TYPED_USE");
    }

    @Test
    void clasesQueNoSonClonesDanLaPrimeraDiferencia() {
        conClones("return cpu.aEsCero(true);", "return cpu.aEs(Octeto.CERO);");
        abrir();

        Respuesta respuesta = rechazoSinEscribir(List.of("SiCero", "SiNoCero"), "CeroDeA", List.of(Map.of("name", "esperado")));

        assertThat(subcodigos(respuesta)).containsExactly("NOT_A_CLONE_GROUP");
        assertThat(respuesta.lista("violations").getFirst().get("evidence").toString()).contains("aEsCero", "aEs");
    }

    @Test
    void unClonConConstructorConArgumentosOUsadoFueraDelDominioNoSeReescribe() throws IOException {
        dominios.conFuente("SiCero.java", fuente("/**\n * Se cumple cuando A vale cero.\n */\npublic final class SiCero"
                        + " implements Condicion {\n\n    public SiCero(Octeto ignorado) {\n    }\n\n    @Override\n"
                        + "    public boolean cumpleEn(Cpu cpu) {\n        return cpu.aEsCero(true);\n    }\n}\n"))
                .conFuente("SiNoCero.java", fuente("/**\n * Se cumple cuando A no vale cero.\n */\npublic final class SiNoCero"
                        + " implements Condicion {\n\n    public SiNoCero(Octeto ignorado) {\n    }\n\n    @Override\n"
                        + "    public boolean cumpleEn(Cpu cpu) {\n        return cpu.aEsCero(false);\n    }\n}\n"));
        Path test = raiz.resolve("src/test/java/com/empresa/proyecto/domain/SiCeroTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, "package com.empresa.proyecto.domain;\n\nclass SiCeroTest {\n    Object c = new SiCero(null);\n}\n");
        abrir();

        Respuesta respuesta = rechazoSinEscribir(List.of("SiCero", "SiNoCero"), "CeroDeA", List.of(Map.of("name", "esperado")));

        assertThat(subcodigos(respuesta)).contains("CONSTRUCTOR_WITH_ARGUMENTS", "EXTERNAL_USE");
    }

    @Test
    void elResultadoPasaPorLasReglasComoCualquierEscritura() {
        conClones("return cpu.aEsCero(true);", "return cpu.aEsCero(false);");
        abrir();

        Respuesta respuesta = rechazoSinEscribir(List.of("SiCero", "SiNoCero"), "CondicionManager",
                List.of(Map.of("name", "esperado")));

        assertThat(respuesta.campos()).containsEntry("rule", "NAMING");
    }
}
