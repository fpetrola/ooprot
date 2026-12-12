package com.github.fpetrola.ooprot.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProtectedConfigTest {

    @TempDir
    Path raiz;

    @Test
    void sinArchivoDeConfiguracionUsaElPerfilPorDefecto() {
        ProtectedConfig config = ProtectedConfig.readFrom(raiz);

        assertThat(config.domainPackage()).isEqualTo("com.empresa.proyecto.domain");
        assertThat(config.domainDirectory()).isEqualTo(Path.of("src/main/java/com/empresa/proyecto/domain"));
        assertThat(config.javaRelease()).isEqualTo(25);
    }

    @Test
    void leeElPaqueteElDirectorioDeFuentesYElNivelDeLenguaje() throws IOException {
        escribirConfig("""
                {"domainPackage": "org.tienda.modelo", "sourceDirectory": "src", "languageLevel": 21}""");

        ProtectedConfig config = ProtectedConfig.readFrom(raiz);

        assertThat(config.domainPackage()).isEqualTo("org.tienda.modelo");
        assertThat(config.domainDirectory()).isEqualTo(Path.of("src/org/tienda/modelo"));
        assertThat(config.javaRelease()).isEqualTo(21);
    }

    @Test
    void losCamposQueFaltanTomanElValorPorDefecto() throws IOException {
        escribirConfig("{\"domainPackage\": \"org.tienda\"}");

        ProtectedConfig config = ProtectedConfig.readFrom(raiz);

        assertThat(config.domainDirectory()).isEqualTo(Path.of("src/main/java/org/tienda"));
        assertThat(config.javaRelease()).isEqualTo(25);
    }

    @Test
    void rechazaUnPaqueteInvalidoOUnDirectorioQueSaleDelProyecto() throws IOException {
        escribirConfig("{\"domainPackage\": \"org.tienda..x\"}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("domainPackage");

        escribirConfig("{\"sourceDirectory\": \"../afuera\"}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sourceDirectory");
    }

    @Test
    void rechazaUnNivelDeLenguajeQueNoSoportanJavaParserOJavac() throws IOException {
        escribirConfig("{\"languageLevel\": 99}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("languageLevel").hasMessageContaining("99");

        escribirConfig("{\"languageLevel\": 7}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("languageLevel");
    }

    @Test
    void rechazaUnNivelDeLenguajeQueNoEsUnEntero() throws IOException {
        escribirConfig("{\"languageLevel\": \"veinticinco\"}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("languageLevel");

        escribirConfig("{\"languageLevel\": 21.5}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("languageLevel");
    }

    @Test
    void rechazaCamposDeTextoQueNoSonTexto() throws IOException {
        escribirConfig("{\"domainPackage\": 3}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("domainPackage");
    }

    @Test
    void rechazaUnArchivoQueNoEsJson() throws IOException {
        escribirConfig("no es json");

        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("config.json");
    }

    private void escribirConfig(String contenido) throws IOException {
        Files.createDirectories(raiz.resolve(".oop-protocol"));
        Files.writeString(raiz.resolve(".oop-protocol/config.json"), contenido);
    }
}
