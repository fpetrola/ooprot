package com.empresa.proyecto;

import com.empresa.proyecto.domain.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlataformaDeEnviosTest {

    private final Tarifa tarifa = new Tarifa(Dinero.pesos("500"), Dinero.pesos("100"), Dinero.pesos("50"));

    private Pedido pedidoDe(String kilos, Urgencia urgencia) {
        // origen (0,0) -> destino (3,4): 7 km en grilla urbana
        return new Pedido(Ubicacion.enKilometros("0", "0"), Ubicacion.enKilometros("3", "4"),
                Peso.kilos(kilos), urgencia);
    }

    @Test
    void cotizaUnEnvioNormal() {
        // 500 base + 7 km * 100 + 10 kg * 50 = 1700
        assertEquals(Dinero.pesos("1700.00"), pedidoDe("10", Urgencia.NORMAL).cotizarCon(tarifa));
    }

    @Test
    void elEnvioExpresTieneRecargo() {
        assertEquals(Dinero.pesos("2550.00"), pedidoDe("10", Urgencia.EXPRES).cotizarCon(tarifa));
    }

    @Test
    void asignaUnRepartidorCuyaMovilidadSoportaElPeso() {
        CentralDeDespacho central = new CentralDeDespacho(List.of(
                new Repartidor(Movilidad.BICICLETA), new Repartidor(Movilidad.MOTO)));

        Envio envio = central.despachar(pedidoDe("10", Urgencia.NORMAL));

        assertTrue(envio.estaEn(EstadoEnvio.ASIGNADO));
    }

    @Test
    void rechazaUnPedidoQueNingunRepartidorPuedeLlevar() {
        CentralDeDespacho central = new CentralDeDespacho(List.of(new Repartidor(Movilidad.BICICLETA)));

        assertThrows(IllegalStateException.class, () -> central.despachar(pedidoDe("10", Urgencia.NORMAL)));
    }

    @Test
    void recorreLosEstadosDesdeElRetiroHastaLaEntrega() {
        Envio envio = new Envio(pedidoDe("2", Urgencia.NORMAL), new Repartidor(Movilidad.BICICLETA));

        envio.retirar();
        assertTrue(envio.estaEn(EstadoEnvio.RETIRADO));
        envio.partirHaciaDestino();
        assertTrue(envio.estaEn(EstadoEnvio.EN_CAMINO));
        envio.entregar();
        assertTrue(envio.estaEn(EstadoEnvio.ENTREGADO));
    }

    @Test
    void noPermiteSaltearEstados() {
        Envio envio = new Envio(pedidoDe("2", Urgencia.NORMAL), new Repartidor(Movilidad.BICICLETA));

        assertThrows(IllegalStateException.class, envio::entregar);
    }
}
