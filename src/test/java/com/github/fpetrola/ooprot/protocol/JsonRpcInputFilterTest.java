package com.github.fpetrola.ooprot.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

import io.modelcontextprotocol.json.McpJsonDefaults;

class JsonRpcInputFilterTest {

    private static final String PING = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";

    @Test
    void dejaPasarLosMensajesYDescartaLasLineasQueSuperanElTope() throws Exception {
        String excedida = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"ping\",\"params\":{\"x\":\"" + "y".repeat(200) + "\"}}";
        JsonRpcInputFilter filtro = new JsonRpcInputFilter(entrada(excedida + "\n" + PING + "\n"),
                McpJsonDefaults.getMapper(), 100);

        String reenviado = reenviarYLeer(filtro);

        assertThat(reenviado).isEqualTo(PING + "\n");
    }

    @Test
    void aceptaUnaLineaDeExactamenteElTope() throws Exception {
        JsonRpcInputFilter filtro = new JsonRpcInputFilter(entrada(PING + "\r\n"), McpJsonDefaults.getMapper(),
                PING.getBytes(StandardCharsets.UTF_8).length);

        assertThat(reenviarYLeer(filtro)).isEqualTo(PING + "\n");
    }

    @Test
    void unaUltimaLineaSinFinDeLineaTambienSeReenvia() throws Exception {
        JsonRpcInputFilter filtro = new JsonRpcInputFilter(entrada(PING), McpJsonDefaults.getMapper(), 1000);

        assertThat(reenviarYLeer(filtro)).isEqualTo(PING + "\n");
    }

    @Test
    void unErrorAlLeerLaEntradaSePropagaYCierraLaEntradaFiltrada() throws Exception {
        InputStream rota = new SequenceInputStream(entrada(PING + "\n"), new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("entrada rota");
            }
        });
        JsonRpcInputFilter filtro = new JsonRpcInputFilter(rota, McpJsonDefaults.getMapper(), 1000);
        CompletableFuture<byte[]> leido = CompletableFuture.supplyAsync(() -> leerTodo(filtro.filtered()));

        assertThatThrownBy(filtro::forwardUntilEnd).isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("entrada rota");
        assertThat(new String(leido.get(), StandardCharsets.UTF_8)).isEqualTo(PING + "\n");
    }

    private static String reenviarYLeer(JsonRpcInputFilter filtro) throws Exception {
        CompletableFuture<byte[]> leido = CompletableFuture.supplyAsync(() -> leerTodo(filtro.filtered()));
        filtro.forwardUntilEnd();
        return new String(leido.get(), StandardCharsets.UTF_8);
    }

    private static byte[] leerTodo(InputStream entrada) {
        try {
            return entrada.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static InputStream entrada(String texto) {
        return new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8));
    }
}
