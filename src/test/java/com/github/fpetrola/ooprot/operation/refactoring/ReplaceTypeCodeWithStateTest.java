package com.github.fpetrola.ooprot.operation.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code replaceTypeCodeWithState} (Fase 9b, pasos 4 a 7): la conversión a nivel de tipo de un código de tipo ordinal en
 * un rol de estado con un implementador por constante, en una sola llamada, atómica y determinista. Las tres fuentes de
 * comportamiento (métodos del código que dependen del receptor, métodos del dueño con pruebas de caso, envíos con
 * argumento constante) pasan por el especializador; lo que no se puede trasladar sin cambiar el comportamiento es
 * precondición, con todos los impedimentos juntos, y no escribe nada.
 */
class ReplaceTypeCodeWithStateTest {

    static final Map<String, String> ESTADOS = Map.of(
            "ASIGNADO", "Espera que el repartidor retire el paquete.",
            "RETIRADO", "Tiene el paquete en manos del repartidor.",
            "EN_CAMINO", "Lleva el envío hacia su destino.",
            "ENTREGADO", "Cierra el recorrido de un envío que llegó a destino.");

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    private void dominio(String nombre) {
        new Dominios(raiz).con(nombre);
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    static Map<String, Object> envios() {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("class", "Envio");
        argumentos.put("field", "estado");
        argumentos.put("stateRoleName", "EstadoEnvio");
        argumentos.put("responsibility", "Decide cómo sigue el recorrido de un envío.");
        List<Object> estados = new ArrayList<>();
        for (String constante : List.of("ASIGNADO", "RETIRADO", "EN_CAMINO", "ENTREGADO")) {
            estados.add(Map.of("constant", constante, "responsibility", ESTADOS.get(constante)));
        }
        argumentos.put("states", estados);
        return argumentos;
    }

    private static Map<String, Object> tramites(String rol) {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("class", "Tramite");
        argumentos.put("field", "fase");
        argumentos.put("stateRoleName", rol);
        argumentos.put("responsibility", "Decide qué admite un trámite según su etapa.");
        argumentos.put("states", List.of(
                Map.of("constant", "ABIERTA", "responsibility", "Admite cambios hasta que se cierra."),
                Map.of("constant", "CERRADA", "responsibility", "Espera que el trámite se archive."),
                Map.of("constant", "ARCHIVADA", "responsibility", "Guarda el trámite terminado.")));
        return argumentos;
    }

    private Respuesta reemplazar(Map<String, Object> argumentos) {
        return escritor.ejecutar(new ReplaceTypeCodeWithState(), argumentos);
    }

    private Respuesta quitarEstaEn() {
        return escritor.ejecutar(new RemoveMethod(), Map.of("class", "Envio", "selector", "estaEn"));
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Respuesta respuesta, String subcodigo) {
        Map<String, Object> violacion = respuesta.lista("violations").stream()
                .filter(candidata -> subcodigo.equals(candidata.get("subcode"))).findFirst().orElseThrow();
        List<Map<String, Object>> evidencia = (List<Map<String, Object>>) violacion.get("evidence");
        return (List<Map<String, Object>>) evidencia.getFirst().get("items");
    }

    private static String requerido(Respuesta respuesta, String subcodigo) {
        return String.valueOf(respuesta.lista("violations").stream()
                .filter(candidata -> subcodigo.equals(candidata.get("subcode"))).findFirst().orElseThrow().get("required"));
    }

    private Respuesta rechazoSinEscribir(Map<String, Object> argumentos) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = reemplazar(argumentos);
        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isFalse();
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    // ---- Paso 4: entrada y precondiciones de forma ----

    @Test
    void unaClaseQueNoExisteEsPrecondicion() {
        dominio("envios-codigo-de-tipo");
        Map<String, Object> argumentos = envios();
        argumentos.put("class", "Paquete");

        Respuesta respuesta = rechazoSinEscribir(argumentos);

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigos(respuesta)).containsExactly("CLASS_NOT_FOUND");
    }

