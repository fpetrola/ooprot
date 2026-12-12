package com.github.fpetrola.ooprot.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ValueObjectsDelModeloTest {

    @Test
    void unNombreDeClaseSeCalificaConUnPaqueteYSabeSuArchivo() {
        ClassName carrito = new ClassName("Carrito");

        assertThat(carrito.qualifiedIn("com.empresa.proyecto.domain")).isEqualTo("com.empresa.proyecto.domain.Carrito");
        assertThat(carrito.sourceFileName()).isEqualTo("Carrito.java");
        assertThat(carrito).hasToString("Carrito").isEqualTo(new ClassName("Carrito"))
                .hasSameHashCodeAs(new ClassName("Carrito"));
    }

    @Test
    void unNombreDeClaseEsUnIdentificadorSimpleQueEmpiezaConMayuscula() {
        assertThatThrownBy(() -> new ClassName("carrito")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClassName("domain.Carrito")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClassName("Carri\u0001to")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClassName("Carrito\n")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClassName("")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unSelectorEsUnIdentificadorQueNoEsPalabraReservada() {
        assertThat(new Selector("precioDe")).hasToString("precioDe").isEqualTo(new Selector("precioDe"));
        assertThatThrownBy(() -> new Selector("precio()")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Selector("class")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Selector("1total")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unNombreDeTipoSeComparaPorSuTexto() {
        assertThat(new TypeName("Map<Libro, Dinero>")).isEqualTo(new TypeName("Map<Libro, Dinero>"))
                .hasToString("Map<Libro, Dinero>");
    }
}
