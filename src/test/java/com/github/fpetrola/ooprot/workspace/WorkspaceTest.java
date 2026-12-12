package com.github.fpetrola.ooprot.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;

class WorkspaceTest {

    @TempDir
    Path raiz;

    @Test
    void unProyectoSinDominioTieneUnaFotoVacia() {
        assertThat(fotoDe(raiz).contains(new ClassName("Carrito"))).isFalse();
    }

    @Test
    void laFotoSoloIncluyeElPaqueteDeDominio() throws IOException {
        new Dominios(raiz).con("tuslibros");
        Files.createDirectories(raiz.resolve("src/main/java/com/empresa/proyecto/app"));
        Files.writeString(raiz.resolve("src/main/java/com/empresa/proyecto/app/Fuera.java"),
                "package com.empresa.proyecto.app; public class Fuera {}");

        DomainSnapshot foto = fotoDe(raiz);

        assertThat(foto.contains(new ClassName("Carrito"))).isTrue();
        assertThat(foto.contains(new ClassName("Fuera"))).isFalse();
    }

    @Test
    void escribeUnConjuntoDeCambiosYEjecutaElPasoFinal() throws IOException {
        try (Workspace workspace = Workspace.at(raiz)) {
            Path archivo = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Editorial.java");
            boolean[] pasoFinal = {false};

            workspace.commit(ChangeSet.empty().writing(archivo, "class Editorial {}"), () -> pasoFinal[0] = true);

            assertThat(Files.readString(raiz.resolve(archivo))).isEqualTo("class Editorial {}");
            assertThat(pasoFinal[0]).isTrue();
        }
    }

