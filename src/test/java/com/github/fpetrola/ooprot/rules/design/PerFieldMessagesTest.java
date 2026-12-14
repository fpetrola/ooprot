package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** {@code PER_FIELD_MESSAGES} (D-164, tramo 12e, E-172): un mensaje por campo, como señal (P-37 (a)). */
class PerFieldMessagesTest {

    @TempDir
    Path raiz;

    private List<Violation> violaciones(String mensajes) {
        String cpu = "/** Ejecuta. */\npublic final class Cpu {\n    private int a;\n    private int b;\n    private int pc;\n"
                + "    private int fetch() { pc = pc + 1; return pc; }\n" + mensajes + "}\n";
        return DominioDePrueba.con(raiz, Map.of("Cpu", cpu)).violaciones("Cpu", new PerFieldMessages());
    }

    @Test
    void senalaLosMensajesQueSoloDifierenEnElCampoQueNombran() {
        List<Violation> violaciones = violaciones("    public void loadAImmediate() { a = fetch(); }\n"
                + "    public void loadBImmediate() { b = fetch(); }\n    public void reiniciarA() { this.a = 0; }\n"
                + "    public void reiniciarB() { this.b = 0; }\n");

        assertThat(enMiembros(violaciones)).containsExactly("@loadAImmediate/0", "@reiniciarA/0");
        assertThat(violaciones).noneMatch(Violation::blocks);
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("redefineMessage", "removeMethod");
    }

    @Test
    void noSenalaCuerposQueDifierenEnAlgoMasNiNombresDeUnSoloSegmentoNiSegmentosQueNoSonCampos() {
        assertThat(violaciones("    public void loadAImmediate() { a = fetch(); }\n"
                + "    public void loadBImmediate() { b = fetch() + 1; }\n"
                + "    public int a() { return a; }\n    public int b() { return b; }\n"
                + "    public void cargarUno() { a = 1; }\n    public void cargarDos() { b = 1; }\n")).isEmpty();
    }
}
