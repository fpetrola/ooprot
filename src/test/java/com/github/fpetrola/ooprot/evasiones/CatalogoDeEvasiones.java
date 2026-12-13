package com.github.fpetrola.ooprot.evasiones;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lo que dice {@code wiki/EVASIONS.md} (plan, §8.3): las entradas {@code ## E-xxx — título} con sus campos, la tabla
 * índice y la tabla de casos legítimos. Saltea los bloques de código (el formato de una entrada es un ejemplo).
 *
 * <p>Qué escenarios corre cada suite sale del estado de la entrada que los nombra:
 * <ul>
 * <li>{@code BLOQUEADA} o {@code PARCIAL}: los de "Escenario de regresión" van al grupo por defecto
 *     ({@link EvasionesBloqueadasTest});</li>
 * <li>{@code REPRODUCIDA} o {@code REABIERTA}: los de "Escenario de regresión" van al grupo {@code leak-abierto}
 *     ({@link LeaksAbiertosTest});</li>
 * <li>{@code PARCIAL}: los de "Escenario abierto" (la parte que todavía pasa) también van a {@code leak-abierto}.</li>
 * </ul>
 */
final class CatalogoDeEvasiones {

    static final Path DOCUMENTO = Path.of("wiki/EVASIONS.md");
    static final String RAIZ_DE_ESCENARIOS = "src/test/resources";
    static final String EVASIONES = "/escenarios/evasiones/";
    static final String LEGITIMOS = "/escenarios/legitimos/";

    private static final Pattern TITULO = Pattern.compile("^## (E-\\d{3}[a-z]?) — (.+)$");
    private static final Pattern CAMPO = Pattern.compile("^- ([^:]+): (.*)$");
    private static final Pattern FILA_DEL_INDICE = Pattern.compile("^\\| \\[?(E-\\d{3}[a-z]?)\\]?(?:\\([^)]*\\))? \\| (.+?) \\| (.+?) \\| (.+) \\|$");
    private static final Pattern FILA_LEGITIMA = Pattern.compile("^\\| (L-\\d{3}) \\| (.+?) \\| (.+?) \\| (.+) \\|$");
    private static final Pattern ESCENARIO_DE_EVASION = Pattern.compile("escenarios/evasiones/(E-\\d{3}[a-z]?-[\\w-]+)");
    private static final Pattern ESCENARIO_LEGITIMO = Pattern.compile("escenarios/legitimos/(L-\\d{3}-[\\w-]+)");

    private final Map<String, Entrada> entradas = new LinkedHashMap<>();
    private final Map<String, String> estadosDelIndice = new LinkedHashMap<>();
    private final Map<String, String> legitimos = new LinkedHashMap<>();
    private final List<String> repetidas = new ArrayList<>();

    private CatalogoDeEvasiones(List<String> lineas) {
        boolean enCodigo = false;
        Entrada actual = null;
        for (String linea : lineas) {
            if (linea.startsWith("```")) {
                enCodigo = !enCodigo;
                continue;
            }
            if (enCodigo) {
                continue;
            }
            Matcher titulo = TITULO.matcher(linea);
            Matcher indice = FILA_DEL_INDICE.matcher(linea);
            Matcher legitimo = FILA_LEGITIMA.matcher(linea);
            if (titulo.matches()) {
                actual = new Entrada(titulo.group(1), titulo.group(2));
                if (entradas.putIfAbsent(actual.id(), actual) != null) {
                    repetidas.add(actual.id());
                }
            } else if (linea.startsWith("## ")) {
                actual = null;
            } else if (indice.matches() && !indice.group(3).equals("Estado")) {
                estadosDelIndice.put(indice.group(1), indice.group(3));
            } else if (legitimo.matches()) {
                legitimos.put(legitimo.group(1), legitimo.group(4));
            } else if (actual != null) {
                Matcher campo = CAMPO.matcher(linea);
                if (campo.matches()) {
                    actual.campos().merge(campo.group(1).trim(), campo.group(2), (uno, otro) -> uno + " " + otro);
                }
            }
        }
    }

    static CatalogoDeEvasiones leer() {
        try {
            return new CatalogoDeEvasiones(Files.readAllLines(DOCUMENTO));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    Map<String, Entrada> entradas() {
        return entradas;
    }

    List<String> repetidas() {
        return repetidas;
    }

    /** El estado de cada evasión según la tabla índice (el texto entero de la celda). */
    Map<String, String> estadosDelIndice() {
        return estadosDelIndice;
    }

    /** Cada caso legítimo con el texto de su celda "Escenario". */
    Map<String, String> legitimos() {
        return legitimos;
    }

    /** Los recursos de los escenarios que tienen que pasar hoy (grupo por defecto). */
    List<String> escenariosBloqueados() {
        List<String> recursos = new ArrayList<>();
        for (Entrada entrada : entradas.values()) {
            if (entrada.estado().equals("BLOQUEADA") || entrada.estado().equals("PARCIAL")) {
                entrada.escenariosDeEvasion("Escenario de regresión").forEach(nombre -> recursos.add(EVASIONES + nombre));
            }
        }
        return recursos;
    }

    /** Los recursos de los escenarios que reproducen un leak abierto (grupo {@code leak-abierto}, rojos a propósito). */
    List<String> escenariosAbiertos() {
        List<String> recursos = new ArrayList<>();
        for (Entrada entrada : entradas.values()) {
            if (entrada.estado().equals("REPRODUCIDA") || entrada.estado().equals("REABIERTA")) {
                entrada.escenariosDeEvasion("Escenario de regresión").forEach(nombre -> recursos.add(EVASIONES + nombre));
            }
            if (entrada.estado().equals("PARCIAL")) {
                entrada.escenariosDeEvasion("Escenario abierto").forEach(nombre -> recursos.add(EVASIONES + nombre));
            }
        }
        return recursos;
    }

    /** Los nombres de los escenarios legítimos que nombra la tabla. */
    List<String> escenariosLegitimos() {
        List<String> nombres = new ArrayList<>();
        legitimos.values().forEach(celda -> {
            Matcher escenario = ESCENARIO_LEGITIMO.matcher(celda);
            while (escenario.find()) {
                nombres.add(escenario.group(1));
            }
        });
        return nombres;
    }

    /** Una entrada del catálogo. */
    record Entrada(String id, String titulo, Map<String, String> campos) {

        Entrada(String id, String titulo) {
            this(id, titulo, new LinkedHashMap<>());
        }

        /** La primera palabra del campo "Estado" ({@code BLOQUEADA (Fase 5, D-076)} → {@code BLOQUEADA}). */
        String estado() {
            return campo("Estado").map(texto -> texto.split("[\\s(,;]")[0]).orElse("");
        }

        Optional<String> campo(String nombre) {
            return Optional.ofNullable(campos.get(nombre));
        }

        /**
         * Los escenarios propios ({@code E-xxx-...} con el id de la entrada) de {@code escenarios/evasiones/} que nombra
         * un campo. Nombrar el escenario de otra entrada es una referencia cruzada: no lo vuelve a correr.
         */
        List<String> escenariosDeEvasion(String nombreDelCampo) {
            List<String> nombres = new ArrayList<>();
            campo(nombreDelCampo).ifPresent(texto -> {
                Matcher escenario = ESCENARIO_DE_EVASION.matcher(texto);
                while (escenario.find()) {
                    if (escenario.group(1).startsWith(id + "-")) {
                        nombres.add(escenario.group(1));
                    }
                }
            });
            return nombres;
        }
    }
}
