package com.github.fpetrola.ooprot.operation.polymorphism;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code defineRole} (Fase 9): crea un rol (interfaz) con su responsabilidad y sus mensajes. Un puerto solo se crea si
 * está aprobado en {@code roles.approvedPorts}; el nombre lo juzga {@code NAMING} (sin prefijo {@code I} ni sufijo
 * {@code Impl}) y los selectores {@code RESERVED_SELECTOR}; un rol sin mensajes, o con un mensaje que es un dato suelto,
 * no se crea.
 */
class DefineRoleTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    private void abrir(String config) throws IOException {
        new Dominios(raiz).con("roles");
        if (config != null) {
            Files.createDirectories(raiz.resolve(".oop-protocol"));
            Files.writeString(raiz.resolve(".oop-protocol/config.json"), config);
        }
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    private Respuesta rol(Map<String, Object> argumentos) {
        return escritor.ejecutar(new DefineRole(), argumentos);
    }

    private static Object subcodigo(Respuesta respuesta) {
        return respuesta.lista("violations").getFirst().get("subcode");
    }

    private static Map<String, Object> mensaje(String selector, List<Object> params, String retorno) {
        return Map.of("selector", selector, "params", params, "returnType", retorno);
    }

    @Test
    void creaLaInterfazConSuResponsabilidadYSusMensajes() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "EstadoEnvio", "responsibility", "Decide qué puede pasarle a un envío.",
                "messages", List.of(mensaje("siguiente", List.of(), "EstadoEnvio"),
                        mensaje("cobrarCon", List.of(Map.of("name", "tarifa", "type", "Dinero")), "Dinero"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/EstadoEnvio.java"));
        String fuente = escritor.fuente("EstadoEnvio");
        assertThat(fuente).contains("public interface EstadoEnvio {", "Decide qué puede pasarle a un envío.",
                "EstadoEnvio siguiente();", "Dinero cobrarCon(Dinero tarifa);");
        assertThat(fuente).doesNotContain("public EstadoEnvio siguiente", "default", "static");
    }

    @Test
    void unParametroDadoSoloPorSuTipoTomaElNombreDelTipo() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Promocion", "responsibility", "Rebaja el total de un carrito.",
                "messages", List.of(mensaje("aplicarA", List.of("Carrito"), "Dinero"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Promocion")).contains("Dinero aplicarA(Carrito carrito);");
    }

    @Test
    void unPuertoAprobadoSeCreaConMenosDeDosImplementadores() throws IOException {
        abrir("{\"roles\": {\"approvedPorts\": [\"Reloj\"]}}");

        Respuesta respuesta = rol(Map.of("name", "Reloj", "responsibility", "Da la hora actual.", "port", true,
                "messages", List.of(mensaje("ahora", List.of(), "Instant"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Reloj")).contains("import java.time.Instant;", "Instant ahora();");
    }

    @Test
    void unPuertoNoAprobadoRespondePortNotApprovedSinEscribir() throws IOException {
        abrir(null);
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = rol(Map.of("name", "Reloj", "responsibility", "Da la hora actual.", "port", true,
                "messages", List.of(mensaje("ahora", List.of(), "Instant"))));

        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "PORT_NOT_APPROVED");
        assertThat(String.valueOf(respuesta.campos().get("required"))).contains("roles.approvedPorts", "escalate");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void unRolAprobadoComoPuertoTambienSePuedeCrearSinMarcarlo() throws IOException {
        abrir("{\"roles\": {\"approvedPorts\": [\"Reloj\"]}}");

        Respuesta respuesta = rol(Map.of("name", "Reloj", "responsibility", "Da la hora actual.",
                "messages", List.of(mensaje("ahora", List.of(), "Instant"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    @ParameterizedTest
    @ValueSource(strings = {"IMedioDePago", "MedioDePagoImpl", "MedioDePagoService"})
    void elNombreLoJuzgaNaming(String nombre) throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", nombre, "responsibility", "Paga una compra.",
                "messages", List.of(mensaje("pagar", List.of("Dinero"), "boolean"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "NAMING");
    }

    @Test
    void unSelectorReservadoLoRechazaReservedSelector() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Etiquetado", "responsibility", "Nombra lo que se vende.",
                "messages", List.of(mensaje("getNombre", List.of(), "Dinero"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "RESERVED_SELECTOR");
    }

    /** E-104: un rol marcador (sin mensajes) no dice qué saben hacer sus implementadores. */
    @Test
    void unRolSinMensajesEsEntradaInvalida() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Pagable", "responsibility", "Marca lo que se puede pagar.",
                "messages", List.of()));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "INVALID_INPUT");
        assertThat(subcodigo(respuesta)).isEqualTo("MARKER_ROLE");
    }

    /** E-106: un mensaje sin parámetros que devuelve un dato suelto es un getter que cada implementador contesta. */
    @ParameterizedTest
    @ValueSource(strings = {"nombre|String", "codigo|int", "recargo|BigDecimal", "inicial|char", "orden|Integer",
            // E-110: el tipo se mira por su forma, no por el texto
            "tasa|java.lang.Double", "etiqueta|Optional<String>", "etiquetas|List<String>", "marcas|boolean[]",
            "vencimiento|java.time.LocalDate", "vence|LocalDate", "clave|Comparable<?>", "medios|List<Dinero>",
            "precio|Optional<Dinero>", "cuando|java.time.Instant"})
    void unMensajeQueSoloDevuelveUnDatoSueltoNoEsDeUnRol(String caso) throws IOException {
        abrir(null);
        String[] partes = caso.split("\\|");

        Respuesta respuesta = rol(Map.of("name", "TipoDePago", "responsibility", "Paga una compra.",
                "messages", List.of(mensaje(partes[0], List.of(), partes[1]))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("ROLE_ACCESSOR");
    }

    @Test
    void unMensajeConParametrosOQueDevuelveUnObjetoDelDominioOUnBooleanoSiEsDeUnRol() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Promocion", "responsibility", "Rebaja el total de un carrito.",
                "messages", List.of(mensaje("aplicarA", List.of("Dinero"), "Dinero"),
                        mensaje("vigente", List.of(), "boolean"), mensaje("rebaja", List.of(), "Dinero"),
                        mensaje("puntosPor", List.of("Dinero"), "int"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    /** E-110: devolver el propio rol (la transición de State) o un booleano envuelto sigue siendo de un rol. */
    @Test
    void devolverElPropioRolOUnBooleanoEnvueltoEsDeUnRol() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "EstadoDeCobro", "responsibility", "Decide cómo sigue un cobro.",
                "messages", List.of(mensaje("siguiente", List.of(), "EstadoDeCobro"),
                        mensaje("cerrado", List.of(), "Boolean"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    @Test
    void dosMensajesConElMismoSelectorSonEntradaInvalida() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Promocion", "responsibility", "Rebaja el total de un carrito.",
                "messages", List.of(mensaje("aplicarA", List.of("Dinero"), "Dinero"),
                        mensaje("aplicarA", List.of("Dinero", "Carrito"), "Dinero"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unNombreQueYaExisteEsClassExists() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Tarjeta", "responsibility", "Paga una compra.",
                "messages", List.of(mensaje("pagar", List.of("Dinero"), "boolean"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED")
                ;
        assertThat(subcodigo(respuesta)).isEqualTo("CLASS_EXISTS");
    }

    @Test
    void laResponsabilidadLaJuzgaNaming() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Promocion", "responsibility", "Rebaja el total y además avisa al cliente.",
                "messages", List.of(mensaje("aplicarA", List.of("Dinero"), "Dinero"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "NAMING");
    }

    @Test
    void unTipoQueNoExisteEsCompileFailed() throws IOException {
        abrir(null);

        Respuesta respuesta = rol(Map.of("name", "Promocion", "responsibility", "Rebaja el total de un carrito.",
                "messages", List.of(mensaje("aplicarA", List.of("Pedido"), "Dinero"))));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "COMPILE_FAILED");
    }
}
