package com.github.fpetrola.ooprot.rules.naming;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

class NamingTest {

    @TempDir
    Path raiz;

    private final Naming regla = new Naming(DominioDePrueba.PERFIL);

    // --- rechazo: sustantivos de servicio, en inglés y en español ---

    @ParameterizedTest
    @ValueSource(strings = {"CarritoService", "GestorManager", "CarritoImpl", "CarritoHelper", "PagoUtil", "CarritoDTO",
        "ClienteData", "CarritoGestor"})
    void rechazaUnSufijoProhibido(String nombre) {
        assertThat(codigos(violaciones(nombre, conceptoLlamado(nombre)))).containsExactly("NAMING/FORBIDDEN_SUFFIX");
    }

    @ParameterizedTest
    @ValueSource(strings = {"GestorDeCarritos", "AyudanteDePagos", "ManejadorDePagos"})
    void rechazaUnPrefijoProhibido(String nombre) {
        assertThat(codigos(violaciones(nombre, conceptoLlamado(nombre)))).containsExactly("NAMING/FORBIDDEN_PREFIX");
    }

    // --- revisión de la Fase 3 (E-066, E-067): léxico simétrico, normalizado, sin homoglifos ---

    @ParameterizedTest
    @ValueSource(strings = {"CarritoServices", "CarritoService2", "CARRITOSERVICE", "CarritoServicio",
        "CarritoDatos", "CarritoUtilidades", "CarritoSvc", "CarritoMgr", "CarritoRepository", "CarritoFacade", "CarritoBean",
        "CarritoEntity", "CarritoBO", "CarritoTO", "CarritoWrapper", "CarritoLogic", "CarritoHandler",
        "CarritoGerenciador", "CarritoGestores", "Carrito_Service", "NivelDeServicio", "ClienteDatos", "CarritoInfo"})
    void rechazaLasVariantesDeUnSufijoProhibido(String nombre) {
        assertThat(codigos(violaciones(nombre, conceptoLlamado(nombre)))).containsExactly("NAMING/FORBIDDEN_SUFFIX");
    }

    @ParameterizedTest
    @ValueSource(strings = {"HelperCarrito", "ManagerDeCarrito", "GerenciadorDeCarrito", "ImplCarrito"})
    void cadaPalabraProhibidaValeComoPrefijo(String nombre) {
        assertThat(codigos(violaciones(nombre, conceptoLlamado(nombre)))).containsExactly("NAMING/FORBIDDEN_PREFIX");
    }

    @ParameterizedTest
    @ValueSource(strings = {"CarritoManagerDeCobro", "CarritoHandlerDeCobro", "LibroHelperVenta"})
    void yComoPalabraInterna(String nombre) {
        assertThat(codigos(violaciones(nombre, conceptoLlamado(nombre)))).containsExactly("NAMING/FORBIDDEN_WORD");
    }

    /**
     * Decisión provisoria de la re-revisión de la Fase 3 (P-17): {@code Servicio}, {@code Datos},
     * {@code Info} y {@code Utilidad} son también sustantivos del dominio y solo cuentan como sufijo; las
     * palabras pegadas necesitan límite camelCase; el plural no se quita de una palabra conocida.
     */
    @ParameterizedTest
    @ValueSource(strings = {"Servicio", "Service", "ServiceLevel", "ServicioDeCobro", "DatosDelCliente", "LibroDatosVenta",
        "InfoDeEnvio", "Utilidad", "UtilidadNeta", "Identity", "ShipChandler", "Biodigestor", "Microprocesador",
        "Selfservice", "Carritoservice", "UtilesEscolares", "PrecioBase", "Base"})
    void aceptaLosSustantivosDelDominioQueTambienEstanEnElLexico(String nombre) {
        assertThat(violaciones(nombre, conceptoLlamado(nombre))).isEmpty();
    }

    @Test
    void unNombreAprobadoEnLaConfigNoSeRechaza() {
        RuleSettings conAprobados = RuleSettings.from(tools.jackson.databind.json.JsonMapper.builder().build()
                .valueToTree(Map.of("naming", Map.of("approvedNames", List.of("AccountManager")))));
        assertThat(DominioDePrueba.con(raiz, Map.of("AccountManager", conceptoLlamado("AccountManager")))
                .violaciones("AccountManager", new Naming(conAprobados))).isEmpty();
        assertThat(codigos(violaciones("AccountManager", conceptoLlamado("AccountManager"))))
                .containsExactly("NAMING/FORBIDDEN_SUFFIX");
    }

