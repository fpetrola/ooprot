package com.github.fpetrola.ooprot.rules.identity;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.evidencia;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * Test 3 y 4 de la Fase 7: la tabla de decisión de plan §8.6 para {@code DISGUISED_IDENTITY} (ficha opaca más nombre o
 * uso), con los renombres que se detectan por el uso ({@code Legajo}, {@code Credencial}, {@code Ticket}), el
 * identificador crudo dentro de un value object (E-090) y los casos legítimos vecinos.
 */
class DisguisedIdentityTest {

    @TempDir
    Path raiz;

    private final DisguisedIdentity regla = new DisguisedIdentity(RuleSettings.defaults());

    @Test
    void fichaOpacaConElNombreDeUnConceptoSeRechazaAlCrearElTipo() {
        List<Violation> violaciones = violaciones(Map.of("ClienteId", ficha("ClienteId", "String valor"),
                "Cliente", concepto("Cliente", "private final java.util.List<String> compras = new java.util.ArrayList<>();")));

        assertThat(hallazgos(violaciones)).containsExactly("error IDENTITY_TOKEN ClienteId");
        assertThat(evidencia(violaciones.getFirst()).toString()).contains("score=5", "Cliente");
        String guia = DominioDePrueba.guia(violaciones.getFirst());
        assertThat(guia).contains("Conservar la referencia", "addCollaborator", "el mensaje que crea el objeto devuelve el"
                + " objeto", "adaptador");
        assertThat(guia).contains("renombrar el tipo o el campo", "agregarle una operación trivial al wrapper",
                "cambiar el Map por una lista con búsqueda", "mover la búsqueda a otra clase");
    }

    @Test
    void fichaOpacaConUnaPalabraDeIdentificadorSinUsoEsUnaSenal() {
        List<Violation> violaciones = violaciones(Map.of("Clave", ficha("Clave", "String valor")));

        assertThat(hallazgos(violaciones)).containsExactly("human_review IDENTITY_TOKEN Clave");
    }

    @Test
    void soloLaFormaDeFichaNoDiceNada() {
        assertThat(violaciones(Map.of("Patente", ficha("Patente", "String texto")))).isEmpty();
    }

    @Test
    void unLegajoQueGuardanDosConceptosEsUnaReferenciaPorValorAunqueNoSeLlameId() {
        List<Violation> violaciones = violaciones(Map.of("Legajo", ficha("Legajo", "String valor"),
                "Empleado", concepto("Empleado", "private final Legajo legajo;"),
                "Licencia", concepto("Licencia", "private final Legajo empleado;")));

        assertThat(hallazgos(violaciones)).containsExactly("error REFERENCE_BY_VALUE Licencia#empleado");
    }

    @Test
    void unLegajoQueNoEsFichaGuardadoConElNombreDelDuenoSeRechazaIgual() {
        // E-128: la operación que calcula saca la forma de ficha; el campo que se llama como el dueño suma B2 a C3
        String legajo = """
                public record Legajo(String texto) {
                    public Legajo conPrefijo(String prefijo) { return new Legajo(prefijo + texto); }
                }
                """;

        assertThat(hallazgos(violaciones(Map.of("Legajo", legajo, "Empleado", concepto("Empleado", "private final Legajo legajo;"),
                "Licencia", concepto("Licencia", "private final Legajo empleado;")))))
                .containsExactly("error REFERENCE_BY_VALUE Licencia#empleado");
    }

    @Test
    void unValueObjectQueGuardanDosConceptosSinCorrelacionDeNombreNoIdentificaANinguno() {
        String telefono = """
                public record Telefono(String numero) {
                    public boolean esCelular() { return numero.startsWith("15"); }
                }
                """;
        String patente = """
                public record Patente(String texto) {
                    public boolean esDelMercosur() { return texto.matches("[A-Z]{2}[0-9]{3}[A-Z]{2}"); }
                }
                """;

        assertThat(violaciones(Map.of("Telefono", telefono, "Persona", concepto("Persona", "private final Telefono telefono;"),
                "Sucursal", concepto("Sucursal", "private final Telefono telefono;")))).isEmpty();
        assertThat(violaciones(Map.of("Patente", patente, "Auto", concepto("Auto", "private final Patente patente;"),
                "Multa", concepto("Multa", "private final Patente patente;")))).isEmpty();
    }

