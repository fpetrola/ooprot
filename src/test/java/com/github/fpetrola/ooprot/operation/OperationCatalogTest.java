package com.github.fpetrola.ooprot.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.operation.query.DescribeModel;

class OperationCatalogTest {

    private final OperationCatalog catalogo = OperationCatalog.standard();

    @Test
    void conoceDescribeModel() {
        assertThat(catalogo.named("describeModel")).isPresent();
    }

    @Test
    void laOperacionEncontradaRespondeASuNombre() {
        assertThat(catalogo.named("describeModel"))
                .hasValueSatisfying(operacion -> assertThat(operacion.answersTo("describeModel")).isTrue());
    }

    @Test
    void rechazaUnNombreDesconocido() {
        assertThat(catalogo.named("writeFile")).isEmpty();
    }

    @Test
    void recorreTodasSusOperaciones() {
        List<String> nombres = new ArrayList<>();
        catalogo.forEach(operacion -> nombres.add(operacion.describeOn((nombre, descripcion, parametros) -> nombre)));

        assertThat(nombres).containsExactly("describeModel");
    }

    @Test
    void rechazaDosOperacionesConElMismoNombre() {
        assertThatThrownBy(() -> new OperationCatalog(List.of(new DescribeModel(), new DescribeModel())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("describeModel");
    }
}
