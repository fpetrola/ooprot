package com.github.fpetrola.ooprot.compile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.Modifier;

class InMemoryCompilerTest {

    @TempDir
    Path raiz;

    private final InMemoryCompiler compilador = new InMemoryCompiler();

    @Test
    void compilaUnaFotoValidaSinCrearArchivos() {
        DomainSnapshot foto = Workspace.at(new Dominios(raiz).con("tuslibros")).snapshot();
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        CompilationDiagnostics diagnosticos = compilador.compile(foto);

        assertThat(diagnosticos.isClean()).isTrue();
        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
        assertThat(Path.of("Carrito.class")).doesNotExist();
        assertThat(Files.exists(Path.of("com/empresa/proyecto/domain/Carrito.class"))).isFalse();
    }

    @Test
    void unaFotoVaciaCompila() {
        assertThat(compilador.compile(Workspace.at(raiz).snapshot()).isClean()).isTrue();
    }

    @Test
    void unaFotoConErrorDeTiposProduceDiagnosticosConClaseYLinea() {
        DomainSnapshot original = Workspace.at(new Dominios(raiz).con("tuslibros")).snapshot();
        DomainSnapshot rota = original.apply(original.edit(new ClassName("Cajero"), clase ->
                clase.addMethod("precioDe", Modifier.Keyword.PUBLIC).setType("Dinero").addParameter("Libro", "libro")
                        .setBody(StaticJavaParser.parseBlock("{ return catalogo.precioInexistente(libro); }"))));

        CompilationDiagnostics diagnosticos = compilador.compile(rota);

        assertThat(diagnosticos.isClean()).isFalse();
        assertThatThrownBy(diagnosticos::requireClean).isInstanceOfSatisfying(RejectedException.class, rechazo -> {
            Map<String, Object> respuesta = respuestaDe(rechazo);
            assertThat(respuesta).containsEntry("rule", "COMPILE_FAILED");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> evidencia = (List<Map<String, Object>>) respuesta.get("evidence");
            assertThat(evidencia).singleElement().satisfies(error -> {
                assertThat(error).containsEntry("class", "com.empresa.proyecto.domain.Cajero");
                assertThat((Long) error.get("line")).isPositive();
                assertThat((String) error.get("message")).contains("precioInexistente");
            });
        });
    }

    @Test
    void elDominioNoVeElClasspathDelServidor() {
        new Dominios(raiz).conFuente("Intruso.java", """
                package com.empresa.proyecto.domain;

                public class Intruso {
                    com.github.javaparser.ast.CompilationUnit unidad;
                }
                """);

        assertThat(compilador.compile(Workspace.at(raiz).snapshot()).isClean()).isFalse();
    }

    private static Map<String, Object> respuestaDe(RejectedException rechazo) {
        return rechazo.outcomeFor(new OperationId("prueba")).renderOn(new ResponseWriter<>() {
            @Override
            public Map<String, Object> success(Map<String, Object> response) {
                throw new AssertionError(response);
            }

            @Override
            public Map<String, Object> failure(Map<String, Object> response) {
                return response;
            }
        });
    }
}
