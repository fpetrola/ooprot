package com.github.fpetrola.ooprot.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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
        assertThat(Workspace.at(raiz).snapshot().contains(new ClassName("Carrito"))).isFalse();
    }

    @Test
    void laFotoSoloIncluyeElPaqueteDeDominio() throws IOException {
        new Dominios(raiz).con("tuslibros");
        Files.createDirectories(raiz.resolve("src/main/java/com/empresa/proyecto/app"));
        Files.writeString(raiz.resolve("src/main/java/com/empresa/proyecto/app/Fuera.java"),
                "package com.empresa.proyecto.app; public class Fuera {}");

        DomainSnapshot foto = Workspace.at(raiz).snapshot();

        assertThat(foto.contains(new ClassName("Carrito"))).isTrue();
        assertThat(foto.contains(new ClassName("Fuera"))).isFalse();
    }

    @Test
    void escribeUnConjuntoDeCambiosYEjecutaElPasoFinal() throws IOException {
        Workspace workspace = Workspace.at(raiz);
        Path archivo = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Editorial.java");
        boolean[] pasoFinal = {false};

        workspace.commit(ChangeSet.empty().writing(archivo, "class Editorial {}"), () -> pasoFinal[0] = true);

        assertThat(Files.readString(raiz.resolve(archivo))).isEqualTo("class Editorial {}");
        assertThat(pasoFinal[0]).isTrue();
    }

    @Test
    void noEscribeNadaFueraDelPaqueteDeDominio() {
        Workspace workspace = Workspace.at(raiz);
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(Path.of("pom.xml"), "<project/>"), () -> { }))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pom.xml");
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    @Test
    void noEscribeConUnaRutaQueSaleDelDominioConPuntoPunto() {
        Workspace workspace = Workspace.at(raiz);
        Path escape = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("../../../../../../pom.xml");

        assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(escape, "<project/>"), () -> { }))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(raiz.resolve("pom.xml")).doesNotExist();
    }

    @Test
    void noEscribeConUnaRutaAbsoluta(@TempDir Path afuera) {
        Workspace workspace = Workspace.at(raiz);
        Path absoluta = afuera.resolve("Intruso.java");

        assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(absoluta, "class Intruso {}"), () -> { }))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(absoluta).doesNotExist();
    }

    @Test
    void noEscribeAtravesDeUnEnlaceSimbolicoQueSaleDelDominio(@TempDir Path afuera) throws IOException {
        new Dominios(raiz).con("tuslibros");
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("sub"), afuera);
        Workspace workspace = Workspace.at(raiz);
        Path atravesDelEnlace = Dominios.DIRECTORIO_DEL_DOMINIO.resolve("sub/Intruso.java");

        assertThatThrownBy(() -> workspace.commit(ChangeSet.empty().writing(atravesDelEnlace, "class Intruso {}"), () -> { }))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("enlace");
        assertThat(afuera.resolve("Intruso.java")).doesNotExist();
    }

    @Test
    void noEscribeSobreUnArchivoQueEsUnEnlaceSimbolico(@TempDir Path afuera) throws IOException {
        new Dominios(raiz).con("tuslibros");
        Path secreto = Files.writeString(afuera.resolve("Secreto.java"), "class Secreto {}");
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Secreto.java"), secreto);
        Workspace workspace = Workspace.at(raiz);

        assertThatThrownBy(() -> workspace.commit(ChangeSet.empty()
                .writing(Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Secreto.java"), "class Secreto { int x; }"), () -> { }))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(Files.readString(secreto)).isEqualTo("class Secreto {}");
    }

    @Test
    void laFotoNoLeeArchivosQueSonEnlacesSimbolicos(@TempDir Path afuera) throws IOException {
        new Dominios(raiz).con("tuslibros");
        Path ajeno = Files.writeString(afuera.resolve("Ajeno.java"),
                "package com.empresa.proyecto.domain; public class Ajeno {}");
        Files.createSymbolicLink(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Ajeno.java"), ajeno);

        DomainSnapshot foto = Workspace.at(raiz).snapshot();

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

        Workspace workspace = Workspace.at(raiz);

        try (var archivos = Files.list(dominio)) {
            assertThat(archivos.map(ruta -> ruta.getFileName().toString())).noneMatch(nombre -> nombre.startsWith("."));
        }
        Path rescatado = workspace.protocolFile("recovered").resolve(".Cajero.java." + uuid + ".oop-bak");
        assertThat(Files.readString(rescatado)).isEqualTo("class Cajero {}");
        assertThat(workspace.snapshot().contains(new ClassName("Carrito"))).isTrue();
    }

    @Test
    void ubicaLosArchivosDelProtocoloEnSuDirectorio() {
        assertThat(Workspace.at(raiz).protocolFile("audit.jsonl"))
                .isEqualTo(raiz.toAbsolutePath().normalize().resolve(".oop-protocol/audit.jsonl"));
    }
}
