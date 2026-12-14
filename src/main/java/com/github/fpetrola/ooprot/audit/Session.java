package com.github.fpetrola.ooprot.audit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * La sesión de trabajo (plan §5.2, Fase 5): las clases tocadas desde el último {@code validateSession} exitoso,
 * por nombre calificado. Vive en memoria y no tiene archivo propio: la alimenta cada línea que se agrega a la
 * bitácora y, al arrancar, se reconstruye leyendo la bitácora entera (el código fuente y la bitácora son la
 * única fuente de verdad, D-078).
 *
 * <p>Una escritura aplicada toca las clases de sus métricas antes y después (las creadas, modificadas y
 * borradas). Un {@code validateSession} exitoso saca las clases que validó (su {@code touched}); lo que se tocó
 * mientras validaba sigue en la sesión. Los rechazos, las consultas y las escalaciones no la cambian.
 *
 * <p>Falla cerrado (D-085, E-089): si al reconstruirla hay una línea ilegible, esa línea pudo tocar cualquier
 * clase y la sesión queda <b>desconocida</b>; {@code validateSession} evalúa entonces todo el dominio. Un cierre
 * de todo el dominio ({@code scope: "domain"} en su línea) es el punto de corte desde el que vuelve a conocerse.
 */
public final class Session {

    private static final Logger LOGGER = LoggerFactory.getLogger(Session.class);
    private static final String VALIDATE_SESSION = "validateSession";
    private static final String DOMAIN_SCOPE = "domain";

    private final SortedSet<String> touched = new TreeSet<>();
    private final List<Map<String, Object>> redefinitions = new ArrayList<>();
    private boolean known = true;

    private Session() {
    }

    /** La sesión que dejó la bitácora: vacía si la bitácora no existe. Una línea ilegible la deja desconocida. */
    static Session rebuiltFrom(Path journal, JsonMapper json) {
        Session session = new Session();
        if (!Files.exists(journal)) {
            return session;
        }
        try {
            for (String line : Files.readAllLines(journal, StandardCharsets.UTF_8)) {
                session.replay(line, json);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la bitácora " + journal + " para reconstruir la sesión", e);
        }
        return session;
    }

    /** Las clases tocadas en la sesión, por nombre calificado y en orden alfabético. */
    public synchronized List<String> touched() {
        return List.copyOf(touched);
    }

    /**
     * Si se sabe qué se tocó desde el último cierre. Si no (una línea ilegible en la bitácora desde el último
     * cierre de todo el dominio), {@code validateSession} tiene que evaluar todo el dominio.
     */
    public synchronized boolean isKnown() {
        return known;
    }

    /**
     * Las redefiniciones de la sesión ({@code redefineMessage}, D-158), en orden: {@code {class, method, intent, reason}}
     * ({@code reason} solo si vino). Un {@code validateSession} exitoso las informa y las saca.
     */
    public synchronized List<Map<String, Object>> redefinitions() {
        return List.copyOf(redefinitions);
    }

    /**
     * Lo que se informa al cliente: {@code open} (si hay algo que validar), {@code pending} (cuántas clases
     * tocadas faltan validar) y, si la sesión es desconocida, {@code known: false}.
     */
    public synchronized Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("open", !known || !touched.isEmpty());
        status.put("pending", touched.size());
        if (!known) {
            status.put("known", false);
        }
        return Collections.unmodifiableMap(status);
    }

    /** Actualiza la sesión con una línea recién agregada a la bitácora. */
    synchronized void record(Map<String, Object> line) {
        if ("applied".equals(line.get("status")) && line.get("metrics") instanceof Map<?, ?> metrics) {
            addClassesOf(metrics.get("before"));
            addClassesOf(metrics.get("after"));
            if (line.get("redefinition") instanceof Map<?, ?> redefinition) {
                redefinitions.add(summaryOf(redefinition));
            }
        }
        if (VALIDATE_SESSION.equals(line.get("op")) && "ok".equals(line.get("status"))
                && line.get("touched") instanceof Collection<?> validated) {
            validated.forEach(qualified -> touched.remove(String.valueOf(qualified)));
            redefinitions.clear();
            if (DOMAIN_SCOPE.equals(line.get("scope"))) {
                known = true;
            }
        }
    }

    private static Map<String, Object> summaryOf(Map<?, ?> redefinition) {
        Map<String, Object> summary = new LinkedHashMap<>();
        for (String field : List.of("class", "method", "intent", "reason")) {
            if (redefinition.get(field) != null) {
                summary.put(field, redefinition.get(field));
            }
        }
        return Collections.unmodifiableMap(summary);
    }

    private void addClassesOf(Object measured) {
        if (measured instanceof Map<?, ?> classes) {
            classes.keySet().forEach(qualified -> touched.add(String.valueOf(qualified)));
        }
    }

    @SuppressWarnings("unchecked")
    private void replay(String line, JsonMapper json) {
        if (line.isBlank()) {
            return;
        }
        try {
            record(json.readValue(line, Map.class));
        } catch (JacksonException e) {
            known = false;
            LOGGER.warn("Línea ilegible en la bitácora: la sesión queda desconocida hasta un validateSession de todo el"
                    + " dominio: {}", e.getOriginalMessage());
        }
    }

    @Override
    public synchronized String toString() {
        return "Session" + touched + (known ? "" : " (desconocida)");
    }
}
