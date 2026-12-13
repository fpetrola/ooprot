package com.github.fpetrola.ooprot.escenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Un escenario de regresión (plan, §8.4): un directorio con {@code dominio/} (fuentes iniciales del
 * paquete de dominio, puede faltar), {@code operaciones.jsonl} (un pedido por línea:
 * {@code {"op": ..., "args": {...}}}) y {@code esperado.jsonl} (por línea: {@code {"status": ...,
 * "rule": ..., "signal": ...}}; {@code rule} y {@code signal} son opcionales: {@code signal} es la regla de una
 * señal no bloqueante que tiene que venir en {@code signals[]}). No se comparan textos de {@code reason}. Opcionalmente,
 * {@code esperado/} tiene los fuentes del paquete de dominio tal como deben quedar al final.
 */
final class Escenario {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Path directorio;

    Escenario(Path directorio) {
        this.directorio = directorio;
    }

    /** Todos los escenarios (subdirectorios) de un grupo. */
    static List<Escenario> delGrupo(Path grupo) {
        try (Stream<Path> hijos = Files.list(grupo)) {
            return hijos.filter(Files::isDirectory).sorted().map(Escenario::new).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    String nombre() {
        return directorio.getFileName().toString();
    }

    void copiarDominioA(Path paqueteDeDominio) {
        Path dominio = directorio.resolve("dominio");
        try {
            Files.createDirectories(paqueteDeDominio);
            if (!Files.isDirectory(dominio)) {
                return;
            }
            try (Stream<Path> fuentes = Files.list(dominio)) {
                for (Path fuente : fuentes.toList()) {
                    Files.copy(fuente, paqueteDeDominio.resolve(fuente.getFileName().toString()));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Los fuentes del paquete de dominio tal como deben quedar al final, si el escenario los fija. */
    Optional<Path> estadoFinalEsperado() {
        Path esperado = directorio.resolve("esperado");
        return Files.isDirectory(esperado) ? Optional.of(esperado) : Optional.empty();
    }

    /** Los pedidos con el resultado esperado de cada uno. */
    List<Paso> pasos() {
        List<JsonNode> operaciones = lineas("operaciones.jsonl");
        List<JsonNode> esperados = lineas("esperado.jsonl");
        if (operaciones.size() != esperados.size()) {
            throw new IllegalStateException(nombre() + ": operaciones.jsonl y esperado.jsonl tienen distinta cantidad de líneas");
        }
        List<Paso> pasos = new ArrayList<>();
        for (int i = 0; i < operaciones.size(); i++) {
            pasos.add(new Paso(i + 1, operaciones.get(i), esperados.get(i)));
        }
        return pasos;
    }

    private List<JsonNode> lineas(String archivo) {
        try {
            return Files.readAllLines(directorio.resolve(archivo)).stream()
                    .filter(linea -> !linea.isBlank())
                    .map(JSON::readTree)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Un pedido del escenario y lo que se espera de él. */
    record Paso(int numero, JsonNode operacion, JsonNode esperado) {

        String op() {
            return operacion.path("op").asString();
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> argumentos() {
            return operacion.has("args") ? JSON.convertValue(operacion.path("args"), Map.class) : Map.of();
        }

        String estadoEsperado() {
            return esperado.path("status").asString();
        }

        /** La regla esperada, o nulo si el escenario no la fija. */
        String reglaEsperada() {
            return esperado.has("rule") ? esperado.path("rule").asString() : null;
        }

        /** La regla de una señal que tiene que venir en {@code signals[]} (D-090), o nulo si el escenario no la fija. */
        String senalEsperada() {
            return esperado.has("signal") ? esperado.path("signal").asString() : null;
        }
    }
}