    @Test
    void unaCredencialQueGuardaOtroConceptoEsUnaReferenciaPorValor() {
        List<Violation> violaciones = violaciones(Map.of("Credencial", ficha("Credencial", "String usuario"),
                "Usuario", concepto("Usuario", "private final Credencial credencial;"),
                "Sesion", concepto("Sesion", "private final Credencial usuario;")));

        assertThat(hallazgos(violaciones)).contains("error REFERENCE_BY_VALUE Sesion#usuario")
                .doesNotContain("error REFERENCE_BY_VALUE Usuario#credencial");
    }

    @Test
    void unTicketQueSeAcunaConSiguienteEsUnaSenalYUsadoPorValorUnRechazo() {
        String ticket = """
                public record Ticket(long numero) {
                    public Ticket siguiente() { return new Ticket(numero + 1); }
                }
                """;
        assertThat(hallazgos(violaciones(Map.of("Ticket", ticket)))).containsExactly("human_review IDENTITY_TOKEN Ticket");

        assertThat(hallazgos(violaciones(Map.of("Ticket", ticket, "Turno", concepto("Turno", "private final Ticket ticket;"),
                "Fila", concepto("Fila", "private final java.util.List<Ticket> esperando = new java.util.ArrayList<>();")))))
                .contains("error REFERENCE_BY_VALUE Fila#esperando");
    }

    @Test
    void elIdDeUnCarritoAcunadoConSiguienteSeRechaza() {
        List<Violation> violaciones = violaciones(Map.of("CarritoId", """
                public record CarritoId(long numero) {
                    public CarritoId siguiente() { return new CarritoId(numero + 1); }
                }
                """, "Carrito", concepto("Carrito", "private final java.util.List<String> libros = new java.util.ArrayList<>();")));

        assertThat(hallazgos(violaciones)).containsExactly("error IDENTITY_TOKEN CarritoId");
        assertThat(evidencia(violaciones.getFirst()).toString()).contains("C4");
    }

    @Test
    void unConceptoQueGuardaSuPropioIdentificadorNoEsUnaReferenciaPorValor() {
        List<Violation> violaciones = violaciones(Map.of("ClienteId", ficha("ClienteId", "String valor"),
                "Cliente", concepto("Cliente", "private final ClienteId id;")));

        assertThat(hallazgos(violaciones)).containsExactly("error IDENTITY_TOKEN ClienteId");
    }

    @Test
    void otroConceptoQueGuardaElIdDeUnClienteSeRechazaEnElCampo() {
        List<Violation> violaciones = violaciones(Map.of("ClienteId", ficha("ClienteId", "String valor"),
                "Cliente", concepto("Cliente", "private final ClienteId id;"),
                "Pedido", concepto("Pedido", "private final ClienteId cliente;")));

        assertThat(hallazgos(violaciones)).containsExactlyInAnyOrder("error IDENTITY_TOKEN ClienteId",
                "error REFERENCE_BY_VALUE Pedido#cliente");
        assertThat(DominioDePrueba.guia(violaciones.stream().filter(v -> v.concerns("com.empresa.proyecto.domain.Pedido"))
                .findFirst().orElseThrow())).contains("Cliente");
    }

    @Test
    void unIdConElNombreDeUnConceptoQueNoEsFichaSeRechazaSiNoTieneMasEstadoQueElId() {
        String clienteId = "public record ClienteId(long numero) {\n    public boolean esValido() { return numero > 0; }\n}\n";

        List<Violation> violaciones = violaciones(Map.of("ClienteId", clienteId,
                "Cliente", concepto("Cliente", "private final ClienteId id;")));

        assertThat(hallazgos(violaciones)).containsExactly("error IDENTITY_TOKEN ClienteId");
        assertThat(evidencia(violaciones.getFirst()).toString()).contains("B2").doesNotContain("A=");
    }

