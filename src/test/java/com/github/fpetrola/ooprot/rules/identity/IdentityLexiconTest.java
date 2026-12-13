package com.github.fpetrola.ooprot.rules.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.config.RuleSettings;

/** El léxico de identidad (§8.6 B1 y B2): palabras en camelCase, no subcadenas. */
class IdentityLexiconTest {

    private final IdentityLexicon lexico = new IdentityLexicon(RuleSettings.defaults());

    @ParameterizedTest
    @ValueSource(strings = {"ClienteId", "IdDeCliente", "clienteID", "CodigoDeLibro", "CódigoPostal", "NumeroDePedido",
        "NroDeOrden", "Clave", "OrderKey", "UuidDelCarrito", "codigo", "isbn", "ISBN"})
    void reconoceUnaPalabraDelLexicoEnElNombre(String nombre) {
        assertThat(lexico.affixIn(nombre)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Idioma", "Ideal", "Numero", "NumeroEntero", "Legajo", "Credencial", "Ticket", "Dinero",
        "Cantidad", "Keyboard", "Referencial", "Patente", "Email"})
    void noReconocePalabrasQueSoloEmpiezanIgualNiLosRenombres(String nombre) {
        assertThat(lexico.affixIn(nombre)).isEmpty();
    }

    @Test
    void correlacionaElNombreConUnTipoDelDominio() {
        List<String> tipos = List.of("Cliente", "Libro", "Pedido", "Carrito");

        assertThat(lexico.correlatedWith("ClienteId", tipos)).contains("Cliente");
        assertThat(lexico.correlatedWith("IdDeCliente", tipos)).contains("Cliente");
        assertThat(lexico.correlatedWith("CodigoDeLibro", tipos)).contains("Libro");
        assertThat(lexico.correlatedWith("NumeroDePedido", tipos)).contains("Pedido");
        assertThat(lexico.correlatedWith("carritoId", tipos)).contains("Carrito");
        assertThat(lexico.correlatedWith("ClienteId", List.of("Libro"))).isEmpty();
        assertThat(lexico.correlatedWith("Cliente", tipos)).isEmpty();
        assertThat(lexico.correlatedWith("NumeroDeTarjeta", tipos)).isEmpty();
    }

    @Test
    void unNombreSinPalabraDelLexicoCorrelacionaSoloSiEsElNombreDelTipo() {
        assertThat(lexico.namesType("cliente", "Cliente")).isTrue();
        assertThat(lexico.namesType("clienteId", "Cliente")).isTrue();
        assertThat(lexico.namesType("clientela", "Cliente")).isFalse();
        assertThat(lexico.namesType("nombre", "Cliente")).isFalse();
    }

    @Test
    void losNombresDeIdentificadoresEspecificosSonDeLaConfig() {
        assertThat(lexico.isIdentifierName("isbn")).isTrue();
        assertThat(lexico.isIdentifierName("codigo")).isFalse();
        assertThat(lexico.affixIn("Item")).isEqualTo(Optional.empty());
    }
}
