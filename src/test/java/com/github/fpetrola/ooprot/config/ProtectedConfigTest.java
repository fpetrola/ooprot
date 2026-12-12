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

    // --- Fase 3: léxicos, umbrales y listas blancas de las reglas (perfil por defecto embebido) ---

    @Test
    void sinArchivoLasReglasTienenLexicosEnEspanolEIngles() {
        RuleSettings reglas = ProtectedConfig.readFrom(raiz).ruleSettings();

        assertThat(reglas.forbiddenNameSuffixes()).contains("Service", "Manager", "Helper", "Util", "Handler", "Processor",
                "Controller", "Data", "Info", "DTO", "Impl", "Gestor", "Manejador");
        assertThat(reglas.forbiddenNamePrefixes()).contains("Servicio", "Gestor", "Ayudante", "Datos");
        assertThat(reglas.responsibilityConnectors()).contains("y además", "también", "and also", "as well as");
        assertThat(reglas.maxResponsibilityWords()).isEqualTo(25);
        assertThat(reglas.reservedSelectorPrefixes()).containsExactly("get", "set", "is", "obtener", "establecer");
        assertThat(reglas.reservedSelectorNames()).containsExactly("equals", "hashCode", "toString");
        assertThat(reglas.primitiveTypes()).contains("java.lang.String", "java.lang.Object", "java.lang.Long",
                "java.math.BigDecimal");
        assertThat(reglas.fluentTypes()).contains("java.util.stream.*", "java.math.BigDecimal", "java.util.Optional",
                "java.util.Collection", "java.util.Map");
        assertThat(reglas.staticCallWhitelist()).contains("java.util.List", "java.util.stream.*", "java.lang.Math")
                .doesNotContain("java.lang.System", "java.lang.Thread", "java.lang.Class");
    }

    @Test
    void unaListaDeLaConfigReemplazaALaDelPerfilYLasDemasQuedanPorDefecto() throws IOException {
        escribirConfig("""
                {"rules": {"naming": {"forbiddenSuffixes": ["Coordinador"], "maxResponsibilityWords": 12},
                           "reservedSelectors": {"prefixes": ["get"]}}}""");

        RuleSettings reglas = ProtectedConfig.readFrom(raiz).ruleSettings();

        assertThat(reglas.forbiddenNameSuffixes()).containsExactly("Coordinador");
        assertThat(reglas.maxResponsibilityWords()).isEqualTo(12);
        assertThat(reglas.reservedSelectorPrefixes()).containsExactly("get");
        assertThat(reglas.reservedSelectorNames()).containsExactly("equals", "hashCode", "toString");
        assertThat(reglas.forbiddenNamePrefixes()).contains("Servicio");
    }

    @Test
    void rechazaUnaSeccionDeReglasMalFormada() throws IOException {
        escribirConfig("{\"rules\": {\"naming\": {\"forbiddenSuffixes\": \"Service\"}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.naming.forbiddenSuffixes");

        escribirConfig("{\"rules\": {\"naming\": {\"forbiddenSuffixes\": [3]}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.naming.forbiddenSuffixes");

        escribirConfig("{\"rules\": {\"naming\": {\"maxResponsibilityWords\": 0}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.naming.maxResponsibilityWords");

        escribirConfig("{\"rules\": []}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules");
    }

    private void escribirConfig(String contenido) throws IOException {
        Files.createDirectories(raiz.resolve(".oop-protocol"));
        Files.writeString(raiz.resolve(".oop-protocol/config.json"), contenido);
    }
}
