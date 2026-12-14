package com.github.fpetrola.ooprot.operation.polymorphism;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.modeling.DefineConcept;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code addImplementor} (Fase 9): una clase cumple un rol. Agrega {@code implements}, adopta los métodos que ya tiene
 * con la misma firma y agrega los que faltan con los cuerpos que da el agente, que pasan por las reglas y por javac.
 * Faltan o sobran implementaciones: {@code PRECONDITION_FAILED}. Un cuerpo que es un getter (E-034) o que contesta con
 * un literal a una pregunta sin parámetros (E-107) no se acepta.
 */
class AddImplementorTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void medios() {
        new Dominios(raiz).con("roles");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta implementar(String rol, String clase, List<Map<String, Object>> implementaciones) {
        return escritor.ejecutar(new AddImplementor(), Map.of("role", rol, "class", clase,
                "implementations", implementaciones));
    }

    private Respuesta implementar(String rol, String clase) {
        return escritor.ejecutar(new AddImplementor(), Map.of("role", rol, "class", clase));
    }

    private Respuesta rol(String nombre, String selector, List<Object> params, String retorno) {
        return escritor.ejecutar(new DefineRole(), Map.of("name", nombre, "responsibility", "Paga una compra del cliente.",
                "messages", List.of(Map.of("selector", selector, "params", params, "returnType", retorno))));
    }

    private static Map<String, Object> cuerpo(String selector, String cuerpo) {
        return Map.of("selector", selector, "body", cuerpo);
    }

    private static Object subcodigo(Respuesta respuesta) {
        return respuesta.lista("violations").getFirst().get("subcode");
    }

