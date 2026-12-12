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
}
