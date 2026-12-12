package com.github.fpetrola.ooprot.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.Modifier;

class DomainSnapshotTest {

    private static final ClassName CARRITO = new ClassName("Carrito");
    private static final ClassName CAJERO = new ClassName("Cajero");
    private static final ClassName CATALOGO = new ClassName("Catalogo");
    private static final ClassName DINERO = new ClassName("Dinero");

    @TempDir
    Path raiz;

    private DomainSnapshot tusLibros() {
        return Workspace.at(new Dominios(raiz).con("tuslibros")).snapshot();
    }

    @Test
    void respondeSiUnaClaseExiste() {
        DomainSnapshot foto = tusLibros();

        assertThat(foto.contains(CARRITO)).isTrue();
        assertThat(foto.contains(new ClassName("Editorial"))).isFalse();
    }

    @Test
    void respondeQuienesEnvianUnMensajeResolviendoTiposYLambdas() {
        DomainSnapshot foto = tusLibros();

        assertThat(foto.sendersOf(CATALOGO, new Selector("precioDe"))).containsExactly(CARRITO);
        assertThat(foto.sendersOf(DINERO, new Selector("sumar"))).containsExactly(CARRITO);
        assertThat(foto.sendersOf(CARRITO, new Selector("total"))).containsExactly(CAJERO);
        assertThat(foto.sendersOf(CATALOGO, new Selector("registrar"))).isEmpty();
    }

    @Test
    void respondeDondeSeConstruyeUnaClase() {
        DomainSnapshot foto = tusLibros();

        assertThat(foto.constructionSitesOf(DINERO)).containsExactlyInAnyOrder(CARRITO, DINERO);
        assertThat(foto.constructionSitesOf(CARRITO)).containsExactly(CAJERO);
        assertThat(foto.constructionSitesOf(CATALOGO)).isEmpty();
    }

    @Test
    void unaLlamadaQueNoSePuedeResolverFallaCerrado() {
        new Dominios(raiz).con("tuslibros");
        new Dominios(raiz).conFuente("Roto.java", """
                package com.empresa.proyecto.domain;

                public class Roto {
                    void romper(Fantasma fantasma) {
                        fantasma.precioDe(null);
                    }
                }
                """);
        DomainSnapshot foto = Workspace.at(raiz).snapshot();

        assertThatThrownBy(() -> foto.sendersOf(CATALOGO, new Selector("precioDe")))
                .isInstanceOf(RejectedException.class)
                .hasMessageContaining("UNRESOLVED_TYPE");
    }

    @Test
    void laFotoVeElCodigoOcultoEnEscapesUnicodeComoLoVeJavac() {
        new Dominios(raiz).con("tuslibros");
        new Dominios(raiz).conFuente("Oculto.java", """
                package com.empresa.proyecto.domain;

                public class Oculto {
                    String texto() {
                        return "\\u0022 + new Dinero(null) + \\u0022";
                    }
                }
                """);

        DomainSnapshot foto = Workspace.at(raiz).snapshot();

        assertThat(foto.constructionSitesOf(DINERO)).contains(new ClassName("Oculto"));
    }

    @Test
    void crearUnaClaseDevuelveOtraFotoYLaOriginalNoCambia() {
        DomainSnapshot original = tusLibros();
        ClassName editorial = new ClassName("Editorial");

        ChangeSet cambios = original.newClass(editorial, clase -> clase.setJavadocComment("Publica libros."));
        DomainSnapshot nueva = original.apply(cambios);

        assertThat(cambios.files()).containsExactly("src/main/java/com/empresa/proyecto/domain/Editorial.java");
        assertThat(nueva.contains(editorial)).isTrue();
        assertThat(original.contains(editorial)).isFalse();
    }

    @Test
    void editarUnaClaseDevuelveOtraFotoConLosTiposResueltosYLaOriginalNoCambia() {
        DomainSnapshot original = tusLibros();

        ChangeSet cambios = original.edit(CAJERO, clase -> clase.addMethod("precioDe", Modifier.Keyword.PUBLIC)
                .setType("Dinero")
                .addParameter("Libro", "libro")
                .setBody(StaticJavaParser.parseBlock("{ return catalogo.precioDe(libro); }")));
        DomainSnapshot nueva = original.apply(cambios);

        assertThat(cambios.files()).containsExactly("src/main/java/com/empresa/proyecto/domain/Cajero.java");
        assertThat(nueva.sendersOf(CATALOGO, new Selector("precioDe"))).containsExactlyInAnyOrder(CARRITO, CAJERO);
        assertThat(original.sendersOf(CATALOGO, new Selector("precioDe"))).containsExactly(CARRITO);
    }

    @Test
    void borrarUnArchivoLoSacaDeLaNuevaFoto() {
        DomainSnapshot original = tusLibros();

        DomainSnapshot nueva = original.apply(ChangeSet.empty().deleting(Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Cajero.java")));

        assertThat(nueva.contains(CAJERO)).isFalse();
        assertThat(original.contains(CAJERO)).isTrue();
    }
}
