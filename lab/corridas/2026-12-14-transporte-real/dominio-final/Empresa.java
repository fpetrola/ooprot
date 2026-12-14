package com.empresa.proyecto.domain.transporte;

import java.util.List;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Ofrece los servicios de todos sus recorridos y consolida sus resultados.
 */
public final class Empresa {

    private final List<Recorrido> recorridos;

    public Empresa(List<Recorrido> recorridos) {
        this.recorridos = recorridos;
    }

    public List<Servicio> buscar(Ciudad origen, Ciudad destino, LocalDate fecha) {
        List<Servicio> encontrados = new ArrayList<>();
        for (Recorrido recorrido : recorridos) {
            encontrados.addAll(recorrido.serviciosEntre(origen, destino, fecha));
        }
        return encontrados;
    }

    public Rendimiento rendimiento() {
        Rendimiento total = Rendimiento.NULO;
        for (Recorrido recorrido : recorridos) {
            total = total.sumar(recorrido.rendimiento());
        }
        return total;
    }

    public NivelOcupacion ocupacion() {
        NivelOcupacion total = NivelOcupacion.VACIO;
        for (Recorrido recorrido : recorridos) {
            total = total.sumar(recorrido.ocupacion());
        }
        return total;
    }
}
