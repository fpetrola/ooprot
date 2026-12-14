package com.github.fpetrola.ooprot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test de contrato (plan, Fases 2, 4 y 9): las respuestas de las consultas, de las escrituras de
 * modelado y comportamiento y de las de polimorfismo y refactoring (Fases 9a y 9b) coinciden en forma con los ejemplos JSON de {@code wiki/mcp2.md}. Se toma de cada sección la solicitud y la respuesta de
 * ejemplo, se quitan las elisiones ({@code ...}) y se verifica que la respuesta real tenga cada campo
 * del ejemplo con el mismo tipo JSON, recursivamente; {@code op} y {@code status} tienen que ser iguales.
 */
class ContratoConMcp2Test {

    private static final Path MCP2 = Path.of("wiki/mcp2.md");
    private static final Pattern BLOQUE_JSON = Pattern.compile("```json\\n(.*?)```", Pattern.DOTALL);
    private static final Pattern ELISION = Pattern.compile(",\\s*\\.\\.\\.(?=\\s*[}\\]])");

    private final JsonMapper json = JsonMapper.builder().build();
    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());

    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void dominioDeLosEjemplos() {
        workspace = Workspace.at(new Dominios(raiz).con("contrato"));
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void describeModelTieneLaFormaDelEjemplo() throws IOException {
        Ejemplo ejemplo = ejemploDe("describeModel");
        JsonNode real = responder("describeModel", ejemplo.solicitud());

        assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
        JsonNode cajeroDelEjemplo = ejemplo.respuesta().path("classes").get(0);
        JsonNode cajeroReal = conNombre(real.path("classes"), cajeroDelEjemplo.path("name").asString());
        cajeroDelEjemplo.propertyNames().forEach(campo ->
                assertThat(cajeroReal.path(campo)).as(campo).isEqualTo(cajeroDelEjemplo.path(campo)));
    }

    @Test
    void readSourceTieneLaFormaDelEjemplo() throws IOException {
        Ejemplo ejemplo = ejemploDe("readSource");
        JsonNode real = responder("readSource", ejemplo.solicitud());

        assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
        assertThat(real.path("class")).isEqualTo(ejemplo.respuesta().path("class"));
    }

    @Test
    void smellsTieneLaFormaDelEjemplo() throws IOException {
        Ejemplo ejemplo = ejemploDe("smells");
        JsonNode real = responder("smells", ejemplo.solicitud());

        assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
        assertThat(real.path("class")).isEqualTo(ejemplo.respuesta().path("class"));
        assertThat(real.path("smells")).isEqualTo(ejemplo.respuesta().path("smells"));
    }

    // --- Fase 4: los cuatro ejemplos de modelado y comportamiento y el rechazo FEATURE_ENVY de "Cómo funciona" ---

    @Test
    void defineValueObjectTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace modelado = dominio("contrato-modelado")) {
            Ejemplo ejemplo = ejemploDe("defineValueObject");
            JsonNode real = responderEn(modelado, "defineValueObject", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    @Test
    void defineConceptTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace modelado = dominio("contrato-modelado")) {
            responderEn(modelado, "defineValueObject", ejemploDe("defineValueObject").solicitud(), true);
            Ejemplo ejemplo = ejemploDe("defineConcept");
            JsonNode real = responderEn(modelado, "defineConcept", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    @Test
    void defineMessageTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace modelado = dominio("contrato-modelado")) {
            responderEn(modelado, "defineValueObject", ejemploDe("defineValueObject").solicitud(), true);
            responderEn(modelado, "defineConcept", ejemploDe("defineConcept").solicitud(), true);
            responderEn(modelado, "defineValueObject", json.readTree("""
                    { "name": "Cantidad", "fields": [{ "name": "unidades", "type": "int" }], "invariants": ["unidades > 0"],
                      "operations": [{ "selector": "totalPara", "params": [{ "name": "precio", "type": "Dinero" }],
                        "returnType": "Dinero",
                        "body": "Dinero total = Dinero.CERO; for (int vez = 0; vez < unidades; vez++) { total = total.sumar(precio); } return total;" }] }
                    """), true);
            responderEn(modelado, "defineConcept", json.readTree("""
                    { "name": "Carrito", "responsibility": "Junta los libros que un cliente quiere comprar.",
                      "collaborators": [{ "name": "catalogo", "type": "Catalogo" },
                                        { "name": "cantidades", "type": "Map<Libro, Cantidad>", "internal": true }],
                      "messages": [{ "selector": "agregar", "params": ["Libro", "Cantidad"], "returnType": "void",
                                     "body": "cantidades.put(libro, cantidad);" }] }
                    """), true);
            Ejemplo ejemplo = ejemploDe("defineMessage");
            JsonNode real = responderEn(modelado, "defineMessage", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    @Test
    void addCollaboratorTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace colaborador = dominio("contrato-colaborador")) {
            Ejemplo ejemplo = ejemploDe("addCollaborator");
            JsonNode real = responderEn(colaborador, "addCollaborator", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    @Test
    void elRechazoPorEnvidiaTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace envidia = dominio("contrato-envidia")) {
            JsonNode real = responderEn(envidia, "defineMessage", json.readTree("""
                    { "class": "Cajero", "selector": "total", "params": ["Carrito"], "returnType": "Dinero", "visibility": "public",
                      "body": "return carrito.subtotal().sumar(carrito.impuestos()).sumar(carrito.envio()).sumar(carrito.recargo());" }
                    """), false);
            JsonNode ejemplo = bloqueCon("\"rule\": \"FEATURE_ENVY\"");

            assertThat(diferenciasDeForma(ejemplo, real, "$")).isEmpty();
            assertThat(real.path("rule")).isEqualTo(ejemplo.path("rule"));
            assertThat(real.path("reason")).isEqualTo(ejemplo.path("reason"));
            assertThat(real.path("evidence").get(0).path("ATFD")).isEqualTo(ejemplo.path("evidence").get(0).path("ATFD"));
            assertThat(real.path("evidence").get(0).path("LAA")).isEqualTo(ejemplo.path("evidence").get(0).path("LAA"));
            assertThat(real.path("required").asString()).contains("defineMessage(Carrito, 'total'");
            assertThat(real.path("not_valid").toString()).contains(ejemplo.path("not_valid").get(0).asString(),
                    ejemplo.path("not_valid").get(1).asString());
        }
    }

    // --- Fase 9a: los ejemplos de polimorfismo y de los dos refactorings disponibles ---

    @Test
    void defineRoleTieneLaFormaDelEjemplo() throws IOException {
        Path raizDelPuerto = new Dominios(Files.createTempDirectory(raiz, "roles")).con("roles");
        Files.createDirectories(raizDelPuerto.resolve(".oop-protocol"));
        Files.writeString(raizDelPuerto.resolve(".oop-protocol/config.json"), """
                {"roles": {"approvedPorts": ["Reloj"]}}
                """);
        try (Workspace roles = Workspace.at(raizDelPuerto)) {
            Ejemplo ejemplo = ejemploDe("defineRole");
            JsonNode real = responderEn(roles, "defineRole", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
            assertThat(responderEn(roles, "validateSession", json.readTree("{}"), true).path("status").asString())
                    .as("un puerto aprobado sin implementadores cierra la sesión").isEqualTo("ok");
        }
    }

    @Test
    void addImplementorTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace roles = dominio("roles")) {
            Ejemplo ejemplo = ejemploDe("addImplementor");
            JsonNode real = responderEn(roles, "addImplementor", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    @Test
    void generalizeCollaboratorTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace roles = dominio("roles")) {
            responderEn(roles, "addImplementor", ejemploDe("addImplementor").solicitud(), true);
            // Cliente.puedePagar le pide a su vale algo que no es del rol: hay que reescribirlo antes de generalizar.
            responderEn(roles, "generalizeCollaborator", ejemploDe("generalizeCollaborator").solicitud(), false);
            responderEn(roles, "removeMethod", json.readTree("""
                    { "class": "Cliente", "selector": "puedePagar" }
                    """), true);
            responderEn(roles, "defineMessage", json.readTree("""
                    { "class": "Cliente", "selector": "puedePagar", "params": [{ "name": "importe", "type": "Dinero" }],
                      "returnType": "boolean", "visibility": "public", "body": "return medioPreferido.admite(importe);" }
                    """), true);
            Ejemplo ejemplo = ejemploDe("generalizeCollaborator");
            JsonNode real = responderEn(roles, "generalizeCollaborator", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    @Test
    void removeMethodTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace roles = dominio("roles")) {
            Ejemplo ejemplo = ejemploDe("removeMethod");
            JsonNode real = responderEn(roles, "removeMethod", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
            int antes = real.path("metrics").path("before").path("com.empresa.proyecto.domain.Carrito").path("wmc").asInt();
            int despues = real.path("metrics").path("after").path("com.empresa.proyecto.domain.Carrito").path("wmc").asInt();
            assertThat(despues).as("el WMC baja al quitar el método").isLessThan(antes);
        }
    }

    // --- Versión 2, tramo 12a: redefineMessage sobre el dominio de roles ---

    @Test
    void redefineMessageTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace roles = dominio("roles")) {
            Ejemplo ejemplo = ejemploDe("redefineMessage");
            JsonNode real = responderEn(roles, "redefineMessage", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
            assertThat(real.path("redefinition")).isEqualTo(ejemplo.respuesta().path("redefinition"));
        }
    }

    // --- Versión 2, tramo 12b: removeClass sobre el dominio de roles ---

    @Test
    void removeClassTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace roles = dominio("roles")) {
            Ejemplo ejemplo = ejemploDe("removeClass");
            JsonNode real = responderEn(roles, "removeClass", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
            assertThat(real.path("removed").path("class")).isEqualTo(ejemplo.respuesta().path("removed").path("class"));
        }
    }

    // --- Fase 9b: replaceTypeCodeWithState sobre el dominio de envíos de la corrida real ---

    @Test
    void replaceTypeCodeWithStateTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace envios = dominio("envios-codigo-de-tipo")) {
            responderEn(envios, "removeMethod", json.readTree("""
                    { "class": "Envio", "selector": "estaEn" }
                    """), true);
            Ejemplo ejemplo = ejemploDe("replaceTypeCodeWithState");
            JsonNode real = responderEn(envios, "replaceTypeCodeWithState", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
            assertThat(responderEn(envios, "validateSession", json.readTree("{}"), true).path("status").asString())
                    .isEqualTo("ok");
        }
    }

    // --- Fase 9b: replaceConditionalWithPolymorphism hacia un rol existente ---

    @Test
    void replaceConditionalWithPolymorphismTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace medios = dominio("medios-con-condicional")) {
            Ejemplo ejemplo = ejemploDe("replaceConditionalWithPolymorphism");
            JsonNode real = responderEn(medios, "replaceConditionalWithPolymorphism", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
        }
    }

    // --- D-153: replacePrimitiveWithObject ---

    @Test
    void replacePrimitiveWithObjectTieneLaFormaDelEjemplo() throws IOException {
        try (Workspace transporte = dominio("transporte-con-texto")) {
            Ejemplo ejemplo = ejemploDe("replacePrimitiveWithObject");
            JsonNode real = responderEn(transporte, "replacePrimitiveWithObject", ejemplo.solicitud(), true);

            assertThat(diferenciasDeForma(ejemplo.respuesta(), real, "$")).isEmpty();
            assertThat(real.path("files")).isEqualTo(ejemplo.respuesta().path("files"));
            assertThat(responderEn(transporte, "validateSession", json.readTree("{}"), true).path("status").asString())
                    .isEqualTo("ok");
        }
    }

    private Workspace dominio(String nombre) throws IOException {
        return Workspace.at(new Dominios(Files.createTempDirectory(raiz, nombre)).con(nombre));
    }

    private JsonNode responderEn(Workspace destino, String operacion, JsonNode solicitud, boolean exito) {
        @SuppressWarnings("unchecked")
        Map<String, Object> argumentos = json.convertValue(solicitud, Map.class);
        Respuesta respuesta = Respuesta.de(catalogo.named(new OperationId(operacion)).orElseThrow()
                .execute(destino, new OperationRequest(argumentos)));
        assertThat(respuesta.exito()).as("respuesta de " + operacion + ": " + respuesta.campos()).isEqualTo(exito);
        return json.valueToTree(respuesta.campos());
    }

    /** El bloque JSON de mcp2.md que contiene el texto dado (los ejemplos fuera de las secciones de operación). */
    private JsonNode bloqueCon(String texto) throws IOException {
        Matcher bloques = BLOQUE_JSON.matcher(Files.readString(MCP2));
        while (bloques.find()) {
            if (bloques.group(1).contains(texto)) {
                return json.readTree(ELISION.matcher(bloques.group(1)).replaceAll(""));
            }
        }
        throw new AssertionError("mcp2.md no tiene un bloque JSON con " + texto);
    }

    private JsonNode responder(String operacion, JsonNode solicitud) {
        @SuppressWarnings("unchecked")
        Map<String, Object> argumentos = json.convertValue(solicitud, Map.class);
        Respuesta respuesta = Respuesta.de(catalogo.named(new OperationId(operacion)).orElseThrow()
                .execute(workspace, new OperationRequest(argumentos)));
        assertThat(respuesta.exito()).as("respuesta de " + operacion + ": " + respuesta.campos()).isTrue();
        return json.valueToTree(respuesta.campos());
    }

    /** Lo que falta o tiene otro tipo en la respuesta real respecto del ejemplo. */
    private static List<String> diferenciasDeForma(JsonNode ejemplo, JsonNode real, String ruta) {
        List<String> diferencias = new ArrayList<>();
        if (ejemplo.getNodeType() != real.getNodeType()) {
            diferencias.add(ruta + ": se esperaba " + ejemplo.getNodeType() + " y es " + real.getNodeType());
            return diferencias;
        }
        if (ejemplo.isObject()) {
            for (String campo : ejemplo.propertyNames()) {
                String presente = campoReal(real, campo);
                if (presente == null) {
                    diferencias.add(ruta + "." + campo + ": falta");
                } else {
                    diferencias.addAll(diferenciasDeForma(ejemplo.path(campo), real.path(presente), ruta + "." + campo));
                }
            }
            if (ruta.equals("$")) {
                for (String fijo : List.of("op", "status")) {
                    if (!ejemplo.path(fijo).equals(real.path(fijo))) {
                        diferencias.add("$." + fijo + ": se esperaba " + ejemplo.path(fijo) + " y es " + real.path(fijo));
                    }
                }
            }
        } else if (ejemplo.isArray() && !ejemplo.isEmpty()) {
            if (real.isEmpty()) {
                diferencias.add(ruta + ": el ejemplo trae elementos y la respuesta ninguno");
            } else {
                Iterator<JsonNode> elementos = ejemplo.iterator();
                while (elementos.hasNext()) {
                    diferencias.addAll(diferenciasDeForma(elementos.next(), real.get(0), ruta + "[]"));
                }
            }
        }
        return diferencias;
    }

    /**
     * El campo de la respuesta real que corresponde al del ejemplo; un campo abreviado {@code "...Catalogo"}
     * (un nombre calificado elidido) corresponde al que termina en {@code .Catalogo}.
     */
    private static String campoReal(JsonNode real, String campo) {
        if (real.has(campo)) {
            return campo;
        }
        if (campo.startsWith("...")) {
            String sufijo = "." + campo.substring(3);
            return real.propertyNames().stream().filter(nombre -> nombre.endsWith(sufijo)).findFirst().orElse(null);
        }
        return null;
    }

    private static JsonNode conNombre(JsonNode clases, String nombre) {
        for (JsonNode clase : clases) {
            if (clase.path("name").asString().equals(nombre)) {
                return clase;
            }
        }
        throw new AssertionError("La respuesta no tiene la clase " + nombre + ": " + clases);
    }

    /** La solicitud y la respuesta de ejemplo de la sección {@code #### <operación>} de mcp2.md. */
    private Ejemplo ejemploDe(String operacion) throws IOException {
        String documento = Files.readString(MCP2);
        int inicio = documento.indexOf("#### " + operacion + "\n");
        assertThat(inicio).as("sección de " + operacion + " en mcp2.md").isNotNegative();
        int fin = documento.indexOf("\n#", inicio + 1);
        String seccion = documento.substring(inicio, fin < 0 ? documento.length() : fin);
        Matcher bloques = BLOQUE_JSON.matcher(seccion);
        List<JsonNode> ejemplos = new ArrayList<>();
        while (bloques.find()) {
            ejemplos.add(json.readTree(ELISION.matcher(bloques.group(1)).replaceAll("")));
        }
        assertThat(ejemplos).as("solicitud y respuesta de " + operacion).hasSize(2);
        return new Ejemplo(ejemplos.get(0), ejemplos.get(1));
    }

    private record Ejemplo(JsonNode solicitud, JsonNode respuesta) {
    }
}
