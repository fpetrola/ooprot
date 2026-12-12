package com.github.fpetrola.ooprot.operation;

import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class OperationRequestTest {

    @Test
    void aceptaArgumentosConValoresNulos() {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("package", null);

        assertThatCode(() -> new OperationRequest(argumentos)).doesNotThrowAnyException();
    }
}