    /** Un enum local reubicado por el analizador (D-052) se juzga por su nombre escrito, sin el sufijo único. */
    @Test
    void unEnumLocalSeJuzgaPorSuNombreEscrito() {
        assertThat(codigos(violaciones("Cajero", """
                /** Cobra los carritos. */
                public class Cajero {
                    public int cobrar() {
                        enum CarritoService { A }
                        return CarritoService.A.ordinal();
                    }
                }
                """))).containsExactly("NAMING/FORBIDDEN_SUFFIX");
    }

    @Test
    void rechazaUnNombreQueMezclaEscrituras() {
        String nombre = "Carrito\u0421aja";
        assertThat(codigos(violaciones(nombre, conceptoLlamado(nombre)))).containsExactly("NAMING/MIXED_SCRIPT");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Hace su trabajo.", "Maneja la lógica del negocio.", "Clase de objeto."})
    void rechazaUnaResponsabilidadGenerica(String responsabilidad) {
        assertThat(codigos(violaciones("Cajero", "/** " + responsabilidad + " */\npublic class Cajero {\n}\n")))
                .containsExactly("NAMING/GENERIC_RESPONSIBILITY");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Cobra los carritos y registra las ventas.", "Cobra los carritos e incluso factura.",
        "Calcula el total y envía la factura.", "Calcula el total y lo envía.", "Knows the price and sends the invoice.",
        "Calcula el total y la envía al cliente.", "Arma el pedido y las reserva a nombre del cliente."})
    void rechazaLosConectoresAmpliados(String responsabilidad) {
        assertThat(codigos(violaciones("Cajero", "/** " + responsabilidad + " */\npublic class Cajero {\n}\n")))
                .containsExactly("NAMING/CONNECTOR");
    }

    /** Un conector de una palabra solo cuenta si une dos verbos de responsabilidad: si no, es una enumeración. */
    @ParameterizedTest
    @ValueSource(strings = {"Conoce el nombre y el apellido de un cliente.", "Registra cada compra y venta de la sucursal.",
        "Conoce padres e hijos de una familia.", "Knows the name and address of a customer.",
        // arrastre de la Fase 3: un sustantivo homógrafo de un verbo después de "y la"
        "Calcula el total y la factura.", "Conoce el precio y la reserva de cada libro.",
        "Conoce la carga y la entrega de un camion.", "Calcula el subtotal y la suma de impuestos."})
    void unaEnumeracionConYNoEsUnConector(String responsabilidad) {
        assertThat(violaciones("Cajero", "/** " + responsabilidad + " */\npublic class Cajero {\n}\n")).isEmpty();
    }

