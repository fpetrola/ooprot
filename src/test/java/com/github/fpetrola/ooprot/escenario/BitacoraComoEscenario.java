package com.github.fpetrola.ooprot.escenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Convierte una bitácora ({@code .oop-protocol/audit.jsonl}) en un escenario (plan §8.4: "un leak del laboratorio se
 * convierte en escenario casi mecánicamente"): cada línea da un pedido ({@code op}, {@code args}) y su resultado
 * ({@code status}, {@code rule}). Recortar el escenario a la secuencia mínima y cambiar el resultado esperado del paso
 * del leak es trabajo a mano.
 */
public final class BitacoraComoEscenario {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private BitacoraComoEscenario() {
    }

    /** Escribe {@code operaciones.jsonl} y {@code esperado.jsonl} en el directorio del escenario. */
    public static void escribir(Path bitacora, Path escenario) {
        List<String> operaciones = new ArrayList<>();
        List<String> esperados = new ArrayList<>();
        try {
            for (String linea : Files.readAllLines(bitacora)) {
                if (linea.isBlank()) {
                    continue;
                }
                JsonNode entrada = JSON.readTree(linea);
                Map<String, Object> pedido = new LinkedHashMap<>();
                pedido.put("op", entrada.path("op").asString());
                pedido.put("args", entrada.path("args"));
                operaciones.add(JSON.writeValueAsString(pedido));
                Map<String, Object> esperado = new LinkedHashMap<>();
                esperado.put("status", entrada.path("status").asString());
                if (entrada.hasNonNull("rule")) {
                    esperado.put("rule", entrada.path("rule").asString());
                }
                esperados.add(JSON.writeValueAsString(esperado));
            }
            Files.createDirectories(escenario);
            Files.write(escenario.resolve("operaciones.jsonl"), operaciones);
            Files.write(escenario.resolve("esperado.jsonl"), esperados);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
