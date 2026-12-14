package com.github.fpetrola.ooprot.operation.behavior;

import static org.assertj.core.api.Assertions.assertThat;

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
 * D-156: con deuda previa en {@code error} en la clase, {@code redefineMessage} solo se aplica si la quita: el método
 * redefinido tiene que tener deuda y no quedar con ninguna; la de otros métodos sigue como deuda (no bloquea esta
 * redefinición, sí el cierre). Si el método no tiene deuda y la clase sí, {@code PRECONDITION_FAILED/PREEXISTING_DEBT}
 * con dónde está. La deuda nunca se mueve, solo se quita (E-178).
 */
class DeudaAlRedefinirTest {

    /** {@code Cajero} con la deuda solo en {@code cobrar}: un {@code instanceof} por medio de pago. */
    private static final String CAJERO_CON_UNA_DEUDA = """
            package com.empresa.proyecto.domain;

            /**
             * Cobra el total de un carrito con un medio de pago.
             */
            public final class Cajero {

                private final Dinero envio;

                public Cajero(Dinero envio) {
                    this.envio = envio;
                }

                public Dinero cobrar(Carrito carrito, MedioDePago medio) {
                    if (medio instanceof Tarjeta tarjeta) {
                        return tarjeta.conRecargo(carrito.total());
                    }
                    if (medio instanceof Efectivo) {
                        return carrito.total();
                    }
                    return carrito.total().sumar(envio);
                }

                public Dinero cotizar(Carrito carrito) {
                    return carrito.total().sumar(envio);
                }
            }
            """;

    private static final String CAJERO_SIN_DEUDA = """
            package com.empresa.proyecto.domain;

            /**
             * Cobra el total de un carrito con un medio de pago.
             */
            public final class Cajero {

                private final Dinero envio;

                public Cajero(Dinero envio) {
                    this.envio = envio;
                }

                public Dinero cobrar(Carrito carrito, MedioDePago medio) {
                    return cotizar(carrito);
                }

                public Dinero cotizar(Carrito carrito) {
                    return carrito.total().sumar(envio);
                }
            }
            """;

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void medios() {
        new Dominios(raiz).con("medios-con-condicional");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta redefinir(String metodo, String cuerpo) {
        return escritor.ejecutar(new RedefineMessage(), Map.of("class", "Cajero", "method", metodo, "body", cuerpo,
                "intent", "refactor"));
    }

    private Respuesta rechazoSinEscribir(String metodo, String cuerpo) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = redefinir(metodo, cuerpo);
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected");
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }

    @Test
    void agregarUnCasoALaCadenaConDeudaEsPreexistingDebt() {
        new Dominios(raiz).conFuente("Cajero.java", CAJERO_CON_UNA_DEUDA);

        Respuesta respuesta = rechazoSinEscribir("cobrar", """
                if (medio instanceof Tarjeta tarjeta) {
                    return tarjeta.conRecargo(carrito.total());
                }
                if (medio instanceof Efectivo) {
                    return carrito.total();
                }
                if (medio instanceof ValeDeRegalo) {
                    return carrito.total();
                }
                return carrito.total().sumar(envio);
                """);

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigos(respuesta)).containsExactly("PREEXISTING_DEBT");
    }

    @Test
    void reemplazarLaCadenaPorUnEnvioQuitaLaDeudaYSeAplica() {
        new Dominios(raiz).conFuente("Cajero.java", CAJERO_CON_UNA_DEUDA);

        Respuesta respuesta = redefinir("cobrar", "return cotizar(carrito);");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Cajero")).doesNotContain("instanceof");
    }

    @Test
    void redefinirUnMetodoSinDeudaConDeudaEnOtroEsPreexistingDebtConElMetodo() {
        new Dominios(raiz).conFuente("Cajero.java", CAJERO_CON_UNA_DEUDA);

        Respuesta respuesta = rechazoSinEscribir("cotizar", "return carrito.total();");

        assertThat(subcodigos(respuesta)).containsExactly("PREEXISTING_DEBT");
        assertThat(respuesta.lista("evidence").toString()).contains("cobrar/2");
    }

    @Test
    void quitarLaDeudaDeUnMetodoSeAplicaAunqueOtroSigaConLaSuya() {
        Respuesta respuesta = redefinir("cobrar", "return carrito.total().sumar(envio);");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.lista("signals")).as("la deuda de cotizar sigue, como señal")
                .anySatisfy(senal -> assertThat(senal.toString()).contains("cotizar/2"));
        assertThat(escritor.fuente("Cajero")).contains("case Tarjeta tarjeta");
    }

    @Test
    void redefinirUnMetodoSinDeudaParaMeterUnDespachoEsUnaViolacionNueva() {
        new Dominios(raiz).conFuente("Cajero.java", CAJERO_SIN_DEUDA);
        Respuesta aplicado = redefinir("cotizar", "return carrito.total();");
        assertThat(aplicado.campos()).as(aplicado.campos().toString()).containsEntry("status", "applied");

        Respuesta respuesta = escritor.ejecutar(new RedefineMessage(), Map.of("class", "Cajero", "method", "cobrar",
                "body", "if (medio instanceof Tarjeta tarjeta) { return tarjeta.conRecargo(carrito.total()); }"
                        + " if (medio instanceof Efectivo) { return carrito.total(); } return cotizar(carrito);",
                "intent", "change", "reason", "recargo con tarjeta"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "BODY_SUBSET");
        assertThat(respuesta.campos()).doesNotContainKey("preexisting");
    }
}