    @Test
    void elPuntoYComaSonDosOraciones() {
        assertThat(codigos(violaciones("Cajero", "/** Cobra los carritos; factura las ventas. */\npublic class Cajero {\n}\n")))
                .containsExactly("NAMING/MULTIPLE_SENTENCES");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Recuerda las ventas (p. ej. las del día) de una sucursal.",
        "Recuerda las ventas de la sucursal No. 5 de la Av. Corrientes.", "Atiende al Sr. Pérez, al Dr. Gómez, etc.",
        "Guarda los libros de J. R. Tolkien."})
    void lasAbreviaturasNoTerminanLaOracion(String responsabilidad) {
        assertThat(violaciones("Cajero", "/** " + responsabilidad + " */\npublic class Cajero {\n}\n")).isEmpty();
    }

    @Test
    void unConceptoAnidadoTambienDeclaraSuResponsabilidad() {
        assertThat(enMiembros(violaciones("Carrito", """
                /** Junta libros. */
                public class Carrito {
                    static class Renglon {
                        private Libro libro;
                    }
                }
                """))).containsExactly("EMPTY_RESPONSIBILITY@Renglon");
    }

    @Test
    void rechazaElPrefijoIDeUnaInterfaz() {
        List<Violation> violaciones = violaciones("ICarrito", """
                /** Junta libros. */
                public interface ICarrito {
                    void agregar(Libro libro);
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("NAMING/INTERFACE_PREFIX");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("Carrito");
    }

    @Test
    void rechazaUnTipoAnidadoConNombreDeServicio() {
        List<Violation> violaciones = violaciones("Carrito", """
                /** Junta libros. */
                public class Carrito {
                    static class CalculoHelper {
                    }
                }
                """);

        assertThat(enMiembros(violaciones)).containsExactly("FORBIDDEN_SUFFIX@CalculoHelper",
                "EMPTY_RESPONSIBILITY@CalculoHelper");
    }

    // --- rechazo: responsabilidad vacía, doble o larga ---

    @Test
    void rechazaUnConceptoOUnRolSinResponsabilidad() {
        assertThat(codigos(violaciones("Cajero", "public class Cajero {\n}\n")))
                .containsExactly("NAMING/EMPTY_RESPONSIBILITY");
        assertThat(codigos(violaciones("MedioDePago", "public interface MedioDePago {\n}\n")))
                .containsExactly("NAMING/EMPTY_RESPONSIBILITY");
    }

    @Test
    void rechazaUnaResponsabilidadDeMasDeUnaOracion() {
        assertThat(codigos(violaciones("Cajero", """
                /**
                 * Cobra los carritos. Lleva la cuenta de las ventas del día.
                 */
                public class Cajero {
                }
                """))).containsExactly("NAMING/MULTIPLE_SENTENCES");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Cobra los carritos y además registra las ventas.", "Cobra los carritos, también factura.",
        "Charges carts and also logs sales.", "Cobra los carritos, asimismo factura."})
    void rechazaUnaResponsabilidadConConectores(String responsabilidad) {
        assertThat(codigos(violaciones("Cajero", "/** " + responsabilidad + " */\npublic class Cajero {\n}\n")))
                .containsExactly("NAMING/CONNECTOR");
    }

    @Test
    void rechazaUnaResponsabilidadLarga() {
        String larga = "Cobra " + "cada uno de los carritos ".repeat(6) + "que llegan.";

        assertThat(codigos(violaciones("Cajero", "/** " + larga + " */\npublic class Cajero {\n}\n")))
                .containsExactly("NAMING/TOO_LONG");
    }

    // --- casos legítimos vecinos ---

    @ParameterizedTest
    @ValueSource(strings = {"Cajero", "Catalogo", "Informe", "Metadata", "Procesamiento", "Gestoria", "Candidata",
        "Tobogan", "Basamento", "PasoAPaso", "EntradaToLista", "Bodega"})
    void aceptaSustantivosDelDominio(String nombre) {
        assertThat(violaciones(nombre, conceptoLlamado(nombre))).isEmpty();
    }

    @Test
    void aceptaUnaSiglaQueEmpiezaConI() {
        assertThat(violaciones("IVA", """
                /** Calcula el impuesto al valor agregado de un precio. */
                public interface IVA {
                    Dinero sobre(Dinero precio);
                }
                """)).isEmpty();
    }

    @Test
    void unValueObjectNoNecesitaResponsabilidad() {
        assertThat(violaciones("Dinero", """
                public record Dinero(java.math.BigDecimal monto) {
                    public Dinero sumar(Dinero otro) {
                        return new Dinero(monto.add(otro.monto));
                    }
                }
                """)).isEmpty();
    }

    @Test
    void unNumeroDecimalNoCortaLaOracion() {
        assertThat(violaciones("Cajero", "/** Cobra con un recargo de 1.5 por ciento. */\npublic class Cajero {\n}\n"))
                .isEmpty();
    }

    // --- evasión más barata (E-006): el sustantivo neutro pasa NAMING; lo ataca STATELESS_CONCEPT (Fase 8) ---

    @Test
    void elServicioRenombradoConUnSustantivoNeutroPasaNamingYQuedaParaLaFase8() {
        assertThat(violaciones("Cobranza", conceptoLlamado("Cobranza"))).isEmpty();
    }

    private static String conceptoLlamado(String nombre) {
        return "/** Atiende a los clientes de la librería. */\npublic class " + nombre + " {\n}\n";
    }

    private List<Violation> violaciones(String clase, String codigo) {
        return DominioDePrueba.con(raiz, Map.of(clase, codigo)).violaciones(clase, regla);
    }
}
