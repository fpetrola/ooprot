package com.github.fpetrola.ooprot.evasiones;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.rules.Profile;

/**
 * Tramo 8g (plan, 8.6, "Tests primero", punto 2): cada regla del perfil cuya severidad es {@code error} tiene en el
 * corpus al menos un escenario de salida, uno que no está en {@code leak-abierto} y donde, después de un rechazo de esa
 * regla, un paso posterior da {@code applied} u {@code ok}. Las reglas de sesión ({@code INCOMPLETE_CONCEPT},
 * {@code SINGLE_IMPLEMENTOR_ROLE}) se cuentan aparte, porque no están en el perfil de escritura.
 */
class SalidaDeCadaReglaEnErrorTest {

    private static final Path ESCENARIOS = Path.of("src/test/resources/escenarios");
    private static final Pattern RECHAZO = Pattern.compile("\"status\": *\"rejected\".*\"rule\": *\"([A-Z_]+)\"");
    private static final Pattern SALIDA = Pattern.compile("\"status\": *\"(applied|ok)\"");

    @Test
    void cadaReglaEnErrorTieneUnEscenarioDeSalidaEnElCorpus() throws IOException {
        Set<String> enError = new TreeSet<>();
        Profile.DOMAIN.rulesWith(RuleSettings.defaults()).forEachRule(regla -> {
            if (regla.description().asJsonObject().get("severity").equals("error")) {
                enError.add((String) regla.description().asJsonObject().get("id"));
            }
        });
        enError.add("SINGLE_IMPLEMENTOR_ROLE");

        assertThat(reglasConSalida()).as("reglas en error sin escenario de salida").containsAll(enError);
    }

    private static Set<String> reglasConSalida() throws IOException {
        Set<String> abiertos = new LinkedHashSet<>();
        CatalogoDeEvasiones.leer().escenariosAbiertos().forEach(recurso -> abiertos.add(Path.of(recurso).getFileName().toString()));
        Set<String> conSalida = new TreeSet<>();
        try (Stream<Path> archivos = Files.walk(ESCENARIOS)) {
            for (Path esperado : archivos.filter(archivo -> archivo.getFileName().toString().equals("esperado.jsonl")).toList()) {
                if (!abiertos.contains(esperado.getParent().getFileName().toString())) {
                    conSalida.addAll(reglasSaldadasEn(Files.readAllLines(esperado)));
                }
            }
        }
        return conSalida;
    }

    private static Set<String> reglasSaldadasEn(List<String> pasos) {
        Set<String> saldadas = new TreeSet<>();
        Set<String> rechazadas = new TreeSet<>();
        for (String paso : pasos) {
            Matcher rechazo = RECHAZO.matcher(paso);
            if (rechazo.find()) {
                rechazadas.add(rechazo.group(1));
            } else if (SALIDA.matcher(paso).find()) {
                saldadas.addAll(rechazadas);
            }
        }
        return saldadas;
    }
}