    @Test
    void unCampoQueNoExisteOQueNoEsUnCodigoDeTipo() {
        dominio("envios-codigo-de-tipo");
        Map<String, Object> inexistente = envios();
        inexistente.put("field", "etapa");
        Map<String, Object> concepto = envios();
        concepto.put("field", "pedido");
        Map<String, Object> movilidad = envios();
        movilidad.put("class", "Repartidor");
        movilidad.put("field", "movilidad");

        assertThat(subcodigos(rechazoSinEscribir(inexistente))).containsExactly("FIELD_IS_NOT_THE_CODE");
        assertThat(subcodigos(rechazoSinEscribir(concepto))).containsExactly("NOT_A_TYPE_CODE");
        assertThat(subcodigos(rechazoSinEscribir(movilidad))).containsExactly("NOT_A_TYPE_CODE");
    }

    @Test
    void unCampoEnteroDelDuenoConConstantesYUnEnumConDatosNoEntranEnEstaForma() {
        dominio("envios-codigo-de-tipo");
        new Dominios(raiz).conFuente("Turno.java", """
                package com.empresa.proyecto.domain;

                /**
                 * Ordena la atención de una ventanilla.
                 */
                public final class Turno {
                    static final int ABIERTO = 0;
                    static final int CERRADO = 1;
                    private int etapa = ABIERTO;
                    private Fase fase = Fase.UNA;
                    public void cerrar() {
                        if (etapa == ABIERTO) {
                            etapa = CERRADO;
                        }
                        fase = fase.otra();
                    }
                }
                """).conFuente("Fase.java", """
                package com.empresa.proyecto.domain;

                public enum Fase {
                    UNA(1), OTRA(2);
                    private final int orden;
                    Fase(int orden) { this.orden = orden; }
                    public Fase otra() { return this == UNA ? OTRA : UNA; }
                }
                """);
        Map<String, Object> entero = envios();
        entero.put("class", "Turno");
        entero.put("field", "etapa");
        Map<String, Object> enumerado = envios();
        enumerado.put("class", "Turno");
        enumerado.put("field", "fase");

        Respuesta respuesta = rechazoSinEscribir(entero);

        assertThat(subcodigos(respuesta)).containsExactly("UNSUPPORTED_CODE_FORM");
        assertThat(requerido(respuesta, "UNSUPPORTED_CODE_FORM")).contains("escalate");
        assertThat(subcodigos(rechazoSinEscribir(enumerado))).containsExactly("UNSUPPORTED_CODE_FORM");
    }

    @Test
    void faltanLasResponsabilidadesDelRolYDeAlgunosCasos() {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        Map<String, Object> argumentos = envios();
        argumentos.remove("responsibility");
        argumentos.put("states", List.of(Map.of("constant", "ASIGNADO", "responsibility", ESTADOS.get("ASIGNADO")),
                Map.of("constant", "RETIRADO")));

        Respuesta respuesta = rechazoSinEscribir(argumentos);

        assertThat(subcodigos(respuesta)).containsExactly("MISSING_RESPONSIBILITY");
        assertThat(items(respuesta, "MISSING_RESPONSIBILITY")).extracting(item -> item.get("for"))
                .containsExactly("EstadoEnvio", "RETIRADO", "EN_CAMINO", "ENTREGADO");
    }

    @Test
    void unEstadoQueNoEsUnaConstanteEsPrecondicion() {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        Map<String, Object> argumentos = envios();
        List<Object> estados = new ArrayList<>((List<?>) argumentos.get("states"));
        estados.add(Map.of("constant", "PERDIDO", "responsibility", "Nadie sabe dónde está el paquete."));
        argumentos.put("states", estados);

        assertThat(subcodigos(rechazoSinEscribir(argumentos))).containsExactly("UNKNOWN_STATE");
    }

