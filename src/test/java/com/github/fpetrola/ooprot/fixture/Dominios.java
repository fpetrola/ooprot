package com.github.fpetrola.ooprot.fixture;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/** Copia dominios de fixture (src/test/resources/dominios) a un proyecto gobernado temporal. */
public final class Dominios {

    public static final String PAQUETE = "com.empresa.proyecto.domain";
    public static final Path DIRECTORIO_DEL_DOMINIO = Path.of("src/main/java/com/empresa/proyecto/domain");

    private final Path raiz;

    public Dominios(Path raiz) {
        this.raiz = raiz;
    }

    /** Copia los fuentes del dominio de fixture al paquete de dominio del proyecto y devuelve la raíz. */
    public Path con(String dominio) {
        Path destino = raiz.resolve(DIRECTORIO_DEL_DOMINIO);
        try (Stream<Path> fuentes = Files.list(recurso("/dominios/" + dominio))) {
            Files.createDirectories(destino);
            for (Path fuente : fuentes.toList()) {
                try (InputStream contenido = Files.newInputStream(fuente)) {
                    Files.copy(contenido, destino.resolve(fuente.getFileName().toString()));
                }
            }
            return raiz;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Agrega un fuente al paquete de dominio del proyecto. */
    public Dominios conFuente(String archivo, String contenido) {
        try {
            Path destino = raiz.resolve(DIRECTORIO_DEL_DOMINIO).resolve(archivo);
            Files.createDirectories(destino.getParent());
            Files.writeString(destino, contenido);
            return this;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path recurso(String nombre) {
        URL url = Dominios.class.getResource(nombre);
        if (url == null) {
            throw new IllegalArgumentException("No existe el recurso " + nombre);
        }
        try {
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
