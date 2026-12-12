package com.github.fpetrola.ooprot.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.Modifier;

class DomainSnapshotTest {

    private static final ClassName CARRITO = new ClassName("Carrito");
    private static final ClassName CAJERO = new ClassName("Cajero");
    private static final ClassName CATALOGO = new ClassName("Catalogo");
    private static final ClassName DINERO = new ClassName("Dinero");
    private static final ClassName LIBRO = new ClassName("Libro");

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

    @Test
    void describeCadaTipoDelDominioComoUnaVistaDeLectura() {
        new Dominios(raiz).con("tuslibros");
        new Dominios(raiz).conFuente("MedioDePago.java", """
                package com.empresa.proyecto.domain;

                /** Paga montos. */
                public interface MedioDePago {
                    Dinero pagar(Dinero monto);
                }
                """).conFuente("Tarjeta.java", """
                package com.empresa.proyecto.domain;

                /** Una tarjeta de crédito. Tiene número. */
                public final class Tarjeta implements MedioDePago {
                    private final Dinero limite;
                    private static final int DIGITOS = 16;

                    public Tarjeta(Dinero limite) {
                        this.limite = limite;
                    }

                    public Dinero pagar(Dinero monto) {
                        return monto;
                    }

                    public static Tarjeta sinLimite() {
                        return new Tarjeta(null);
                    }

                    private void interno() {
                    }

                    @Override
                    public boolean equals(Object otro) {
                        return otro instanceof Tarjeta;
                    }

                    @Override
                    public int hashCode() {
                        return 1;
                    }
                }
                """);

        Map<String, Map<String, Object>> porNombre = new LinkedHashMap<>();
        Workspace.at(raiz).snapshot().concepts().forEach(vista -> porNombre.put(
                String.valueOf(vista.asJsonObject().get("name")), vista.asJsonObject()));

        assertThat(porNombre.keySet()).containsExactly("Cajero", "Carrito", "Catalogo", "Dinero", "Isbn", "Libro", "MedioDePago", "Tarjeta");
        assertThat(porNombre.get("MedioDePago")).containsEntry("kind", "INTERFACE").containsEntry("stereotype", "ROLE")
                .containsEntry("responsibility", "Paga montos.")
                .containsEntry("messages", List.of(Map.of("selector", "pagar", "arity", 1, "params", List.of("Dinero"),
                        "returns", "Dinero", "static", false)));
        Map<String, Object> tarjeta = porNombre.get("Tarjeta");
        assertThat(tarjeta).containsEntry("class", "com.empresa.proyecto.domain.Tarjeta")
                .containsEntry("package", "com.empresa.proyecto.domain").containsEntry("kind", "CLASS")
                .containsEntry("stereotype", "VALUE_OBJECT").containsEntry("responsibility", "Una tarjeta de crédito.")
                .containsEntry("extends", List.of()).containsEntry("implements", List.of("MedioDePago"))
                .containsEntry("collaborators", List.of(Map.of("name", "limite", "type", "Dinero")));
        assertThat(lista(tarjeta.get("messages"))).extracting(mensaje -> mensaje.get("selector"))
                .containsExactly("pagar", "sinLimite", "equals", "hashCode");
        assertThat(lista(tarjeta.get("messages")).get(1)).containsEntry("static", true).containsEntry("returns", "Tarjeta");
        assertThat(porNombre.get("Carrito")).containsEntry("stereotype", "CONCEPT")
                .containsEntry("collaborators", List.of(Map.of("name", "catalogo", "type", "Catalogo"),
                        Map.of("name", "libros", "type", "List<Libro>")));
        assertThat(lista(porNombre.get("Carrito").get("messages")).getFirst()).containsEntry("returns", "void");
    }

    @Test
    void unaClaseSinJavadocTieneResponsabilidadVaciaYUnaQueExtiendeLoDice() {
        new Dominios(raiz).conFuente("Base.java", """
                package com.empresa.proyecto.domain;

                public class Base {
                }
                """).conFuente("Derivada.java", """
                package com.empresa.proyecto.domain;

                public class Derivada extends Base {
                }
                """);

        Map<String, Object> derivada = Workspace.at(raiz).snapshot().concepts().get(1).asJsonObject();

        assertThat(derivada).containsEntry("name", "Derivada").containsEntry("responsibility", "")
                .containsEntry("extends", List.of("Base"));
    }