    @Test
    void losNombresQueNoSirvenVanJuntosYStatesNameLosResuelve() {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        Map<String, Object> argumentos = envios();
        argumentos.put("states", List.of(
                Map.of("constant", "ASIGNADO", "name", "Pedido", "responsibility", ESTADOS.get("ASIGNADO")),
                Map.of("constant", "RETIRADO", "name", "EnCamino", "responsibility", ESTADOS.get("RETIRADO")),
                Map.of("constant", "EN_CAMINO", "responsibility", ESTADOS.get("EN_CAMINO")),
                Map.of("constant", "ENTREGADO", "responsibility", ESTADOS.get("ENTREGADO"))));

        Respuesta respuesta = rechazoSinEscribir(argumentos);

        assertThat(subcodigos(respuesta)).containsExactly("STATE_NAME");
        assertThat(items(respuesta, "STATE_NAME")).extracting(item -> item.get("constant"))
                .containsExactly("ASIGNADO", "RETIRADO", "EN_CAMINO");
        assertThat(requerido(respuesta, "STATE_NAME")).contains("states[].name");
    }

    @Test
    void dosConstantesConElMismoCodigo() throws IOException {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        reescribir("EstadoEnvio", "new EstadoEnvio(3);", "new EstadoEnvio(2);");

        assertThat(subcodigos(rechazoSinEscribir(envios()))).containsExactly("DUPLICATE_CODE");
    }

    // ---- Precondiciones de residuo: falla cerrado y junta todo ----

    @Test
    void laPreguntaDeTipoEstaEnEsUnaComparacionEntreCasos() {
        dominio("envios-codigo-de-tipo");

        Respuesta respuesta = rechazoSinEscribir(envios());

        assertThat(subcodigos(respuesta)).containsExactly("CASE_COMPARISON");
        assertThat(items(respuesta, "CASE_COMPARISON")).singleElement().satisfies(item -> {
            assertThat(item.get("method")).isEqualTo("Envio.estaEn");
            assertThat(item.get("expression")).isEqualTo("estado.equals(consultado)");
        });
        assertThat(requerido(respuesta, "CASE_COMPARISON")).contains("removeMethod");
    }

    @Test
    void juntaTodosLosImpedimentosEnUnaSolaRespuesta() {
        dominio("envios-codigo-de-tipo");
        Map<String, Object> argumentos = envios();
        argumentos.remove("responsibility");
        argumentos.put("states", List.of(
                Map.of("constant", "ASIGNADO", "name", "Pedido", "responsibility", ESTADOS.get("ASIGNADO")),
                Map.of("constant", "RETIRADO", "responsibility", ESTADOS.get("RETIRADO")),
                Map.of("constant", "EN_CAMINO", "responsibility", ESTADOS.get("EN_CAMINO")),
                Map.of("constant", "ENTREGADO", "responsibility", ESTADOS.get("ENTREGADO"))));

        assertThat(subcodigos(rechazoSinEscribir(argumentos)))
                .containsExactlyInAnyOrder("MISSING_RESPONSIBILITY", "STATE_NAME", "CASE_COMPARISON");
    }

    @Test
    void unEnvioConArgumentoNoConstanteLeeElCodigoDeOtraInstancia() throws IOException {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        reescribir("Envio", "    public Dinero cotizarCon(", """
                    public void forzar(EstadoEnvio otro) {
                        estado = estado.avanzarA(otro);
                    }

                    public Dinero cotizarCon(""");

        Respuesta respuesta = rechazoSinEscribir(envios());

        assertThat(subcodigos(respuesta)).containsExactly("CODE_OF_ANOTHER_INSTANCE");
        assertThat(items(respuesta, "CODE_OF_ANOTHER_INSTANCE")).allSatisfy(item ->
                assertThat(item.get("method")).isEqualTo("Envio.forzar"));
    }

