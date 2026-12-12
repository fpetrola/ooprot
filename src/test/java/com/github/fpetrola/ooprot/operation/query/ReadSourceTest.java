package com.github.fpetrola.ooprot.operation.query;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.workspace.Workspace;

class ReadSourceTest {

    private final ReadSource operacion = new ReadSource();

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void tusLibros() throws IOException {
        new Dominios(raiz).con("tuslibros");
        Files.createDirectories(raiz.resolve("src/main/java/com/empresa/proyecto/app"));
        Files.writeString(raiz.resolve("src/main/java/com/empresa/proyecto/app/Fuera.java"),
                "package com.empresa.proyecto.app; public class Fuera {}");
        workspace = Workspace.at(raiz);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void respondeASuNombreYPideLaClaseComoObligatoria() {
        assertThat(operacion.answersTo(new OperationId("readSource"))).isTrue();
        assertThat(operacion.<Object>describeOn((nombre, descripcion, parametros) -> parametros.jsonSchema().get("required")))
                .isEqualTo(List.of("class"));
    }

    @Test
    void devuelveElFuenteTalComoEstaEnDisco() throws IOException {
        Respuesta respuesta = leer(Map.of("class", "Carrito"));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.campos()).containsExactly(Map.entry("op", "readSource"), Map.entry("status", "ok"),
                Map.entry("class", "com.empresa.proyecto.domain.Carrito"),
                Map.entry("source", Files.readString(raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Carrito.java"))));
    }

    @Test
    void unaClaseInexistenteOFueraDelDominioEsEntradaInvalida() {
        assertRechazo(leer(Map.of("class", "Editorial")));
        assertRechazo(leer(Map.of("class", "Fuera")));
    }

    @Test
    void unNombreQueNoEsDeClaseSimpleEsEntradaInvalida() {
        assertRechazo(leer(Map.of("class", "com.empresa.proyecto.app.Fuera")));
        assertRechazo(leer(Map.of("class", "../../app/Fuera")));
        assertRechazo(leer(Map.of("class", "carrito")));
        assertRechazo(leer(Map.of("class", "Carrito\\u0041")));
    }

    @Test
    void sinClaseOConArgumentosDeMasEsEntradaInvalida() {
        assertRechazo(leer(Map.of()));
        assertRechazo(leer(Map.of("class", 3)));
        assertThat(leer(Map.of("class", "Carrito", "path", "/etc/passwd")).campos())
                .containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void noEscribeNadaNiSiquieraEnLaBitacora() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        leer(Map.of("class", "Carrito"));
        leer(Map.of("class", "Editorial"));

        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    private Respuesta leer(Map<String, Object> argumentos) {
        return Respuesta.de(operacion.execute(workspace, new OperationRequest(argumentos)));
    }

    private static void assertRechazo(Respuesta respuesta) {
        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.campos()).containsEntry("op", "readSource").containsEntry("status", "rejected")
                .containsEntry("rule", "INVALID_INPUT");
        assertThat(respuesta.lista("evidence").getFirst()).containsEntry("argument", "class");
    }
}
