package com.github.fpetrola.ooprot.rules.naming;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** D-045: el protocolo nombra las clases por nombre simple; dos clases del dominio no pueden compartirlo. */
class UniqueSimpleNamesTest {

    @TempDir
    Path raiz;

    @Test
    void rechazaDosClasesConElMismoNombreSimpleEnDistintosSubpaquetes() {
        new Dominios(raiz)
                .conFuente("ventas/Item.java", "package com.empresa.proyecto.domain.ventas;\n\n/** Un ítem vendido. */\npublic class Item {\n}\n")
                .conFuente("stock/Item.java", "package com.empresa.proyecto.domain.stock;\n\n/** Un ítem guardado. */\npublic class Item {\n}\n");

        List<Violation> violaciones = DominioDePrueba.con(raiz, Map.of()).violacionesDelModelo(new UniqueSimpleNames());

        assertThat(codigos(violaciones)).containsExactly("NAMING/DUPLICATE_SIMPLE_NAME", "NAMING/DUPLICATE_SIMPLE_NAME");
        assertThat(violaciones).anyMatch(violacion -> violacion.concerns("com.empresa.proyecto.domain.ventas.Item"))
                .anyMatch(violacion -> violacion.concerns("com.empresa.proyecto.domain.stock.Item"));
    }

    @Test
    void aceptaNombresDistintosAunqueCompartanPalabras() {
        List<Violation> violaciones = DominioDePrueba.con(raiz, Map.of(
                "Item", "/** Un ítem. */\npublic class Item {\n}\n",
                "ItemDeStock", "/** Un ítem guardado. */\npublic class ItemDeStock {\n}\n")).violacionesDelModelo(new UniqueSimpleNames());

        assertThat(violaciones).isEmpty();
    }
}
