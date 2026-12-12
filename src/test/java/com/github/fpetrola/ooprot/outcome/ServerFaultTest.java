package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ServerFaultTest {

    private static final UUID EJECUCION = UUID.fromString("3c2f41ce-0000-4000-8000-000000000001");

    private final ServerFault falla = ServerFault.journaled(new OperationId("defineConcept"), EJECUCION,
            new IllegalStateException("no se pudo leer /home/usuario/secreto/Carrito.java"));

    @Test
    void seRepresentaComoFalloConEstadoErrorReglaInternalErrorYElOpId() {
        RespuestaCapturada escritor = new RespuestaCapturada();

        Map<String, Object> respuesta = falla.renderOn(escritor);

        assertThat(escritor.fueFallo()).isTrue();
        assertThat(respuesta).containsEntry("op", "defineConcept").containsEntry("status", "error")
                .containsEntry("rule", "INTERNAL_ERROR").containsEntry("opId", EJECUCION.toString());
        assertThat((String) respuesta.get("reason")).contains(EJECUCION.toString());
    }

    @Test
    void unaFallaRegistradaEnLaBitacoraLoDice() {
        assertThat((String) falla.renderOn(new RespuestaCapturada()).get("reason")).contains("bitácora");
    }

    @Test
    void unaFallaQueSoloQuedaEnElLogNoPrometeLaBitacora() {
        ServerFault soloLog = ServerFault.loggedOnly(new OperationId("describeModel"), EJECUCION,
                new IllegalStateException("x"));

        String razon = (String) soloLog.renderOn(new RespuestaCapturada()).get("reason");

        assertThat(razon).doesNotContain("bitácora").contains("log del servidor").contains(EJECUCION.toString());
    }

    @Test
    void alClienteNoLeLlegaElMensajeCrudoDeLaExcepcion() {
        Map<String, Object> respuesta = falla.renderOn(new RespuestaCapturada());

        assertThat(respuesta.toString()).doesNotContain("/home/usuario").doesNotContain("IllegalStateException");
    }

    @Test
    void elDetalleSoloLoRecibeQuienLoPideExplicitamente() {
        String detalle = falla.renderOn(new ResponseWriter<String>() {
            @Override
            public String success(Map<String, Object> response) {
                return "";
            }

            @Override
            public String failure(Map<String, Object> response) {
                return "sin detalle";
            }

            @Override
            public String internalFailure(Map<String, Object> response, String detail) {
                return detail;
            }
        });

        assertThat(detalle).contains("IllegalStateException").contains("/home/usuario/secreto/Carrito.java");
    }

    @Test
    void unaExcepcionSinMensajeTieneDetalleConElNombreDeSuClase() {
        String detalle = ServerFault.journaled(new OperationId("defineConcept"), EJECUCION, new NullPointerException())
                .renderOn(new ResponseWriter<String>() {
                    @Override
                    public String success(Map<String, Object> response) {
                        return "";
                    }

                    @Override
                    public String failure(Map<String, Object> response) {
                        return "";
                    }

                    @Override
                    public String internalFailure(Map<String, Object> response, String detail) {
                        return detail;
                    }
                });

        assertThat(detalle).contains("NullPointerException");
    }
}
