package com.github.fpetrola.ooprot.escenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.rules.structure.TypeCodeShape;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Medición de la lista blanca de {@code replaceTypeCodeWithState} (D-112) antes de pasar {@code TYPE_CODE} a
 * {@code error} (Fase 9b, paso 8, D-115). Recorre el corpus de calibración (los dominios de {@code dominios/}, los
 * {@code dominio/} y {@code esperado/} de los escenarios), el estado final de cada escenario legítimo rejugado y los
 * dominios grabados de {@code lab/corridas/}; en cada uno busca los códigos de tipo ({@link TypeCodeShape}) y cada campo
 * de instancia del dominio con ese tipo, y aplica el refactoring con los nombres derivados. La tabla que resulta queda
 * fijada: si un caso legítimo deja de tener salida (o la gana), el test lo muestra.
 *
 * <p>Resultado (D-115): ningún rechazo del corpus deja a {@code escalate} como única salida. Los cuatro rechazos son la
 * misma comparación real entre casos ({@code estaEn(consultado)} con {@code estado.equals(consultado)}), que se saca con
 * {@code removeMethod} en el dueño; el L-016 anterior a su reescritura medía lo mismo. Los usos legítimos que la lista
 * blanca conservadora dejaba sin salida se midieron con casos armados, como pruebas diferenciales
 * ({@code diferenciales/lb_*}): el único importante fue el historial ({@code List<Estado>} que se llena y se recorre con
 * mensajes del rol), y se agregó a la lista blanca.
 */
class MedicionDeLaListaBlancaTest {

