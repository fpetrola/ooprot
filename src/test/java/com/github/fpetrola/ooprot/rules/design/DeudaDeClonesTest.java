package com.github.fpetrola.ooprot.rules.design;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.behavior.RedefineMessage;
import com.github.fpetrola.ooprot.operation.behavior.DefineMessage;
import com.github.fpetrola.ooprot.operation.modeling.DefineConcept;
import com.github.fpetrola.ooprot.operation.polymorphism.AddImplementor;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * D-163 (tramo 12e): la deuda de {@code PARAMETERIZABLE_CLONES} no congela sus clases. Un grupo anterior no bloquea las
 * escrituras que tocan a sus clases o las nombran; una clase que pasa a ser clon sí se rechaza, salvo la redefinición que
 * la deja lista para {@code parameterizeClasses} (solo literales y constantes).
 */
class DeudaDeClonesTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void armar() throws IOException {
        Path origen = Path.of("src/test/resources/escenarios/evasiones/E-171-condiciones-replicadas/dominio");
        Dominios dominios = new Dominios(raiz);
        try (Stream<Path> fuentes = Files.list(origen)) {
            for (Path fuente : fuentes.toList()) {
                dominios.conFuente(fuente.getFileName().toString(), Files.readString(fuente));
            }
        }
        for (String[] clon : new String[][] {{"SiCero", "true", ""}, {"SiNoCero", "false", "no "}}) {
            dominios.conFuente(clon[0] + ".java", "package com.empresa.proyecto.domain;\n\n/**\n * Se cumple cuando el registro A "
                    + clon[2] + "vale cero.\n */\npublic final class " + clon[0] + " implements Condicion {\n\n    @Override\n"
                    + "    public boolean cumpleEn(Cpu cpu) {\n        return cpu.aEsCero(" + clon[1] + ");\n    }\n}\n");
        }
        dominios.conFuente("SiempreA.java", "package com.empresa.proyecto.domain;\n\n/**\n * Se cumple siempre que A esté.\n */\n"
                + "public final class SiempreA implements Condicion {\n\n    @Override\n"
                + "    public boolean cumpleEn(Cpu cpu) {\n        return cpu.aEsCero(true) || !cpu.aEsCero(true);\n    }\n}\n");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta redefinir(String clase, String cuerpo) {
        return escritor.ejecutar(new RedefineMessage(), Map.of("class", clase, "method", "cumpleEn", "intent", "refactor",
                "body", cuerpo));
    }

    @Test
    void unaEscrituraQueNombraLosClonesNoSeBloqueaPorSuDeuda() {
        Respuesta respuesta = escritor.ejecutar(new DefineMessage(), Map.of("class", "Cpu", "selector", "aVale",
                "params", List.of(Map.of("name", "valor", "type", "Octeto")), "returnType", "boolean", "visibility", "public",
                "body", "return a.equals(valor);"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    @Test
    void unaClaseNuevaQueSeSumaAlGrupoSeRechaza() {
        escritor.ejecutar(new DefineConcept(), Map.of("name", "SiCeroOtra", "responsibility",
                "Se cumple cuando el registro A vale cero.", "collaborators", List.of()));

        Respuesta respuesta = escritor.ejecutar(new AddImplementor(), Map.of("role", "Condicion", "class", "SiCeroOtra",
                "implementations", List.of(Map.of("selector", "cumpleEn", "body", "return cpu.aEsCero(false);"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "PARAMETERIZABLE_CLONES");
    }

    @Test
    void laRedefinicionQueDejaLaClaseListaParaLaSalidaSeAceptaConLaDeudaComoSenal() {
        Respuesta respuesta = redefinir("SiempreA", "return cpu.aEsCero(true);");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.lista("signals")).anyMatch(senal -> "PARAMETERIZABLE_CLONES".equals(senal.get("rule")));
    }
}
