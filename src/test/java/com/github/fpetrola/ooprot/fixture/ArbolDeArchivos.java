package com.github.fpetrola.ooprot.fixture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/** Foto byte a byte de un árbol de directorios, para verificar que un rechazo no tocó nada. */
public final class ArbolDeArchivos {

    private final Map<String, String> contenidoPorRuta;

    private ArbolDeArchivos(Map<String, String> contenidoPorRuta) {
        this.contenidoPorRuta = contenidoPorRuta;
    }

    public static ArbolDeArchivos de(Path raiz) {
        Map<String, String> contenido = new TreeMap<>();
        if (!Files.exists(raiz)) {
            return new ArbolDeArchivos(contenido);
        }
        try (Stream<Path> rutas = Files.walk(raiz)) {
            for (Path ruta : rutas.toList()) {
                String relativa = raiz.relativize(ruta).toString();
                contenido.put(relativa, Files.isDirectory(ruta) ? "<dir>" : Arrays.toString(Files.readAllBytes(ruta)));
            }
            return new ArbolDeArchivos(contenido);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Las rutas que están en uno solo de los dos árboles o que tienen otro contenido, ordenadas. */
    public List<String> diferenciasCon(ArbolDeArchivos otro) {
        Set<String> rutas = new TreeSet<>(contenidoPorRuta.keySet());
        rutas.addAll(otro.contenidoPorRuta.keySet());
        return rutas.stream()
                .filter(ruta -> !Objects.equals(contenidoPorRuta.get(ruta), otro.contenidoPorRuta.get(ruta)))
                .toList();
    }

    @Override
    public boolean equals(Object otro) {
        return otro instanceof ArbolDeArchivos that && contenidoPorRuta.equals(that.contenidoPorRuta);
    }

    @Override
    public int hashCode() {
        return contenidoPorRuta.hashCode();
    }

    @Override
    public String toString() {
        return contenidoPorRuta.keySet().toString();
    }
}
