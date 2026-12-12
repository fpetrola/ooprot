package com.github.fpetrola.ooprot.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;

class AtomicWriterTest {

    private static final Path DOMINIO = Path.of("src/main/java/a");

    @TempDir
    Path raiz;

    private final ChangeSet tresArchivos = ChangeSet.empty()
            .writing(DOMINIO.resolve("Nuevo.java"), "class Nuevo {}")
            .writing(DOMINIO.resolve("Existente.java"), "class Existente { int x; }")
            .deleting(DOMINIO.resolve("Viejo.java"));

    @BeforeEach
    void dominioInicial() throws IOException {
        Files.createDirectories(raiz.resolve(DOMINIO));
        Files.writeString(raiz.resolve(DOMINIO).resolve("Existente.java"), "class Existente {}");
        Files.writeString(raiz.resolve(DOMINIO).resolve("Viejo.java"), "class Viejo {}");
    }

    @Test
    void escribeElConjuntoEntero() throws IOException {
        new AtomicWriter(raiz).write(tresArchivos, () -> { });

        assertThat(Files.readString(raiz.resolve(DOMINIO).resolve("Nuevo.java"))).isEqualTo("class Nuevo {}");
        assertThat(Files.readString(raiz.resolve(DOMINIO).resolve("Existente.java"))).isEqualTo("class Existente { int x; }");
        assertThat(raiz.resolve(DOMINIO).resolve("Viejo.java")).doesNotExist();
        try (var restos = Files.list(raiz.resolve(DOMINIO))) {
            assertThat(restos.map(ruta -> ruta.getFileName().toString())).containsExactlyInAnyOrder("Nuevo.java", "Existente.java");
        }
    }

    @Test
    void conUnFalloEnElSegundoArchivoElDiscoQuedaIdenticoAlEstadoPrevio() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);
        AtomicInteger renombres = new AtomicInteger();
        AtomicWriter.Mover fallaEnElSegundo = (origen, destino) -> {
            if (renombres.incrementAndGet() == 2) {
                throw new IOException("disco lleno (inyectado)");
            }
            Files.move(origen, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        };

        assertThatThrownBy(() -> new AtomicWriter(raiz, fallaEnElSegundo).write(tresArchivos, () -> { }))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("disco lleno");
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    @Test
    void siFallaElPasoFinalSeRestauraTodo() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        assertThatThrownBy(() -> new AtomicWriter(raiz).write(tresArchivos, () -> {
            throw new IllegalStateException("bitácora inaccesible");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    @Test
    void siUnaRestauracionFallaConservaEseRespaldoYLoNombraEnElError() throws IOException {
        AtomicInteger renombres = new AtomicInteger();
        AtomicWriter.Mover fallaAlBorrarYAlRestaurar = (origen, destino) -> {
            int numero = renombres.incrementAndGet();
            if (numero == 3) {
                throw new IOException("falla al borrar (inyectada)");
            }
            if (numero == 4) {
                throw new IOException("falla al restaurar (inyectada)");
            }
            Files.move(origen, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        };

        Throwable error = catchThrowable(() -> new AtomicWriter(raiz, fallaAlBorrarYAlRestaurar).write(tresArchivos, () -> { }));

        List<Path> respaldos;
        try (var archivos = Files.list(raiz.resolve(DOMINIO))) {
            respaldos = archivos.filter(ruta -> ruta.getFileName().toString().endsWith(".oop-bak")).toList();
        }
        assertThat(respaldos).singleElement().satisfies(respaldo -> {
            assertThat(respaldo.getFileName().toString()).startsWith(".Existente.java.");
            assertThat(Files.readString(respaldo)).isEqualTo("class Existente {}");
            assertThat(error).hasMessageContaining(respaldo.toString());
        });
        assertThat(raiz.resolve(DOMINIO).resolve("Nuevo.java")).doesNotExist();
        assertThat(Files.readString(raiz.resolve(DOMINIO).resolve("Viejo.java"))).isEqualTo("class Viejo {}");
    }

    @Test
    void unErrorDeLaJvmTambienRestauraTodoYSePropaga() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        assertThatThrownBy(() -> new AtomicWriter(raiz).write(tresArchivos, () -> {
            throw new StackOverflowError("pila agotada (inyectada)");
        })).isInstanceOf(StackOverflowError.class);
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    @Test
    void unArchivoEnUnDirectorioNuevoNoDejaDirectoriosVaciosSiSeRestaura() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);
        ChangeSet enSubpaquete = ChangeSet.empty().writing(DOMINIO.resolve("sub/profundo/Otro.java"), "class Otro {}");

        assertThatThrownBy(() -> new AtomicWriter(raiz).write(enSubpaquete, () -> {
            throw new IllegalStateException("falla");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    @Test
    void unaFallaAlCopiarElRespaldoBorraElRespaldoParcialYDejaElDestinoIntacto() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);
        AtomicWriter.Copier copiaAMedias = (origen, destino) -> {
            Files.writeString(destino, "class Exis");
            throw new IOException("disco lleno al respaldar (inyectado)");
        };

        assertThatThrownBy(() -> new AtomicWriter(raiz, ATOMICO, copiaAMedias, directorio -> { }).write(tresArchivos, () -> { }))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("disco lleno al respaldar");
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    @Test
    void losDirectoriosTocadosSeSincronizanAntesDelPasoFinal() {
        List<String> eventos = new ArrayList<>();
        ChangeSet conDirectorioNuevo = tresArchivos.writing(DOMINIO.resolve("sub/Otro.java"), "class Otro {}");

        new AtomicWriter(raiz, ATOMICO, COPIA, directorio -> eventos.add("sync " + raiz.relativize(directorio)))
                .write(conDirectorioNuevo, () -> eventos.add("paso final"));

        assertThat(eventos).containsExactlyInAnyOrder("sync src/main/java/a", "sync src/main/java/a/sub", "paso final");
        assertThat(eventos).last().isEqualTo("paso final");
    }

    @Test
    void siLaEscrituraSeDeshaceTambienSeSincronizanLosDirectorios() {
        List<Path> sincronizados = new ArrayList<>();

        assertThatThrownBy(() -> new AtomicWriter(raiz, ATOMICO, COPIA, sincronizados::add).write(tresArchivos, () -> {
            throw new IllegalStateException("bitácora inaccesible");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(sincronizados).contains(raiz.resolve(DOMINIO));
    }

    @Test
    void laSincronizacionPorDefectoDeUnDirectorioNoFalla() {
        new AtomicWriter(raiz).write(tresArchivos, () -> { });

        assertThat(raiz.resolve(DOMINIO).resolve("Nuevo.java")).exists();
    }

    private static final AtomicWriter.Mover ATOMICO = (origen, destino) ->
            Files.move(origen, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

    private static final AtomicWriter.Copier COPIA = (origen, destino) ->
            Files.copy(origen, destino, StandardCopyOption.COPY_ATTRIBUTES);
}
