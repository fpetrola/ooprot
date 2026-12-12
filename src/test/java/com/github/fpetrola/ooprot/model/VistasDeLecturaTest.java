package com.github.fpetrola.ooprot.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class VistasDeLecturaTest {

    @Test
    void laResponsabilidadEsLaPrimeraOracionDelJavadoc() {
        assertThat(Responsibility.from("Cobra el total de un carrito.")).hasToString("Cobra el total de un carrito.");
        assertThat(Responsibility.from("Conoce precios.  Además\n   registra libros.")).hasToString("Conoce precios.");
        assertThat(Responsibility.from("  Junta los libros\n que un cliente quiere comprar.\n"))
                .hasToString("Junta los libros que un cliente quiere comprar.");
        assertThat(Responsibility.from("Sin punto final")).hasToString("Sin punto final");
        assertThat(Responsibility.from("Versión 1.5 del total. Otra.")).hasToString("Versión 1.5 del total.");
        assertThat(Responsibility.none()).hasToString("");
        assertThat(Responsibility.from("   ")).isEqualTo(Responsibility.none());
    }

    @Test
    void unColaboradorSeRepresentaConNombreYTipo() {
        assertThat(new Collaborator("precios", new TypeName("Map<Libro, Dinero>")).asJsonObject())
                .containsExactly(Map.entry("name", "precios"), Map.entry("type", "Map<Libro, Dinero>"));
    }

    @Test
    void unaFirmaDeMensajeSeRepresentaComoEnMcp2() {
        MessageSignature cobrar = new MessageSignature(new Selector("cobrar"),
                List.of(new TypeName("Carrito"), new TypeName("MedioDePago")), new TypeName("Dinero"), false);

        assertThat(cobrar.asJsonObject()).containsExactly(Map.entry("selector", "cobrar"), Map.entry("arity", 2),
                Map.entry("params", List.of("Carrito", "MedioDePago")), Map.entry("returns", "Dinero"),
                Map.entry("static", false));
    }

    @Test
    void unPaqueteEsUnNombreCalificadoValidoYSabeSiEstaDentroDeOtro() {
        PackageName dominio = new PackageName("com.empresa.proyecto.domain");

        assertThat(dominio.isWithin(dominio)).isTrue();
        assertThat(new PackageName("com.empresa.proyecto.domain.ventas").isWithin(dominio)).isTrue();
        assertThat(new PackageName("com.empresa.proyecto.domainx").isWithin(dominio)).isFalse();
        assertThat(new PackageName("com.empresa.proyecto").isWithin(dominio)).isFalse();
        assertThat(dominio).hasToString("com.empresa.proyecto.domain").isEqualTo(new PackageName("com.empresa.proyecto.domain"));
        assertThatThrownBy(() -> new PackageName("com..domain")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PackageName("com.class.domain")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PackageName("com.empresa/domain")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PackageName("")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unaVistaDeConceptoSeRepresentaConTodosLosCamposDeDescribeModel() {
        ConceptView cajero = new ConceptView(new ClassName("Cajero"), new PackageName("com.empresa.proyecto.domain"),
                ConceptView.Kind.CLASS, Stereotype.CONCEPT, Responsibility.from("Cobra carritos."),
                List.of(), List.of(new TypeName("Caja")),
                List.of(new Collaborator("catalogo", new TypeName("Catalogo"))),
                List.of(new MessageSignature(new Selector("cobrar"), List.of(new TypeName("Carrito")), new TypeName("Dinero"), false)));

        Map<String, Object> json = cajero.asJsonObject();

        assertThat(json.keySet()).containsExactly("class", "name", "package", "kind", "stereotype", "responsibility",
                "extends", "implements", "collaborators", "messages");
        assertThat(json).containsEntry("class", "com.empresa.proyecto.domain.Cajero").containsEntry("name", "Cajero")
                .containsEntry("package", "com.empresa.proyecto.domain").containsEntry("kind", "CLASS")
                .containsEntry("stereotype", "CONCEPT").containsEntry("responsibility", "Cobra carritos.")
                .containsEntry("extends", List.of()).containsEntry("implements", List.of("Caja"));
        assertThat(cajero.isIn(new PackageName("com.empresa.proyecto.domain"))).isTrue();
        assertThat(cajero.isIn(new PackageName("com.empresa.proyecto.domain.otro"))).isFalse();
    }

    @Test
    void unFuenteDeClaseSeRepresentaConSuNombreCalificadoYSuTexto() {
        Map<String, Object> json = new LinkedHashMap<>(new ClassSource("com.empresa.proyecto.domain.Libro", "class Libro {}")
                .asJsonObject());

        assertThat(json).containsExactly(Map.entry("class", "com.empresa.proyecto.domain.Libro"),
                Map.entry("source", "class Libro {}"));
    }
}
