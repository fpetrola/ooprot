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

    // --- Fase 4: umbrales de Lanza y Marinescu de las reglas de diseño (P-10) ---

    @Test
    void sinArchivoLosUmbralesDeDisenoSonLosDeLanzaYMarinescu() {
        RuleSettings reglas = ProtectedConfig.readFrom(raiz).ruleSettings();

        assertThat(reglas.featureEnvyFewForeignData()).isEqualTo(2);
        assertThat(reglas.featureEnvyLocalityBelow()).isEqualTo(1.0 / 3);
        assertThat(reglas.featureEnvyFewProviders()).isEqualTo(2);
        assertThat(reglas.godClassFewForeignData()).isEqualTo(5);
        assertThat(reglas.godClassVeryHighComplexity()).isEqualTo(47);
        assertThat(reglas.godClassCohesionBelow()).isEqualTo(1.0 / 3);
        assertThat(reglas.godClassManyPublicMessages()).isEqualTo(10);
        assertThat(reglas.dataClassWeightBelow()).isEqualTo(1.0 / 3);
        assertThat(reglas.dataClassFewPublicData()).isEqualTo(2);
        assertThat(reglas.dataClassManyPublicData()).isEqualTo(5);
        assertThat(reglas.dataClassHighComplexity()).isEqualTo(31);
        assertThat(reglas.dataClassVeryHighComplexity()).isEqualTo(47);
        assertThat(reglas.antiFragmentationMaxTrivialPrivateMethods()).isEqualTo(2);
    }

    @Test
    void losUmbralesDeDisenoSeConfiguranYSeValidan() throws IOException {
        escribirConfig("""
                {"rules": {"featureEnvy": {"fewForeignData": 3, "localityBelow": 0.25},
                           "godClass": {"veryHighComplexity": 60, "manyPublicMessages": 12}}}""");
        RuleSettings reglas = ProtectedConfig.readFrom(raiz).ruleSettings();
        assertThat(reglas.featureEnvyFewForeignData()).isEqualTo(3);
        assertThat(reglas.featureEnvyLocalityBelow()).isEqualTo(0.25);
        assertThat(reglas.godClassVeryHighComplexity()).isEqualTo(60);
        assertThat(reglas.godClassCohesionBelow()).isEqualTo(1.0 / 3);
        assertThat(reglas.godClassManyPublicMessages()).isEqualTo(12);

        escribirConfig("{\"rules\": {\"featureEnvy\": {\"localityBelow\": 1.5}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.featureEnvy.localityBelow");

        escribirConfig("{\"rules\": {\"dataClass\": {\"fewPublicData\": \"dos\"}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.dataClass.fewPublicData");
    }

    // --- Fase 7: léxico, pesos y umbrales del puntaje de identidad (plan §8.6) ---

    @Test
    void sinArchivoElPuntajeDeIdentidadTieneSusPesosYUmbralesPorDefecto() {
        RuleSettings reglas = ProtectedConfig.readFrom(raiz).ruleSettings();

        assertThat(reglas.identityLexicon()).contains("Id", "Codigo", "Clave", "Key", "Token", "Uuid", "Referencia");
        assertThat(reglas.identityLexicon()).doesNotContain("Legajo", "Credencial", "Ticket");
        assertThat(reglas.identityCompoundLexicon()).containsExactly("Numero", "Nro", "Number");
        assertThat(reglas.identifierNames()).contains("isbn", "sku", "dni", "cuit");
        assertThat(reglas.identityWeightOpaqueToken()).isEqualTo(2);
        assertThat(reglas.identityWeightNameAffix()).isEqualTo(1);
        assertThat(reglas.identityWeightNameCorrelation()).isEqualTo(2);
        assertThat(reglas.identityWeightReferenceByValue()).isEqualTo(2);
        assertThat(reglas.identityWeightMinting()).isEqualTo(1);
        assertThat(reglas.identityReviewAt()).isEqualTo(3);
        assertThat(reglas.identityRejectAt()).isEqualTo(4);
    }

    @Test
    void elPuntajeDeIdentidadSeConfiguraYSeValida() throws IOException {
        escribirConfig("""
                {"rules": {"identity": {"lexicon": ["Id"], "weights": {"minting": 2}, "rejectAt": 5}}}""");
        RuleSettings reglas = ProtectedConfig.readFrom(raiz).ruleSettings();
        assertThat(reglas.identityLexicon()).containsExactly("Id");
        assertThat(reglas.identityWeightMinting()).isEqualTo(2);
        assertThat(reglas.identityWeightOpaqueToken()).isEqualTo(2);
        assertThat(reglas.identityRejectAt()).isEqualTo(5);

        escribirConfig("{\"rules\": {\"identity\": {\"weights\": {\"opaqueToken\": 0}}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.identity.weights.opaqueToken");

        escribirConfig("{\"rules\": {\"identity\": {\"reviewAt\": 5, \"rejectAt\": 4}}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rules.identity.reviewAt");
    }

    // --- Fase 9: roles.approvedPorts ---

    @Test
    void sinSeccionDeRolesNoHayPuertosAprobados() throws IOException {
        assertThat(ProtectedConfig.readFrom(raiz).approvedPorts()).isEmpty();

        escribirConfig("{\"domainPackage\": \"org.tienda\"}");
        assertThat(ProtectedConfig.readFrom(raiz).approvedPorts()).isEmpty();
    }

    @Test
    void leeLosPuertosAprobadosDeLaSeccionRoles() throws IOException {
        escribirConfig("{\"roles\": {\"approvedPorts\": [\"Reloj\", \"Notificador\"]}}");

        assertThat(ProtectedConfig.readFrom(raiz).approvedPorts()).containsExactly("Reloj", "Notificador");
    }

    @Test
    void rechazaUnaListaDePuertosMalFormada() throws IOException {
        escribirConfig("{\"roles\": {\"approvedPorts\": \"Reloj\"}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("roles.approvedPorts");

        escribirConfig("{\"roles\": {\"approvedPorts\": [\"Reloj\", 3]}}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("roles.approvedPorts");

        escribirConfig("{\"roles\": []}");
        assertThatThrownBy(() -> ProtectedConfig.readFrom(raiz)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("roles");
    }

    private void escribirConfig(String contenido) throws IOException {
        Files.createDirectories(raiz.resolve(".oop-protocol"));
        Files.writeString(raiz.resolve(".oop-protocol/config.json"), contenido);
    }
}
