package com.github.fpetrola.ooprot.outcome;

import java.util.Map;

/** Escritor de prueba que recuerda si la respuesta fue éxito o fallo y devuelve el mapa. */
final class RespuestaCapturada implements ResponseWriter<Map<String, Object>> {

    private Boolean exito;

    @Override
    public Map<String, Object> success(Map<String, Object> response) {
        exito = true;
        return response;
    }

    @Override
    public Map<String, Object> failure(Map<String, Object> response) {
        exito = false;
        return response;
    }

    boolean fueExito() {
        return Boolean.TRUE.equals(exito);
    }

    boolean fueFallo() {
        return Boolean.FALSE.equals(exito);
    }
}