    @Test
    void pruebasYTextoDelCodigoFueraDelDuenoYUnEnvioDesdeOtraClase() {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        new Dominios(raiz).conFuente("Auditoria.java", """
                package com.empresa.proyecto.domain;

                /**
                 * Revisa los envíos terminados.
                 */
                public final class Auditoria {
                    private final Pedido pedido;
                    public Auditoria(Pedido pedido) { this.pedido = pedido; }
                    public boolean terminado(EstadoEnvio estado) { return estado == EstadoEnvio.ENTREGADO; }
                    public String describir(EstadoEnvio estado) { return "Estado " + estado; }
                    public EstadoEnvio siguiente(EstadoEnvio estado) { return estado.avanzarA(EstadoEnvio.RETIRADO); }
                }
                """);

        Respuesta respuesta = rechazoSinEscribir(envios());

        assertThat(subcodigos(respuesta)).containsExactlyInAnyOrder("CODE_TESTED_OUTSIDE_OWNER", "TEXT_OF_THE_CODE",
                "CODE_OF_ANOTHER_INSTANCE");
    }

    @Test
    void estaticosYSobrecargasEnElCodigoDeTipo() throws IOException {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        reescribir("EstadoEnvio", "    private final int etapa;", """
                    public static final int ETAPAS = 4;

                    private final int etapa;

                    public Dinero recargo(Dinero costo) {
                        return etapa == 0 ? Dinero.CERO : costo;
                    }

                    public Dinero recargo(Dinero costo, Dinero minimo) {
                        return etapa == 0 ? minimo : costo;
                    }
                """);

        assertThat(subcodigos(rechazoSinEscribir(envios())))
                .containsExactlyInAnyOrder("STATIC_MEMBER", "SELECTOR_COLLISION");
    }

