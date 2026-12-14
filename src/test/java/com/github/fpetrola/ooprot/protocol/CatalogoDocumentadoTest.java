package com.github.fpetrola.ooprot.protocol;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;

/**
 * {@code wiki/OPERACIONES.md} documenta el catálogo que publica el servidor (plan §4, Fase 5): toda operación
 * registrada tiene su fila en el índice y su sección; toda operación que el índice da por disponible (no
 * "planificada" ni "opcional") está registrada; y cada refactoring no disponible tiene su fila en la tabla "Cómo
 * lograr el efecto con las operaciones disponibles".
 */
class CatalogoDocumentadoTest {

    private static final Path DOCUMENTO = Path.of("wiki/OPERACIONES.md");
    private static final Pattern FILA_DEL_INDICE = Pattern.compile("^\\| \\[(\\w+)\\]\\(#\\w+\\) \\| [^|]+ \\| ([^|]+) \\|$");
    private static final Pattern SECCION = Pattern.compile("^#{3,4} (\\w+)$");
    private static final Pattern FILA_DE_ALTERNATIVAS = Pattern.compile("^\\| `(\\w+)` \\| .+ \\|$");

    private final List<String> registradas = new ArrayList<>();
    private final List<String> noDisponibles = new ArrayList<>();
    private List<String> lineas;

    @BeforeEach
    void leer() throws IOException {
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        OperationCatalog.production(reglas, new WritePipeline(new InMemoryCompiler(), reglas))
                .forEach(operacion -> operacion.describeOn((nombre, descripcion, parametros) -> {
                    registradas.add(nombre.toString());
                    if (descripcion.contains("NOT_AVAILABLE_IN_PHASE")) {
                        noDisponibles.add(nombre.toString());
                    }
                    return nombre;
                }));
        lineas = Files.readAllLines(DOCUMENTO);
    }

    @Test
    void todaOperacionRegistradaTieneFilaEnElIndiceYSeccion() {
        assertThat(indice().keySet()).containsAll(registradas);
        assertThat(secciones()).containsAll(registradas);
    }

    @Test
    void todaOperacionQueElIndiceDaPorDisponibleEstaRegistrada() {
        List<String> disponibles = indice().entrySet().stream()
                .filter(fila -> !fila.getValue().contains("planificada") && !fila.getValue().contains("opcional"))
                .map(Map.Entry::getKey).toList();

        assertThat(registradas).containsExactlyInAnyOrderElementsOf(disponibles);
    }

    @Test
    void todaFilaDelIndiceTieneSuSeccion() {
        assertThat(secciones()).containsAll(indice().keySet());
    }

    @Test
    void cadaRefactoringNoDisponibleDiceComoLograrSuEfecto() {
        List<String> alternativas = new ArrayList<>();
        lineas.forEach(linea -> {
            Matcher fila = FILA_DE_ALTERNATIVAS.matcher(linea);
            if (fila.matches()) {
                alternativas.add(fila.group(1));
            }
        });

        assertThat(noDisponibles).as("moveMethod y extractClass; replacePrimitiveWithObject es real desde D-153").hasSize(2);
        assertThat(alternativas).containsAll(noDisponibles);
    }

    private Map<String, String> indice() {
        Map<String, String> filas = new LinkedHashMap<>();
        lineas.forEach(linea -> {
            Matcher fila = FILA_DEL_INDICE.matcher(linea);
            if (fila.matches()) {
                filas.put(fila.group(1), fila.group(2));
            }
        });
        return filas;
    }

    private List<String> secciones() {
        List<String> secciones = new ArrayList<>();
        lineas.forEach(linea -> {
            Matcher seccion = SECCION.matcher(linea);
            if (seccion.matches()) {
                secciones.add(seccion.group(1));
            }
        });
        return secciones;
    }
}