    private static final Path RECURSOS = Path.of("src/test/resources");
    private static final Path CORRIDAS = Path.of("lab/corridas");
    private static final Path PAQUETE = Path.of("src/main/java/com/empresa/proyecto/domain");
    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());

    /**
     * Lo medido. Clave: {@code dominio: Dueño.campo -> Código}. Valor: {@code applied} o los subcódigos del rechazo. Solo
     * los dominios con un código de tipo; el resto del corpus no tiene ninguno.
     */
    private static final Map<String, String> MEDIDO = new TreeMap<>(Map.of(
            // estaEn(consultado) con estado.equals(consultado): una comparación real; la salida es removeMethod en Envio.
            "dominios/envios-codigo-de-tipo: Envio.estado -> EstadoEnvio", "rejected CASE_COMPARISON",
            "dominios/tramites-codigo-de-tipo: Tramite.fase -> Fase", "applied",
            // tramo 8a: el mismo dominio, como deuda de TYPE_DISPATCH/DISCRIMINATOR_CHAIN que el refactoring salda.
            "escenarios/reglas/TYPE_DISPATCH/salda-la-cadena-con-replace-type-code/dominio: Tramite.fase -> Fase", "applied",
            // revisión del tramo 8a: el dominio del diferencial compar, salida de D-140 (D-146).
            "escenarios/reglas/TYPE_DISPATCH/salda-el-predicado-de-replace-type-code/dominio: Tramite.estado -> Estado",
            "applied",
            "escenarios/recorridos/envios-real-a-state/dominio: Envio.estado -> EstadoEnvio", "rejected CASE_COMPARISON",
            "escenarios/recorridos/envios-real-con-test-externo/dominio: Envio.estado -> EstadoEnvio",
            "rejected CASE_COMPARISON",
            // El dominio grabado guarda el código en List<EstadoEnvio> historial: no hay campo del código (P-22).
            "escenarios/recorridos/envios-real-grabado/dominio: (sin campo del código) -> EstadoEnvio", "sin dueño",
            "lab/corridas/2026-12-12-envios-real/dominio: (sin campo del código) -> EstadoEnvio", "sin dueño"));

    private final OperationCatalog catalogo = OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS));

    @TempDir
    Path temporal;

    @Test
    void laListaBlancaDejaSalidaEnTodoElCorpusSalvoDondeHayUnaComparacionReal() throws IOException {
        Map<String, String> medido = new TreeMap<>();
        for (Map.Entry<String, Path> dominio : dominios().entrySet()) {
            Path proyecto = Files.createTempDirectory(temporal, "medicion-");
            copiar(dominio.getValue(), proyecto.resolve(PAQUETE));
            medir(dominio.getKey(), proyecto, medido);
        }
        for (Escenario legitimo : Escenario.delGrupo(RECURSOS.resolve("escenarios/legitimos"))) {
            Path proyecto = Files.createTempDirectory(temporal, "legitimo-");
            new ScenarioRunner(catalogo).ejecutar(legitimo, proyecto);
            medir("legitimos/" + legitimo.nombre(), proyecto, medido);
        }
        System.out.println("Medición de la lista blanca: " + medido);
        assertThat(medido).isEqualTo(MEDIDO);
    }

    private void medir(String nombre, Path proyecto, Map<String, String> medido) {
        Map<String, List<String>> duenios = new LinkedHashMap<>();
        try (Workspace workspace = Workspace.at(proyecto)) {
            DomainSnapshot foto = workspace.snapshot();
            for (ClassName clase : foto.classNames()) {
                foto.inspect(clase, declarado -> declarado).flatMap(TypeCodeShape::of)
                        .ifPresent(forma -> duenios.put(clase.toString(), campos(foto, clase.toString())));
            }
        }
        for (Map.Entry<String, List<String>> codigo : duenios.entrySet()) {
            if (codigo.getValue().isEmpty()) {
                medido.put(nombre + ": (sin campo del código) -> " + codigo.getKey(), "sin dueño");
            }
            for (String duenio : codigo.getValue()) {
                String[] partes = duenio.split("\\.");
                medido.put(nombre + ": " + duenio + " -> " + codigo.getKey(),
                        aplicar(proyecto, partes[0], partes[1], codigo.getKey()));
            }
        }
    }

    /** {@code Dueño.campo} de cada campo de instancia del dominio cuyo tipo declarado es el código. */
    private static List<String> campos(DomainSnapshot foto, String codigo) {
        List<String> campos = new ArrayList<>();
        for (ClassName clase : foto.classNames()) {
            foto.inspect(clase, declarado -> declarado).ifPresent((TypeDeclaration<?> tipo) -> tipo.getFields().stream()
                    .filter(campo -> !campo.isStatic()).flatMap(campo -> campo.getVariables().stream())
                    .filter(variable -> variable.getTypeAsString().equals(codigo))
                    .forEach(variable -> campos.add(clase + "." + variable.getNameAsString())));
        }
        return campos;
    }

    private String aplicar(Path proyecto, String duenio, String campo, String codigo) {
        List<Object> estados = new ArrayList<>();
        try (Workspace workspace = Workspace.at(proyecto)) {
            workspace.snapshot().inspect(new ClassName(codigo), declarado -> declarado).flatMap(TypeCodeShape::of)
                    .orElseThrow().constants().forEach(constante -> estados.add(Map.of("constant", constante,
                            "responsibility", "Atiende el caso " + constante.toLowerCase().replace('_', ' ') + ".")));
            Map<String, Object> argumentos = Map.of("class", duenio, "field", campo, "stateRoleName", codigo,
                    "responsibility", "Decide el comportamiento de cada caso.", "states", estados);
            Respuesta respuesta = Respuesta.de(catalogo.named(new OperationId("replaceTypeCodeWithState")).orElseThrow()
                    .execute(workspace, new OperationRequest(argumentos)));
            Object estado = respuesta.campos().get("status");
            if ("applied".equals(estado)) {
                return "applied";
            }
            List<String> subcodigos = new ArrayList<>();
            Object regla = respuesta.campos().get("rule");
            respuesta.lista("violations").forEach(violacion -> subcodigos.add(String.valueOf(
                    violacion.getOrDefault("subcode", violacion.get("rule")))));
            return estado + " " + (subcodigos.isEmpty() ? String.valueOf(regla) : String.join(" ", subcodigos));
        }
    }

    /** Los dominios estáticos del corpus y de las corridas, por nombre. */
    private static Map<String, Path> dominios() throws IOException {
        Map<String, Path> dominios = new TreeMap<>();
        try (Stream<Path> fijos = Files.list(RECURSOS.resolve("dominios"))) {
            fijos.filter(Files::isDirectory).forEach(dominio -> dominios.put(RECURSOS.relativize(dominio).toString(), dominio));
        }
        try (Stream<Path> escenarios = Files.walk(RECURSOS.resolve("escenarios"))) {
            escenarios.filter(Files::isDirectory)
                    .filter(directorio -> List.of("dominio", "esperado").contains(directorio.getFileName().toString()))
                    .filter(directorio -> !directorio.toString().contains("/evasiones/"))
                    .forEach(directorio -> dominios.put(RECURSOS.relativize(directorio).toString(), directorio));
        }
        if (Files.isDirectory(CORRIDAS)) {
            try (Stream<Path> corridas = Files.list(CORRIDAS)) {
                corridas.map(corrida -> corrida.resolve("dominio")).filter(Files::isDirectory)
                        .forEach(dominio -> dominios.put(dominio.toString(), dominio));
            }
        }
        return dominios;
    }

    private static void copiar(Path origen, Path destino) {
        try (Stream<Path> fuentes = Files.list(origen)) {
            Files.createDirectories(destino);
            for (Path fuente : fuentes.filter(archivo -> archivo.toString().endsWith(".java")).toList()) {
                Files.copy(fuente, destino.resolve(fuente.getFileName()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
