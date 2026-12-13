package com.github.fpetrola.ooprot.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import com.github.javaparser.ParserConfiguration;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * La configuración del perfil, en {@code .oop-protocol/config.json} del proyecto gobernado. El
 * servidor solo la lee; la edita un humano. Si falta, rige el perfil por defecto. Tiene el paquete de
 * dominio, el directorio de fuentes, el nivel de lenguaje, (Fase 3) la sección {@code rules} y (Fase 9) la sección
 * {@code roles} con los puertos aprobados ({@code roles.approvedPorts}): los roles hacia el exterior que pueden tener
 * menos de dos implementadores en el dominio. Hasta la Fase 10, un puerto se aprueba editando este archivo a mano.
 */
public final class ProtectedConfig {

    private static final Path CONFIG_FILE = Path.of(".oop-protocol", "config.json");
    private static final String DEFAULT_DOMAIN_PACKAGE = "com.empresa.proyecto.domain";
    private static final String DEFAULT_SOURCE_DIRECTORY = "src/main/java";
    private static final int DEFAULT_JAVA_RELEASE = 25;
    private static final int OLDEST_JAVAC_RELEASE = 8;
    private static final Pattern PACKAGE = Pattern.compile("\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*"
            + "(\\.\\p{javaJavaIdentifierStart}\\p{javaJavaIdentifierPart}*)*");

    private final String domainPackage;
    private final Path sourceDirectory;
    private final int javaRelease;
    private final RuleSettings ruleSettings;
    private final List<String> approvedPorts;

    private ProtectedConfig(String domainPackage, Path sourceDirectory, int javaRelease, RuleSettings ruleSettings,
            List<String> approvedPorts) {
        if (!PACKAGE.matcher(domainPackage).matches()) {
            throw new IllegalArgumentException("config.json: domainPackage no es un paquete Java: '" + domainPackage + "'");
        }
        if (sourceDirectory.isAbsolute() || sourceDirectory.normalize().startsWith("..")) {
            throw new IllegalArgumentException("config.json: sourceDirectory debe ser relativo al proyecto y quedar"
                    + " dentro de él: '" + sourceDirectory + "'");
        }
        this.domainPackage = domainPackage;
        this.sourceDirectory = sourceDirectory.normalize();
        this.javaRelease = javaRelease;
        this.ruleSettings = ruleSettings;
        this.approvedPorts = List.copyOf(approvedPorts);
    }

    /** Lee la configuración del proyecto con raíz dada, o el perfil por defecto si no hay archivo. */
    public static ProtectedConfig readFrom(Path projectRoot) {
        Path file = projectRoot.resolve(CONFIG_FILE);
        if (!Files.exists(file)) {
            return new ProtectedConfig(DEFAULT_DOMAIN_PACKAGE, Path.of(DEFAULT_SOURCE_DIRECTORY), DEFAULT_JAVA_RELEASE,
                    RuleSettings.defaults(), List.of());
        }
        JsonNode json = parse(file);
        return new ProtectedConfig(
                text(json, "domainPackage", DEFAULT_DOMAIN_PACKAGE),
                Path.of(text(json, "sourceDirectory", DEFAULT_SOURCE_DIRECTORY)),
                javaRelease(json),
                RuleSettings.from(json.path("rules")),
                approvedPorts(json.path("roles")));
    }

    /** {@code roles.approvedPorts}: una lista de nombres simples de roles (puede faltar). */
    private static List<String> approvedPorts(JsonNode roles) {
        if (roles.isMissingNode()) {
            return List.of();
        }
        if (!roles.isObject()) {
            throw new IllegalArgumentException("config.json: roles debe ser un objeto: " + roles);
        }
        JsonNode ports = roles.path("approvedPorts");
        if (ports.isMissingNode()) {
            return List.of();
        }
        if (!ports.isArray()) {
            throw new IllegalArgumentException("config.json: roles.approvedPorts debe ser una lista de nombres de roles: "
                    + ports);
        }
        List<String> names = new ArrayList<>();
        for (JsonNode port : ports) {
            if (!port.isString() || port.asString().isBlank()) {
                throw new IllegalArgumentException("config.json: roles.approvedPorts debe ser una lista de nombres no vacíos: "
                        + ports);
            }
            names.add(port.asString());
        }
        return names;
    }

    private static String text(JsonNode json, String field, String fallback) {
        JsonNode value = json.path(field);
        if (value.isMissingNode()) {
            return fallback;
        }
        if (!value.isString()) {
            throw new IllegalArgumentException("config.json: " + field + " debe ser texto: " + value);
        }
        return value.asString();
    }

    /** Un entero entre 8 y la versión del JDK que corre el servidor, que JavaParser también conozca. */
    private static int javaRelease(JsonNode json) {
        JsonNode value = json.path("languageLevel");
        if (value.isMissingNode()) {
            return DEFAULT_JAVA_RELEASE;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new IllegalArgumentException("config.json: languageLevel debe ser un entero (por ejemplo 25): " + value);
        }
        int release = value.asInt();
        int newestJavac = Runtime.version().feature();
        if (release < OLDEST_JAVAC_RELEASE || release > newestJavac || !javaParserKnows(release)) {
            throw new IllegalArgumentException("config.json: languageLevel " + release + " no está soportado; se admite de "
                    + OLDEST_JAVAC_RELEASE + " a " + newestJavac);
        }
        return release;
    }

    private static boolean javaParserKnows(int release) {
        return Arrays.stream(ParserConfiguration.LanguageLevel.values())
                .anyMatch(level -> level.name().equals("JAVA_" + release));
    }

    public String domainPackage() {
        return domainPackage;
    }

    /** El directorio del paquete de dominio, relativo a la raíz del proyecto. */
    public Path domainDirectory() {
        return sourceDirectory.resolve(domainPackage.replace('.', '/'));
    }

    /** La versión de Java del dominio gobernado (nivel de lenguaje de JavaParser y {@code --release} de javac). */
    public int javaRelease() {
        return javaRelease;
    }

    /** Los léxicos, umbrales y listas blancas de las reglas de diseño (Fase 3). */
    public RuleSettings ruleSettings() {
        return ruleSettings;
    }

    /** Los roles aprobados como puertos (nombres simples): no necesitan dos implementadores en el dominio. */
    public List<String> approvedPorts() {
        return approvedPorts;
    }

    private static JsonNode parse(Path file) {
        try {
            JsonNode json = JsonMapper.builder().build().readTree(Files.readString(file));
            if (!json.isObject()) {
                throw new IllegalArgumentException("config.json: se esperaba un objeto JSON en " + file);
            }
            return json;
        } catch (JacksonException e) {
            throw new IllegalArgumentException("config.json: no es JSON válido (" + file + "): " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
