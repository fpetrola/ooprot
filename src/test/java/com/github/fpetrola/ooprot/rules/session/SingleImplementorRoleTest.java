package com.github.fpetrola.ooprot.rules.session;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code SINGLE_IMPLEMENTOR_ROLE} (Fase 9): al cerrar la sesión, un rol tiene al menos dos implementadores en el dominio,
 * salvo que sea un puerto aprobado ({@code roles.approvedPorts}). Un rol con uno solo es una interfaz "por las dudas"
 * que tapa una clase concreta (E-103).
 */
class SingleImplementorRoleTest {

    private static final String ROL = "/** Paga una compra. */\npublic interface MedioDePago {\n    boolean admite(Dinero importe);\n}\n";
    private static final String DINERO = "/** Un monto. */\npublic final class Dinero {\n}\n";

    @TempDir
    Path raiz;

    private static String implementador(String nombre) {
        return "/** Paga de una forma. */\npublic final class " + nombre + " implements MedioDePago {\n"
                + "    public boolean admite(Dinero importe) {\n        return true;\n    }\n}\n";
    }

    @Test
    void unRolSinImplementadoresOConUnoSoloNoCierra() {
        List<Violation> sinNinguno = DominioDePrueba.con(raiz.resolve("a"), Map.of("MedioDePago", ROL, "Dinero", DINERO))
                .violacionesDelModelo(new SingleImplementorRole(List.of()));
        List<Violation> conUno = DominioDePrueba.con(raiz.resolve("b"), Map.of("MedioDePago", ROL, "Dinero", DINERO,
                "Tarjeta", implementador("Tarjeta"))).violacionesDelModelo(new SingleImplementorRole(List.of()));

        assertThat(codigos(sinNinguno)).containsExactly("SINGLE_IMPLEMENTOR_ROLE/TOO_FEW_IMPLEMENTORS");
        assertThat(codigos(conUno)).containsExactly("SINGLE_IMPLEMENTOR_ROLE/TOO_FEW_IMPLEMENTORS");
        assertThat(conUno.getFirst().concerns("com.empresa.proyecto.domain.MedioDePago")).isTrue();
        assertThat(DominioDePrueba.evidencia(conUno.getFirst()).get(1)).containsEntry("implementors", List.of("Tarjeta"));
        assertThat(DominioDePrueba.guia(conUno.getFirst())).contains("addImplementor");
    }

    @Test
    void unRolConDosImplementadoresCierra() {
        List<Violation> violaciones = DominioDePrueba.con(raiz, Map.of("MedioDePago", ROL, "Dinero", DINERO,
                "Tarjeta", implementador("Tarjeta"), "Efectivo", implementador("Efectivo")))
                .violacionesDelModelo(new SingleImplementorRole(List.of()));

        assertThat(violaciones).isEmpty();
    }

    @Test
    void unPuertoAprobadoNoNecesitaImplementadoresEnElDominio() {
        List<Violation> violaciones = DominioDePrueba.con(raiz, Map.of("MedioDePago", ROL, "Dinero", DINERO))
                .violacionesDelModelo(new SingleImplementorRole(List.of("MedioDePago")));

        assertThat(violaciones).isEmpty();
    }

    @Test
    void unaClaseOUnRecordQueImplementanCuentanYUnaSubinterfazNo() {
        List<Violation> violaciones = DominioDePrueba.con(raiz, Map.of("MedioDePago", ROL, "Dinero", DINERO,
                "Tarjeta", implementador("Tarjeta"),
                "Vale", "/** Un vale. */\npublic record Vale(int monto) implements MedioDePago {\n"
                        + "    public boolean admite(Dinero importe) {\n        return monto > 0;\n    }\n}\n",
                "Cobrable", "/** Se cobra. */\npublic interface Cobrable extends MedioDePago {\n    void cobrar();\n}\n"))
                .violacionesDelModelo(new SingleImplementorRole(List.of("Cobrable")));

        assertThat(violaciones).isEmpty();
    }
}