    @Test
    void conoceElNombreCalificadoYElFuenteDeUnaClaseDelDominio() {
        DomainSnapshot foto = tusLibros();

        assertThat(foto.qualifiedNameOf(LIBRO)).contains("com.empresa.proyecto.domain.Libro");
        assertThat(foto.qualifiedNameOf(new ClassName("Editorial"))).isEmpty();
        assertThat(foto.sourceOf(LIBRO).orElseThrow().asJsonObject())
                .containsEntry("class", "com.empresa.proyecto.domain.Libro")
                .hasEntrySatisfying("source", fuente -> assertThat((String) fuente)
                        .startsWith("package com.empresa.proyecto.domain;").contains("public class Libro"));
        assertThat(foto.sourceOf(new ClassName("Editorial"))).isEmpty();
    }

    @Test
    void sabeQuePaquetesGobierna() {
        DomainSnapshot foto = tusLibros();

        assertThat(foto.governs(new PackageName("com.empresa.proyecto.domain"))).isTrue();
        assertThat(foto.governs(new PackageName("com.empresa.proyecto.domain.ventas"))).isTrue();
        assertThat(foto.governs(new PackageName("com.empresa.proyecto.app"))).isFalse();
    }

    @Test
    void entregaLaDeclaracionDeUnaClaseAUnInspector() {
        DomainSnapshot foto = tusLibros();

        assertThat(foto.inspect(CARRITO, tipo -> tipo.getFullyQualifiedName().orElseThrow()))
                .contains("com.empresa.proyecto.domain.Carrito");
        assertThat(foto.inspect(new ClassName("Editorial"), tipo -> "no")).isEmpty();
    }

    @Test
    void inspeccionaLasClasesQueTocaUnConjuntoDeCambiosPorNombreCalificado() {
        DomainSnapshot original = tusLibros();
        ChangeSet cambios = original.newClass(new ClassName("Editorial"), clase -> { })
                .deleting(Dominios.DIRECTORIO_DEL_DOMINIO.resolve("Cajero.java"));

        assertThat(original.inspectEach(cambios, tipo -> tipo.getNameAsString()))
                .containsExactly(Map.entry("com.empresa.proyecto.domain.Cajero", "Cajero"));
        assertThat(original.apply(cambios).inspectEach(cambios, tipo -> tipo.getNameAsString()))
                .containsExactly(Map.entry("com.empresa.proyecto.domain.Editorial", "Editorial"));
    }

    /** Las reglas (Fase 3) evalúan las clases tocadas y las que dependen de ellas en la foto resultante. */
    @Test
    void inspeccionaLasClasesAfectadasPorUnConjuntoDeCambiosYSusDependientes() {
        DomainSnapshot original = tusLibros();
        ChangeSet cambios = original.edit(CATALOGO, clase -> clase.addMethod("vacio", Modifier.Keyword.PUBLIC));

        // Catalogo es la tocada; Carrito y Cajero la nombran; Libro y Dinero no dependen de ella
        assertThat(original.apply(cambios).inspectAffected(cambios, tipo -> tipo.getNameAsString()))
                .containsOnlyKeys("com.empresa.proyecto.domain.Catalogo", "com.empresa.proyecto.domain.Carrito",
                        "com.empresa.proyecto.domain.Cajero");
    }

    /** D-051: si cambia el contrato de una tocada, las demás clases también se evalúan; si no, ninguna más. */
    @Test
    void lasDependientesPorContratoSonTodasLasDemasSoloSiCambiaElContratoDeUnaTocada() {
        DomainSnapshot original = tusLibros();
        ChangeSet privado = original.edit(CATALOGO, clase -> clase.addMethod("vacio", Modifier.Keyword.PRIVATE));
        ChangeSet publico = original.edit(CATALOGO, clase -> clase.addMethod("vacio", Modifier.Keyword.PUBLIC));

        assertThat(original.apply(privado).inspectContractDependents(original, privado, tipo -> tipo.getNameAsString()))
                .isEmpty();
        assertThat(original.apply(publico).inspectContractDependents(original, publico, tipo -> tipo.getNameAsString()))
                .containsOnlyKeys("com.empresa.proyecto.domain.Libro", "com.empresa.proyecto.domain.Dinero",
                        "com.empresa.proyecto.domain.Isbn");
    }

    @Test
    void entregaTodasLasDeclaracionesDelDominioAUnInspectorDelModelo() {
        List<String> nombres = tusLibros().inspectModel(tipos -> tipos.stream().map(tipo -> tipo.getNameAsString()).toList());

        assertThat(nombres).containsExactly("Cajero", "Carrito", "Catalogo", "Dinero", "Isbn", "Libro");
    }