    @Test
    void agregaImplementsYElCuerpoDelMensaje() {
        Respuesta respuesta = implementar("MedioDePago", "ValeDeRegalo", List.of(cuerpo("admite", "return saldo.cubre(importe);")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/ValeDeRegalo.java"));
        assertThat(escritor.fuente("ValeDeRegalo")).contains("public final class ValeDeRegalo implements MedioDePago",
                "@Override", "public boolean admite(Dinero importe) {", "return saldo.cubre(importe);");
    }

    @Test
    void adoptaUnMetodoExistenteConLaMismaFirma() {
        Respuesta respuesta = implementar("MedioDePago", "Tarjeta");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        String fuente = escritor.fuente("Tarjeta");
        assertThat(fuente).contains("public final class Tarjeta implements MedioDePago", "return limite.cubre(importe);");
        assertThat(fuente.split("boolean admite", -1)).hasSize(2);
    }

    @Test
    void faltanImplementacionesEsPreconditionFailedSinEscribir() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = implementar("MedioDePago", "ValeDeRegalo");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("MISSING_IMPLEMENTATIONS");
        assertThat(respuesta.lista("evidence").getFirst()).containsEntry("items", List.of("admite/1"));
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void sobraUnaImplementacionDeUnMensajeQueLaClaseYaTiene() {
        Respuesta respuesta = implementar("MedioDePago", "Tarjeta", List.of(cuerpo("admite", "return true;")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("UNEXPECTED_IMPLEMENTATIONS");
        assertThat(respuesta.lista("evidence").getFirst()).containsEntry("items", List.of("admite"));
    }

    @Test
    void sobraUnaImplementacionDeUnMensajeQueNoEsDelRol() {
        Respuesta respuesta = implementar("MedioDePago", "ValeDeRegalo", List.of(cuerpo("admite", "return saldo.cubre(importe);"),
                cuerpo("canjear", "return saldo;")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("UNEXPECTED_IMPLEMENTATIONS");
        assertThat(respuesta.lista("evidence").getFirst()).containsEntry("items", List.of("canjear"));
    }

    @Test
    void dosCuerposParaElMismoSelectorSonEntradaInvalida() {
        Respuesta respuesta = implementar("MedioDePago", "ValeDeRegalo", List.of(cuerpo("admite", "return true;"),
                cuerpo("admite", "return false;")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void losCuerposPasanPorLasReglasDeCuerpo() {
        Respuesta respuesta = implementar("MedioDePago", "ValeDeRegalo",
                List.of(cuerpo("admite", "return importe instanceof Dinero;")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "BODY_SUBSET");
    }

    @Test
    void unCuerpoQueNoCompilaEsCompileFailed() {
        Respuesta respuesta = implementar("MedioDePago", "ValeDeRegalo", List.of(cuerpo("admite", "return saldo.alcanza(importe);")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "COMPILE_FAILED");
    }

    /** E-034 y E-108: el rol no sirve para exponer el estado de quien lo cumple. */
    @Test
    void unaImplementacionQueEsUnGetterEsAccessor() {
        rol("ConTope", "tope", List.of(), "Dinero");

        Respuesta respuesta = implementar("ConTope", "Tarjeta", List.of(cuerpo("tope", "return limite;")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("ACCESSOR");
    }

    /**
     * E-109: un implementador que devuelve tal cual el parámetro del tipo del rol lava un setter
     * ({@code estado = estado.luego(nuevo)}).
     */
    @ParameterizedTest
    @ValueSource(strings = {"return encadenable;", "return (encadenable);"})
    void devolverTalCualUnParametroDelTipoDelRolEsAccessor(String cuerpo) {
        rol("Encadenable", "luego", List.of("Encadenable"), "Encadenable");

        Respuesta respuesta = implementar("Encadenable", "Tarjeta", List.of(cuerpo("luego", cuerpo)));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("ACCESSOR");
    }

    /**
     * Tramo 8b (E-114, D-148): el implementador que le entrega su campo tal cual a la función del rol es un getter por
     * argumento; el mismo rol cumplido con un cálculo, o pasándole cada elemento (iterador interno, P-29), se aplica.
     */
    @Test
    void elCallbackQueEntregaElCampoEsUnGetterPorArgumento() {
        rol("Visitable", "aceptar", List.of(Map.of("name", "f", "type", "java.util.function.Consumer<Object>")), "void");

        Respuesta callback = implementar("Visitable", "Tarjeta", List.of(cuerpo("aceptar", "f.accept(limite);")));
        Respuesta calculo = implementar("Visitable", "Tarjeta", List.of(cuerpo("aceptar",
                "f.accept(limite.cubre(Dinero.CERO));")));

        assertThat(callback.campos()).as(callback.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(callback)).isEqualTo("ACCESSOR");
        assertThat(String.valueOf(callback.campos().get("reason"))).contains("'f'");
        assertThat(calculo.campos()).as(calculo.campos().toString()).containsEntry("status", "applied");
    }

    /** Un objeto nulo que devuelve el parámetro de otro tipo ({@code SinDescuento.aplicarA}) es legítimo. */
    @Test
    void unObjetoNuloQueDevuelveSuParametroDeOtroTipoSePuedeImplementar() {
        rol("Rebaja", "aplicarA", List.of("Dinero"), "Dinero");

        Respuesta respuesta = implementar("Rebaja", "Tarjeta", List.of(cuerpo("aplicarA", "return dinero;")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    /** Revisión de la Fase 9a: la adopción compara los tipos por lo que nombran, no por cómo están escritos. */
    @Test
    void adoptaUnMetodoAunqueElTipoEsteCalificadoDeOtraManera() {
        Respuesta mensaje = escritor.ejecutar(new com.github.fpetrola.ooprot.operation.behavior.DefineMessage(), Map.of(
                "class", "Tarjeta", "selector", "admiteTodos", "visibility", "public", "returnType", "boolean",
                "params", List.of(Map.of("name", "importes", "type", "java.util.List<Dinero>")),
                "body", "return importes.stream().allMatch(this::admite);"));
        assertThat(mensaje.campos()).as(mensaje.campos().toString()).containsEntry("status", "applied");
        rol("Masivo", "admiteTodos", List.of(Map.of("name", "importes", "type", "List<Dinero>")), "boolean");

        Respuesta respuesta = implementar("Masivo", "Tarjeta");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Tarjeta")).contains("@Override");
    }

    /**
     * E-107, D-104 (provisoria): un mensaje sin parámetros contestado con una constante se aplica con la señal
     * {@code TYPE_FLAG} (revisión humana): puede ser una bandera de tipo o un predicado de estado.
     */
    @ParameterizedTest
    @ValueSource(strings = {"return false;", "return !false;", "return Boolean.valueOf(true);", "return this != null;"})
    void unaPreguntaSinParametrosContestadaConUnaConstanteSeAplicaConLaSenalTypeFlag(String cuerpo) {
        rol("Cobrable", "esEfectivo", List.of(), "boolean");

        Respuesta respuesta = implementar("Cobrable", "Tarjeta", List.of(cuerpo("esEfectivo", cuerpo)));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.lista("signals")).anySatisfy(senal -> assertThat(senal).containsEntry("rule", "TYPE_FLAG")
                .containsEntry("severity", "human_review"));
    }

    /**
     * E-021 (revisión de la Fase 9a): un implementador que "cumple" un mensaje lanzando
     * UnsupportedOperationException rechaza el rol (lo que dice el not_valid de MISSING_IMPLEMENTATIONS), nuevo o
     * adoptado. Un estado terminal que lanza IllegalStateException (L-017) sí es legítimo.
     */
    @ParameterizedTest
    @ValueSource(strings = {"throw new UnsupportedOperationException();",
            "throw new UnsupportedOperationException(\"no aplica\");", "{\n    throw new java.lang.UnsupportedOperationException();\n}"})
    void cumplirUnMensajeConUnsupportedOperationExceptionNoEsCumplirElRol(String cuerpo) {
        rol("Abonable", "abonar", List.of("Dinero"), "boolean");

        Respuesta respuesta = implementar("Abonable", "Tarjeta", List.of(cuerpo("abonar", cuerpo)));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("REFUSED_MESSAGE");
    }

    @Test
    void unEstadoTerminalQueLanzaIllegalStateExceptionCumpleElRol() {
        rol("Abonable", "abonar", List.of("Dinero"), "boolean");

        Respuesta respuesta = implementar("Abonable", "Tarjeta",
                List.of(cuerpo("abonar", "throw new IllegalStateException(\"La tarjeta está cerrada\");")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    @Test
    void unaPreguntaSinParametrosQueCalculaConElEstadoSePuedeImplementar() {
        rol("Agotable", "agotado", List.of(), "boolean");

        Respuesta respuesta = implementar("Agotable", "Tarjeta", List.of(cuerpo("agotado", "return Dinero.CERO.cubre(limite);")));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    @Test
    void unRolQueNoExisteOQueEsUnaClase() {
        Respuesta inexistente = implementar("Pagador", "Tarjeta");
        Respuesta clase = implementar("Dinero", "Tarjeta");

        assertThat(inexistente.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(inexistente)).isEqualTo("ROLE_NOT_FOUND");
        assertThat(clase.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(clase)).isEqualTo("NOT_A_ROLE");
    }

    @Test
    void unaClaseQueNoExisteOQueEsUnRol() {
        rol("Abonable", "abonar", List.of("Dinero"), "boolean");

        Respuesta inexistente = implementar("MedioDePago", "Cheque");
        Respuesta rol = implementar("MedioDePago", "Abonable");

        assertThat(inexistente.campos()).as(inexistente.campos().toString()).containsKey("violations");
        assertThat(subcodigo(inexistente)).isEqualTo("CLASS_NOT_FOUND");
        assertThat(subcodigo(rol)).isEqualTo("NOT_A_CLASS");
    }

    @Test
    void unaClaseQueYaCumpleElRol() {
        implementar("MedioDePago", "Tarjeta");

        Respuesta respuesta = implementar("MedioDePago", "Tarjeta");

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("ALREADY_IMPLEMENTS");
    }

    @Test
    void unMetodoConElMismoSelectorYOtraFirmaEsIncompatible() {
        rol("Aceptador", "admite", List.of("Carrito"), "boolean");

        Respuesta respuesta = implementar("Aceptador", "Tarjeta");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("INCOMPATIBLE_METHOD");
    }

    /** Un estado sin datos (L-017): un concepto sin colaboradores que cumple un rol con comportamiento es legítimo. */
    @Test
    void unConceptoSinEstadoPuedeCumplirUnRol() {
        Respuesta efectivo = escritor.ejecutar(new DefineConcept(), Map.of("name", "Efectivo",
                "responsibility", "Paga en billetes en el momento.", "collaborators", List.of()));

        Respuesta respuesta = implementar("MedioDePago", "Efectivo", List.of(cuerpo("admite", "return importe.cubre(Dinero.CERO);")));

        assertThat(efectivo.campos()).as(efectivo.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Efectivo")).contains("public final class Efectivo implements MedioDePago");
    }
}
