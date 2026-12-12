package com.github.fpetrola.ooprot.outcome;

import java.util.Map;

/**
 * Destino sobre el que un {@link Outcome} se representa. La respuesta es un objeto JSON
 * (mapa ordenado de campos); el escritor decide como transportarla y devuelve su representación.
 */
public interface ResponseWriter<T> {

    /** La operación terminó bien (consulta respondida o escritura aplicada). */
    T success(Map<String, Object> response);

    /** La operación fue rechazada o fallo; el cliente debe verla como error. */
    T failure(Map<String, Object> response);
}