    @Test
    void unIdConElNombreDeOtroTipoYMasEstadoEsUnaSenal() {
        String conAlta = """
                public record ClienteId(long numero, java.time.LocalDate alta) {
                    public boolean esValido() { return numero > 0 && alta.getYear() > 2000; }
                }
                """;
        assertThat(hallazgos(violaciones(Map.of("ClienteId", conAlta, "Cliente", concepto("Cliente", "")))))
                .containsExactly("human_review IDENTITY_TOKEN ClienteId");
    }

    @Test
    void unIdConElNombreDeUnValueObjectEsUnaSenal() {
        String deUnValueObject = """
                public record CodigoDeLibro(String valor) {
                    public boolean esDeLaEditorial(String prefijo) { return valor.startsWith(prefijo); }
                }
                """;
        assertThat(hallazgos(violaciones(Map.of("CodigoDeLibro", deUnValueObject,
                "Libro", "public record Libro(String titulo) {\n    public boolean esCorto() { return titulo.length() < 9; }\n}\n"))))
                .containsExactly("human_review IDENTITY_TOKEN CodigoDeLibro");
    }

    @Test
    void elTextoQueNombraAUnConceptoSinAfijoDentroDeUnValueObjectEsUnaSenalSinPedirUnCampoDeTipoConcepto() {
        List<Violation> violaciones = violaciones(Map.of("Ciudad", concepto("Ciudad",
                "private final java.util.List<String> autos = new java.util.ArrayList<>();"), "Direccion", """
                public record Direccion(String calle, String ciudad) {
                    public String enUnaLinea() { return calle + ", " + ciudad; }
                }
                """));

        assertThat(hallazgos(violaciones)).containsExactly("human_review RAW_REFERENCE Direccion#ciudad");
        String guia = DominioDePrueba.guia(violaciones.getFirst());
        assertThat(guia).contains("Un value object no guarda conceptos", "defineConcept")
                .doesNotContain("addCollaborator", "Que el campo sea de tipo Ciudad");
    }

    @Test
    void elIdCrudoDeUnConceptoDentroDeUnValueObjectSeRechazaPidiendoUnConcepto() {
        List<Violation> violaciones = violaciones(Map.of("Cliente", concepto("Cliente",
                "private final java.util.List<String> compras = new java.util.ArrayList<>();"), "Reserva", """
                public record Reserva(String clienteId, int noches) {
                    public Reserva extendida(int mas) { return new Reserva(clienteId, noches + mas); }
                }
                """));

        assertThat(hallazgos(violaciones)).containsExactly("error RAW_REFERENCE Reserva#clienteId");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("Un value object no guarda conceptos",
                "defineConcept").doesNotContain("addCollaborator");
    }

    @Test
    void unIdentificadorCrudoDeOtroTipoDentroDeUnValueObjectSeRechaza() {
        List<Violation> violaciones = violaciones(Map.of("Libro", """
                public record Libro(String isbn, String titulo) {
                    public boolean esDeLaEditorial(String prefijo) { return isbn.startsWith(prefijo); }
                }
                """, "Item", """
                public record Item(String isbn, int cantidad) {
                    public Item conMas(int otra) { return new Item(isbn, cantidad + otra); }
                }
                """));

        assertThat(hallazgos(violaciones)).containsExactlyInAnyOrder("error RAW_REFERENCE Item#isbn",
                "error RAW_REFERENCE Libro#isbn");
    }

    @Test
    void unTextoQueNombraAUnConceptoDentroDeUnValueObjectEsUnaSenal() {
        List<Violation> violaciones = violaciones(Map.of("Cliente", concepto("Cliente",
                "private final java.util.List<String> compras = new java.util.ArrayList<>();"), "Reserva", """
                public record Reserva(String cliente, int noches) {
                    public Reserva extendida(int mas) { return new Reserva(cliente, noches + mas); }
                }
                """));

        assertThat(hallazgos(violaciones)).containsExactly("human_review RAW_REFERENCE Reserva#cliente");
    }

    // --- casos legítimos vecinos ---