    @Test
    void unFuenteFueraDelDominioQueNombraLasConstantesOQueNoParsea() throws IOException {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        Path test = raiz.resolve("src/test/java/com/empresa/proyecto/EnvioTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, """
                package com.empresa.proyecto;

                import com.empresa.proyecto.domain.EstadoEnvio;

                class EnvioTest {
                    EstadoEnvio inicial() {
                        return EstadoEnvio.ASIGNADO;
                    }
                }
                """);
        Files.writeString(test.resolveSibling("Roto.java"), "class Roto { EstadoEnvio x = ");

        Respuesta respuesta = rechazoSinEscribir(envios());

        assertThat(subcodigos(respuesta)).containsExactly("EXTERNAL_USE");
        assertThat(items(respuesta, "EXTERNAL_USE")).extracting(item -> item.get("site")).containsExactly(
                "src/test/java/com/empresa/proyecto/EnvioTest.java:3", "src/test/java/com/empresa/proyecto/EnvioTest.java:6",
                "src/test/java/com/empresa/proyecto/EnvioTest.java:7", "src/test/java/com/empresa/proyecto/Roto.java");
        assertThat(requerido(respuesta, "EXTERNAL_USE")).contains("escalate");
    }

    /**
     * Revisión de los pasos 1 a 7: fuera del dominio no se resuelven tipos, así que cuenta todo archivo que nombre el
     * tipo, aunque el rol se llame igual que el código (su igualdad cambia: {@code uno.equals(otro)}), y los imports
     * estáticos de las constantes, uno por uno o con {@code *}.
     */
    @Test
    void unFuenteFueraDelDominioQueImportaLasConstantesONombraElTipoCuenta() throws IOException {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();
        Path fuera = raiz.resolve("src/main/java/com/empresa/proyecto/app");
        Files.createDirectories(fuera);
        Files.writeString(fuera.resolve("Uno.java"), """
                package com.empresa.proyecto.app;

                import static com.empresa.proyecto.domain.EstadoEnvio.RETIRADO;

                class Uno {
                    Object inicial() {
                        return RETIRADO;
                    }
                }
                """);
        Files.writeString(fuera.resolve("Todos.java"), """
                package com.empresa.proyecto.app;

                import static com.empresa.proyecto.domain.EstadoEnvio.*;

                class Todos {
                    Object inicial() {
                        return java.util.List.of(ASIGNADO, ENTREGADO);
                    }
                }
                """);
        Files.writeString(fuera.resolve("Iguales.java"), """
                package com.empresa.proyecto.app;

                class Iguales {
                    boolean iguales(com.empresa.proyecto.domain.EstadoEnvio uno, Object otro) {
                        return uno.equals(otro);
                    }
                }
                """);

        Respuesta respuesta = rechazoSinEscribir(envios());

        assertThat(subcodigos(respuesta)).containsExactly("EXTERNAL_USE");
        assertThat(items(respuesta, "EXTERNAL_USE")).extracting(item -> item.get("site")).containsExactlyInAnyOrder(
                "src/main/java/com/empresa/proyecto/app/Iguales.java:4", "src/main/java/com/empresa/proyecto/app/Todos.java:3",
                "src/main/java/com/empresa/proyecto/app/Uno.java:3");
    }

    /**
     * Revisión de los pasos 1 a 7 (E-116, E-117; D-111): el rol generado pasa por la misma revisión de
     * {@code defineRole} (D-103: un mensaje sin parámetros que devuelve un dato es {@code ROLE_ACCESSOR}) y los cuerpos
     * generados por la de {@code addImplementor} ({@code REFUSED_MESSAGE}: solo {@code throw new
     * UnsupportedOperationException()}). El refactoring no es una puerta trasera para lo que esas operaciones rechazan.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "public String nombre() { return tipo == 0 ? \"tarjeta\" : \"efectivo\"; } | ROLE_ACCESSOR",
        "public int codigo() { return tipo == 0 ? 10 : 20; }                     | ROLE_ACCESSOR",
        "public Dinero recargar(Dinero importe) { if (tipo == 1) { throw new UnsupportedOperationException(); } return importe.sumar(importe); } | REFUSED_MESSAGE"})
    void elRolYLosCuerposGeneradosPasanPorLasRevisionesDeDefineRoleYAddImplementor(String metodo, String subcodigo) {
        dominio("tramites-codigo-de-tipo");
        new Dominios(raiz).conFuente("Medio.java", """
                package com.empresa.proyecto.domain;

                import java.util.Objects;

                /**
                 * Paga una compra del cliente.
                 */
                public final class Medio {

                    public static final Medio TARJETA = new Medio(0);

                    public static final Medio EFECTIVO = new Medio(1);

                    private final int tipo;

                    public Medio(int tipo) {
                        this.tipo = tipo;
                    }

                    %s

                    public Dinero cobrar(Dinero importe) {
                        return tipo == 0 ? importe.sumar(importe) : importe;
                    }

                    @Override
                    public boolean equals(Object objeto) {
                        return objeto instanceof Medio comparado && Objects.equals(this.tipo, comparado.tipo);
                    }

                    @Override
                    public int hashCode() {
                        return Objects.hash(this.tipo);
                    }
                }
                """.formatted(metodo)).conFuente("Caja.java", """
                package com.empresa.proyecto.domain;

                /**
                 * Cobra las compras del día.
                 */
                public final class Caja {

                    private final Dinero fondo;

                    private Medio medio = Medio.TARJETA;

                    public Caja(Dinero fondo) {
                        this.fondo = fondo;
                    }

                    public Dinero cobrar(Dinero importe) {
                        return medio.cobrar(importe).sumar(fondo);
                    }
                }
                """);
        Map<String, Object> argumentos = new HashMap<>(Map.of("class", "Caja", "field", "medio", "stateRoleName", "Medio",
                "states", List.of(Map.of("constant", "TARJETA", "responsibility", "Paga con el crédito del banco."),
                        Map.of("constant", "EFECTIVO", "responsibility", "Paga con billetes en la caja."))));

        Respuesta respuesta = rechazoSinEscribir(argumentos);

        assertThat(subcodigos(respuesta)).contains(subcodigo);
        assertThat(requerido(respuesta, subcodigo)).contains("escalate");
    }

    @Test
    void unEstadoTerminalQueLanzaIllegalStateExceptionEnTodoSigueSiendoLegitimo() {
        dominio("envios-codigo-de-tipo");
        quitarEstaEn();

        assertThat(reemplazar(envios()).campos()).containsEntry("status", "applied");
    }

    @Test
    void siUnaReglaRechazaElResultadoLaRespuestaEsDeEsaReglaYNadaSeEscribe() {
        dominio("tramites-codigo-de-tipo");

        Respuesta respuesta = rechazoSinEscribir(tramites("FaseManager"));

        assertThat(respuesta.campos()).containsEntry("rule", "NAMING");
    }

    // ---- Pasos 5 y 6: generación, métodos del código y del dueño ----

    @Test
    void metodosDelCodigoYDelDuenoValorYTransicionConElRolRenombrado() {
        dominio("tramites-codigo-de-tipo");

        Respuesta respuesta = reemplazar(tramites("EtapaDeTramite"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Fase")).isEmpty();
        assertThat(escritor.fuente("EtapaDeTramite")).contains("public interface EtapaDeTramite",
                "Decide qué admite un trámite según su etapa.", "Dinero recargoPara(Dinero monto);",
                "Dinero costoDeReabrir(Dinero base, Dinero arancel);", "EtapaDeTramite cerrar();",
                "EtapaDeTramite archivar();");
        assertThat(escritor.fuente("Abierta")).contains("public final class Abierta implements EtapaDeTramite",
                "Admite cambios hasta que se cierra.", "@Override", "return Dinero.CERO;", "return new Cerrada();",
                "return new Archivada();").doesNotContain("codigo", "Fase");
        assertThat(escritor.fuente("Cerrada")).contains("return monto;",
                "throw new IllegalStateException(\"Solo se cierra un trámite abierto\");");
        assertThat(escritor.fuente("Archivada")).contains("return monto.sumar(monto);", "return base.sumar(arancel);",
                "return this;");
        assertThat(escritor.fuente("Tramite")).contains("private EtapaDeTramite fase = new Abierta();",
                "return fase.recargoPara(arancel.sumar(gastos));", "return fase.costoDeReabrir(base, arancel);",
                "fase = fase.cerrar();", "fase = fase.archivar();").doesNotContain("Fase.", "if (");
        assertThat(escritor.fuente("Oficina")).contains("return new Archivada().recargoPara(arancel);");
    }

    // ---- Paso 7: envíos con argumento constante, el caso real ----

    @Test
    void elCasoRealDeEnviosSeResuelveConUnaSolaLlamadaDespuesDeQuitarEstaEn() {
        dominio("envios-codigo-de-tipo");
        assertThat(quitarEstaEn().exito()).isTrue();

        Respuesta respuesta = reemplazar(envios());

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("EstadoEnvio")).contains("public interface EstadoEnvio",
                "EstadoEnvio retirar();", "EstadoEnvio partirHaciaDestino();", "EstadoEnvio entregar();")
                .doesNotContain("etapa", "avanzarA", "ASIGNADO", "equals");
        assertThat(escritor.fuente("Asignado")).contains("public final class Asignado implements EstadoEnvio",
                "return new Retirado();", "throw new IllegalStateException(\"Transición de estado inválida\");");
        assertThat(escritor.fuente("Retirado")).contains("return new EnCamino();");
        assertThat(escritor.fuente("EnCamino")).contains("return new Entregado();");
        assertThat(escritor.fuente("Entregado")).doesNotContain("return new");
        assertThat(escritor.fuente("Envio")).contains("private EstadoEnvio estado = new Asignado();",
                "estado = estado.retirar();", "estado = estado.partirHaciaDestino();", "estado = estado.entregar();")
                .doesNotContain("avanzarA", "EstadoEnvio.");
        // next (9b.3): cada transición lanza en todos los estados menos uno, y se sugiere cerrar la sesión.
        assertThat(respuesta.lista("next")).extracting(item -> item.get("review"), item -> item.get("answeredOnlyBy"))
                .contains(org.assertj.core.groups.Tuple.tuple("retirar", "Asignado"),
                        org.assertj.core.groups.Tuple.tuple("partirHaciaDestino", "Retirado"),
                        org.assertj.core.groups.Tuple.tuple("entregar", "EnCamino"));
        assertThat(respuesta.lista("next")).anySatisfy(item -> assertThat(item).containsEntry("operation",
                "validateSession"));

        Respuesta cierre = Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()))
                .execute(workspace, new OperationRequest(Map.of())));
        assertThat(cierre.campos()).as(cierre.campos().toString()).containsEntry("status", "ok");
    }

    /**
     * La deuda de {@code TYPE_CODE} en {@code error} (9b.9 test 7, D-115): tocar el código de tipo sin eliminarlo se
     * rechaza con {@code preexisting: true} y el {@code required} de la deuda; tocar el dueño, que solo lo nombra, se
     * aplica; y el refactoring, que lo elimina, no queda bloqueado por la deuda que elimina.
     */
    @Test
    void laDeudaDeTypeCodeBloqueaSoloAlTocarElCodigoYNoBloqueaAlRefactoringQueLaElimina() {
        dominio("envios-codigo-de-tipo");
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta tocarElCodigo = escritor.ejecutar(new com.github.fpetrola.ooprot.operation.behavior.DefineMessage(),
                Map.of("class", "EstadoEnvio", "selector", "esElFinal", "params", List.of(), "returnType", "boolean",
                        "body", "return etapa == 3;", "visibility", "public"));

        assertThat(tocarElCodigo.campos()).as(tocarElCodigo.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "TYPE_CODE");
        Map<String, Object> deuda = tocarElCodigo.lista("violations").stream()
                .filter(violacion -> "TYPE_CODE".equals(violacion.get("rule"))).findFirst().orElseThrow();
        assertThat(deuda).containsEntry("preexisting", true);
        assertThat(String.valueOf(deuda.get("required"))).contains("replaceTypeCodeWithState", "escalate");
        assertThat(escritor.fuentes()).isEqualTo(antes);

        assertThat(quitarEstaEn().exito()).as("removeMethod en el dueño, que solo nombra el código").isTrue();
        Respuesta reemplazo = reemplazar(envios());
        assertThat(reemplazo.campos()).as(reemplazo.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("EstadoEnvio")).contains("public interface EstadoEnvio");
    }

    /**
     * El límite de D-112, cerrado en D-115: en un cuerpo especializado, un envío del JDK con el mismo nombre y aridad
     * que un método del dominio que recibe el código ({@code Oficina.contains(Fase)}) no vale como argumento del dominio.
     * {@code candidatas.contains(fase)} sobre una {@code List} compararía casos por igualdad.
     */
    @Test
    void unEnvioDelJdkHomonimoDeUnMetodoDelDominioNoValeComoArgumento() throws IOException {
        dominio("tramites-codigo-de-tipo");
        reescribir("Oficina", "    public Dinero", """
                    public boolean contains(Fase fase) {
                        return fase.recargoPara(arancel) != null;
                    }

                    public Dinero""");
        reescribir("Tramite", "    public void cerrar() {", """
                    public boolean estaEntre(java.util.List<Fase> candidatas) {
                        if (fase == Fase.ARCHIVADA) {
                            return false;
                        }
                        return candidatas.contains(fase);
                    }

                    public void cerrar() {""");

        Respuesta respuesta = rechazoSinEscribir(tramites("Fase"));

        assertThat(subcodigos(respuesta)).contains("CASE_COMPARISON");
        assertThat(items(respuesta, "CASE_COMPARISON")).anySatisfy(item ->
                assertThat(item.get("expression")).asString().contains("candidatas.contains"));
    }

    private void reescribir(String clase, String original, String nuevo) throws IOException {
        Path archivo = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve(clase + ".java");
        String texto = Files.readString(archivo);
        assertThat(texto).contains(original);
        Files.writeString(archivo, texto.replace(original, nuevo));
    }
}