    /** D-045: un nombre simple repetido en dos subpaquetes no se pisa; pedirlo por nombre simple es ambiguo. */
    @Test
    void unNombreSimpleRepetidoEnDosSubpaquetesEsAmbiguoYNoSePisa() {
        DomainSnapshot foto = Workspace.at(new Dominios(raiz)
                .conFuente("ventas/Item.java", "package com.empresa.proyecto.domain.ventas;\n\npublic class Item {\n}\n")
                .conFuente("stock/Item.java", "package com.empresa.proyecto.domain.stock;\n\npublic class Item {\n}\n")
                .con("tuslibros")).snapshot();
        ClassName item = new ClassName("Item");

        assertThat(foto.contains(item)).isTrue();
        assertThat(foto.concepts()).hasSize(8);
        assertThatThrownBy(() -> foto.qualifiedNameOf(item)).isInstanceOf(RejectedException.class)
                .hasMessageContaining("INVALID_INPUT/AMBIGUOUS_CLASS_NAME")
                .hasMessageContaining("com.empresa.proyecto.domain.stock.Item")
                .hasMessageContaining("com.empresa.proyecto.domain.ventas.Item");
        assertThatThrownBy(() -> foto.sourceOf(item)).isInstanceOf(RejectedException.class);
        assertThatThrownBy(() -> foto.inspect(item, tipo -> tipo)).isInstanceOf(RejectedException.class);
        assertThat(foto.qualifiedNameOf(CARRITO)).contains("com.empresa.proyecto.domain.Carrito");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> lista(Object valor) {
        return (List<Map<String, Object>>) valor;
    }

    // --- Fase 4: las operaciones de modelado escriben solo nombres simples; el servidor importa ---

    private static String textoDe(DomainSnapshot foto, ChangeSet cambios, ClassName clase) {
        return foto.apply(cambios).sourceOf(clase).orElseThrow().asJsonObject().get("source").toString();
    }

    @Test
    void unaClaseNuevaImportaLosTiposDelJdkQueUsaSinImportarLosDelDominioNiJavaLang() {
        DomainSnapshot original = tusLibros();
        ClassName editorial = new ClassName("Editorial");

        ChangeSet cambios = original.newClass(editorial, clase -> clase.addMember(StaticJavaParser.parseBodyDeclaration(
                "private final Map<Libro, List<Dinero>> ventas = new HashMap<>();")).addMember(
                StaticJavaParser.parseBodyDeclaration("public BigDecimal total(Instant desde) {"
                        + " Optional<String> x = Optional.empty(); return BigDecimal.ZERO; }")));

        String texto = textoDe(original, cambios, editorial);
        assertThat(texto).contains("import java.util.Map;", "import java.util.List;", "import java.util.HashMap;",
                "import java.math.BigDecimal;", "import java.time.Instant;", "import java.util.Optional;");
        assertThat(texto).doesNotContain("import java.lang", "Libro;", "Dinero;");
    }

    @Test
    void editarUnaClaseAgregaSoloLosImportsQueFaltan() {
        DomainSnapshot original = tusLibros();

        ChangeSet cambios = original.edit(CARRITO, clase -> clase.addMember(StaticJavaParser.parseBodyDeclaration(
                "public Set<Libro> distintos() { return new HashSet<>(libros); }")));

        String texto = textoDe(original, cambios, CARRITO);
        assertThat(texto).contains("import java.util.Set;", "import java.util.HashSet;");
        assertThat(texto.split("import java.util.List;", -1)).hasSize(2);
    }

    @Test
    void sePuedeEditarUnRecordDelDominio() {
        DomainSnapshot original = tusLibros();

        ChangeSet cambios = original.edit(DINERO, tipo -> tipo.addMember(StaticJavaParser.parseBodyDeclaration(
                "public Dinero doble() { return sumar(this); }")));

        assertThat(textoDe(original, cambios, DINERO)).contains("public Dinero doble()");
    }

    @Test
    void unaClaseNuevaPuedeIrAUnSubpaqueteDelDominioEImportaLasDelPaquetePrincipal() {
        DomainSnapshot original = tusLibros();
        ClassName envio = new ClassName("Envio");

        ChangeSet cambios = original.newClass(new PackageName("com.empresa.proyecto.domain.logistica"), envio,
                clase -> clase.addMember(StaticJavaParser.parseBodyDeclaration("private final Libro libro = null;")));

        assertThat(cambios.files()).containsExactly("src/main/java/com/empresa/proyecto/domain/logistica/Envio.java");
        assertThat(textoDe(original, cambios, envio)).contains("package com.empresa.proyecto.domain.logistica;",
                "import com.empresa.proyecto.domain.Libro;");
    }
}