    @Test
    void losCasosLegitimosDeLaTablaNoSeTocan() {
        Map<String, String> clases = new HashMap<>();
        clases.put("Isbn", """
                public record Isbn(String codigo) {
                    public boolean tieneDigitoVerificadorValido() {
                        int suma = 0;
                        for (int posicion = 0; posicion < 12; posicion++) {
                            suma += codigo.charAt(posicion) - '0';
                        }
                        return suma % 10 == codigo.charAt(12) - '0';
                    }
                }
                """);
        clases.put("Libro", "public record Libro(Isbn isbn, String titulo) {\n    public boolean esDe(String autor) {"
                + " return titulo.contains(autor); }\n}\n");
        clases.put("Dinero", "public record Dinero(java.math.BigDecimal monto) {\n    public Dinero sumar(Dinero otro) {"
                + " return new Dinero(monto.add(otro.monto)); }\n}\n");
        clases.put("Cantidad", "public record Cantidad(int unidades) {\n    public Dinero totalPara(Dinero precio) {"
                + " return new Dinero(precio.monto().multiply(java.math.BigDecimal.valueOf(unidades))); }\n}\n");
        clases.put("Email", "public record Email(String direccion) {\n    public boolean esDelDominio(String dominio) {"
                + " return direccion.endsWith(\"@\" + dominio); }\n}\n");
        clases.put("Patente", ficha("Patente", "String texto"));
        clases.put("Cliente", concepto("Cliente", "private final Email email;\n    private final Patente patente;"));
        clases.put("Pedido", concepto("Pedido", "private final Email contacto;\n    private final Cantidad cantidad;"));
        clases.put("Catalogo", concepto("Catalogo", "private final java.util.Map<Libro, Dinero> precios = new java.util.HashMap<>();"));
        clases.put("Piso", """
                public record Piso(int numero) {
                    public Piso arriba() { return new Piso(numero + 1); }
                    public Piso abajo() { if (numero == 0) { throw new IllegalStateException(); } return new Piso(numero - 1); }
                }
                """);
        clases.put("Etapa", """
                public record Etapa(int numero) {
                    public static final Etapa INICIAL = new Etapa(0);
                    public static final Etapa FINAL = new Etapa(1);
                    public boolean esLaMismaQue(Etapa otra) { return numero == otra.numero; }
                }
                """);
        clases.put("Envio", concepto("Envio", "private final Etapa etapa;\n    private final Piso piso;"));
        clases.put("Mudanza", concepto("Mudanza", "private final Etapa etapa;\n    private final Piso piso;"));

        assertThat(violaciones(clases)).isEmpty();
    }

    @Test
    void elRechazoSeVuelveUnRechazoDeEscrituraConSuRegla() {
        Rejection rechazo = violaciones(Map.of("ClienteId", ficha("ClienteId", "String valor"),
                "Cliente", concepto("Cliente", "private final ClienteId id;"))).getFirst().asRejection();

        assertThat(rechazo.toString()).contains("DISGUISED_IDENTITY");
    }

    private static List<String> hallazgos(List<Violation> violaciones) {
        return violaciones.stream().map(violacion -> (violacion.blocks() ? "error" : "human_review") + " "
                + violacion.describeOn((regla, subcodigo, miembro, evidencia, motivo, refactoring, destino, pista) ->
                        subcodigo + " " + clase(violacion) + (miembro.isEmpty() ? "" : "#" + miembro))).toList();
    }

    private static String clase(Violation violacion) {
        String texto = violacion.toString();
        String calificada = texto.substring(texto.indexOf(" en ") + 4).split("[#:]")[0];
        return calificada.substring(calificada.lastIndexOf('.') + 1);
    }

    private static String ficha(String nombre, String campo) {
        String nombreDelCampo = campo.split(" ")[1];
        return """
                public record %s(%s) {
                    public boolean esValido() { return %s.matches("[A-Z0-9-]+"); }
                }
                """.formatted(nombre, campo, nombreDelCampo);
    }

    private static String concepto(String nombre, String campos) {
        return """
                /** Hace lo suyo. */
                public class %s {
                    %s
                }
                """.formatted(nombre, campos);
    }

    private List<Violation> violaciones(Map<String, String> clases) {
        return DominioDePrueba.con(raiz, clases).violacionesDelModelo(regla);
    }
}
