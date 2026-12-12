package com.github.fpetrola.ooprot.fixture;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;

/** La respuesta JSON de un resultado y si el cliente la vería como éxito o como error. */
public record Respuesta(boolean exito, Map<String, Object> campos) {

    public static Respuesta de(Outcome resultado) {
        return resultado.renderOn(new ResponseWriter<>() {
            @Override
            public Respuesta success(Map<String, Object> response) {
                return new Respuesta(true, response);
            }

            @Override
            public Respuesta failure(Map<String, Object> response) {
                return new Respuesta(false, response);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> lista(String campo) {
        return (List<Map<String, Object>>) campos.get(campo);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> mapa(String campo) {
        return (Map<String, Object>) campos.get(campo);
    }
}
