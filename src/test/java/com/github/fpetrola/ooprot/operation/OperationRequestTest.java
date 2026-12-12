package com.github.fpetrola.ooprot.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.outcome.RejectedException;

class OperationRequestTest {

    @Test
    void aceptaArgumentosConValoresNulos() {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("package", null);

        assertThatCode(() -> new OperationRequest(argumentos)).doesNotThrowAnyException();
    }

    @Test
    void entregaUnTextoPresenteYVacioSiFaltaOEsNulo() {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("name", "Carrito");
        argumentos.put("body", null);
        OperationRequest pedido = new OperationRequest(argumentos);

        assertThat(pedido.text("name")).contains("Carrito");
        assertThat(pedido.text("body")).isEmpty();
        assertThat(pedido.text("otro")).isEmpty();
    }

    @Test
    void unTextoObligatorioAusenteEsUnRechazoDeEntrada() {
        assertThat(new OperationRequest(Map.of("name", "Carrito")).requiredText("name")).isEqualTo("Carrito");
        assertThatThrownBy(() -> new OperationRequest(Map.of()).requiredText("name"))
                .isInstanceOf(RejectedException.class).hasMessageContaining("INVALID_INPUT");
    }

    @Test
    void seRepresentaComoObjetoJsonInmutable() {
        Map<String, Object> json = new OperationRequest(Map.of("name", "Carrito")).asJsonObject();

        assertThat(json).containsExactly(Map.entry("name", "Carrito"));
        assertThatThrownBy(() -> json.put("x", "y")).isInstanceOf(UnsupportedOperationException.class);
    }

    // --- Fase 4: argumentos estructurados ---

    @Test
    void entregaLosObjetosDeUnaListaComoPedidosAnidadosQueNombranSuRuta() {
        OperationRequest pedido = new OperationRequest(Map.of("collaborators",
                java.util.List.of(Map.of("name", "precios", "internal", true), Map.of("name", "catalogo"))));

        java.util.List<OperationRequest> colaboradores = pedido.objects("collaborators");

        assertThat(colaboradores).hasSize(2);
        assertThat(colaboradores.get(0).requiredText("name")).isEqualTo("precios");
        assertThat(colaboradores.get(0).flag("internal")).isTrue();
        assertThat(colaboradores.get(1).flag("internal")).isFalse();
        assertThat(colaboradores.get(1).pathOf("type")).isEqualTo("collaborators[1].type");
        assertThatThrownBy(() -> colaboradores.get(1).requiredText("type"))
                .isInstanceOf(RejectedException.class).hasMessageContaining("collaborators[1].type");
        assertThat(pedido.objects("otro")).isEmpty();
    }

    @Test
    void entregaListasDeTextosMapasDeTextosYTextosUObjetos() {
        OperationRequest pedido = new OperationRequest(Map.of(
                "invariants", java.util.List.of("a > 0", "b > 0"),
                "constructorArgs", Map.of("Libreria", "cajero"),
                "params", java.util.List.of("Libro", Map.of("name", "precio", "type", "Dinero"))));

        assertThat(pedido.texts("invariants")).containsExactly("a > 0", "b > 0");
        assertThat(pedido.texts("otro")).isEmpty();
        assertThat(pedido.textMap("constructorArgs")).containsExactly(Map.entry("Libreria", "cajero"));
        assertThat(pedido.textMap("otro")).isEmpty();
        assertThat(pedido.textsOrObjects("params", texto -> "t:" + texto, objeto -> "o:" + objeto.requiredText("name")))
                .containsExactly("t:Libro", "o:precio");
        assertThat(pedido.pathOf("invariants")).isEqualTo("invariants");
    }
}