    @Test
    void noEscribeNadaFueraDelPaqueteDeDominio() {
        try (Workspace workspace = Workspace.at(raiz)) {
            ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

            assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(Path.of("pom.xml"), "<project/>"), () -> { }))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("pom.xml");
            assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
        }
    }

    @Test
    void noEscribeConUnaRutaQueSaleDelDominioConPuntoPunto() {
        try (Workspace workspace = Workspace.at(raiz)) {
            Path escape = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("../../../../../../pom.xml");

            assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(escape, "<project/>"), () -> { }))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(raiz.resolve("pom.xml")).doesNotExist();
        }
    }

    @Test
    void noEscribeConUnaRutaAbsoluta(@TempDir Path afuera) {
        try (Workspace workspace = Workspace.at(raiz)) {
            Path absoluta = afuera.resolve("Intruso.java");

            assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(absoluta, "class Intruso {}"), () -> { }))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(absoluta).doesNotExist();
        }
    }

    @Test
    void noEscribeAtravesDeUnEnlaceSimbolicoQueSaleDelDominio(@TempDir Path afuera) throws IOException {
        new Dominios(raiz).con("tuslibros");
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("sub"), afuera);
        try (Workspace workspace = Workspace.at(raiz)) {
            Path atravesDelEnlace = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("sub/Intruso.java");

            assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(atravesDelEnlace, "class Intruso {}"), () -> { }))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("enlace");
            assertThat(afuera.resolve("Intruso.java")).doesNotExist();
        }
    }

    @Test
    void noEscribeSobreUnArchivoQueEsUnEnlaceSimbolico(@TempDir Path afuera) throws IOException {
        new Dominios(raiz).con("tuslibros");
        Path secreto = Files.writeString(afuera.resolve("Secreto.java"), "class Secreto {}");
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Secreto.java"), secreto);
        try (Workspace workspace = Workspace.at(raiz)) {

            assertThatThrownBy(() -> workspace.commit(ChangeSet.empty()
                    .writing(Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Secreto.java"), "class Secreto { int x; }"), () -> { }))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(Files.readString(secreto)).isEqualTo("class Secreto {}");
        }
    }

    @Test
    void laFotoNoLeeArchivosQueSonEnlacesSimbolicos(@TempDir Path afuera) throws IOException {
        new Dominios(raiz).con("tuslibros");
        Path ajeno = Files.writeString(afuera.resolve("Ajeno.java"),
                "package com.empresa.proyecto.domain; public class Ajeno {}");
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Ajeno.java"), ajeno);

        DomainSnapshot foto = fotoDe(raiz);

        assertThat(foto.contains(new ClassName("Ajeno"))).isFalse();
        assertThat(foto.contains(new ClassName("Carrito"))).isTrue();
    }

    @Test
    void abrirFallaSiElPaqueteDeDominioEsUnEnlaceSimbolico(@TempDir Path afuera) throws IOException {
        Path padre = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).getParent();
        Files.createDirectories(padre);
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO), afuera);

        assertThatThrownBy(() -> Workspace.at(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("enlace");
    }

    @Test
    void abrirConUnAncestroDelDominioEnlazadoFallaSinBarrerNadaAfuera(@TempDir Path afuera) throws IOException {
        Path dominioAfuera = Files.createDirectories(afuera.resolve("domain"));
        Path ajeno = Files.writeString(dominioAfuera.resolve(".Ajeno.java.3c2f41ce-0000-4000-8000-000000000001.oop-tmp"), "ajeno");
        Files.createDirectories(raiz.resolve("src/main/java/com/empresa"));
        Files.createSymbolicLink(raiz.resolve("src/main/java/com/empresa/proyecto"), afuera);

        assertThatThrownBy(() -> Workspace.at(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("enlace");
        assertThat(Files.readString(ajeno)).isEqualTo("ajeno");
    }

    @Test
    void alAbrirseBorraLosTemporalesHuerfanosYPoneASalvoLosRespaldosHuerfanos() throws IOException {
        new Dominios(raiz).con("tuslibros");
        Path dominio = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO);
        String uuid = "3c2f41ce-0000-4000-8000-000000000001";
        Files.writeString(dominio.resolve(".Carrito.java." + uuid + ".oop-tmp"), "a medio escribir");
        Files.writeString(dominio.resolve(".Cajero.java." + uuid + ".oop-bak"), "class Cajero {}");

        try (Workspace workspace = Workspace.at(raiz)) {

            try (var archivos = Files.list(dominio)) {
                assertThat(archivos.map(ruta -> ruta.getFileName().toString())).noneMatch(nombre -> nombre.startsWith("."));
            }
            Path rescatado = workspace.protocolFile("recovered").resolve(".Cajero.java." + uuid + ".oop-bak");
            assertThat(Files.readString(rescatado)).isEqualTo("class Cajero {}");
            assertThat(workspace.snapshot().contains(new ClassName("Carrito"))).isTrue();
        }
    }

    @Test
    void unaFotoEsperaAQueTermineElCommitEnCurso() throws Exception {
        new Dominios(raiz).con("tuslibros");
        try (Workspace workspace = Workspace.at(raiz)) {
            CountDownLatch dentroDelCommit = new CountDownLatch(1);
            CountDownLatch terminarCommit = new CountDownLatch(1);
            Path archivo = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Editorial.java");
            CompletableFuture<Void> commit = CompletableFuture.runAsync(() -> workspace.commit(ChangeSet.empty()
                    .writing(archivo, "package com.empresa.proyecto.domain; public class Editorial {}"), () -> {
                        dentroDelCommit.countDown();
                        esperar(terminarCommit);
                    }));
            assertThat(dentroDelCommit.await(10, TimeUnit.SECONDS)).isTrue();

            CompletableFuture<DomainSnapshot> foto = CompletableFuture.supplyAsync(workspace::snapshot);

            Thread.sleep(300);
            assertThat(foto).isNotDone();
            terminarCommit.countDown();
            commit.get(10, TimeUnit.SECONDS);
            assertThat(foto.get(10, TimeUnit.SECONDS).contains(new ClassName("Editorial"))).isTrue();
        }
    }

    @Test
    void dosFotosSeTomanALaVez() throws Exception {
        new Dominios(raiz).con("tuslibros");
        try (Workspace workspace = Workspace.at(raiz)) {

            CompletableFuture<DomainSnapshot> una = CompletableFuture.supplyAsync(workspace::snapshot);
            CompletableFuture<DomainSnapshot> otra = CompletableFuture.supplyAsync(workspace::snapshot);

            assertThat(una.get(20, TimeUnit.SECONDS).contains(new ClassName("Carrito"))).isTrue();
            assertThat(otra.get(20, TimeUnit.SECONDS).contains(new ClassName("Carrito"))).isTrue();
        }
    }

    @Test
    void unSegundoWorkspaceSobreLaMismaRaizFallaSinBarrerNada() throws IOException {
        new Dominios(raiz).con("tuslibros");
        try (Workspace primero = Workspace.at(raiz)) {
            Path enCurso = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO)
                    .resolve(".Carrito.java.3c2f41ce-0000-4000-8000-000000000001.oop-tmp");
            Files.writeString(enCurso, "commit en curso del primero");

            assertThatThrownBy(() -> Workspace.at(raiz)).isInstanceOf(WorkspaceInUseException.class)
                    .hasMessageContaining("otro proceso");
            assertThat(Files.readString(enCurso)).isEqualTo("commit en curso del primero");
            assertThat(primero.snapshot().contains(new ClassName("Carrito"))).isTrue();
        }
    }

    @Test
    void alCerrarseLiberaElWorkspaceParaOtroServe() {
        Workspace.at(raiz).close();

        try (Workspace otra = Workspace.at(raiz)) {
            assertThat(otra.snapshot().contains(new ClassName("Carrito"))).isFalse();
        }
    }

    @Test
    void elCandadoEsUnArchivoDelDirectorioDelProtocolo() {
        try (Workspace workspace = Workspace.at(raiz)) {
            assertThat(workspace.protocolFile("serve.lock")).exists();
        }
    }

    @Test
    void ubicaLosArchivosDelProtocoloEnSuDirectorio() {
        try (Workspace workspace = Workspace.at(raiz)) {
            assertThat(workspace.protocolFile("audit.jsonl"))
                    .isEqualTo(raiz.toAbsolutePath().normalize().resolve(".oop-protocol/audit.jsonl"));
        }
    }

    @Test
    void cerrarDosVecesNoFalla() {
        Workspace workspace = Workspace.at(raiz);
        workspace.close();

        workspace.close();

        try (Workspace otra = Workspace.at(raiz)) {
            assertThat(otra.snapshot().contains(new ClassName("Carrito"))).isFalse();
        }
    }

    /** D-032/D-037: el candado no se toma a través de un enlace; el servidor no escribe fuera del proyecto. */
    @Test
    void abrirFallaSiElDirectorioDelProtocoloEsUnEnlaceSimbolico(@TempDir Path afuera) throws IOException {
        Files.createSymbolicLink(raiz.resolve(".oop-protocol"), afuera);

        assertThatThrownBy(() -> Workspace.at(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("enlace").hasMessageContaining(".oop-protocol");
        try (var archivos = Files.list(afuera)) {
            assertThat(archivos).isEmpty();
        }
    }

    private static DomainSnapshot fotoDe(Path raiz) {
        try (Workspace workspace = Workspace.at(raiz)) {
            return workspace.snapshot();
        }
    }

    private static void esperar(CountDownLatch senal) {
        try {
            if (!senal.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("la señal no llegó");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
