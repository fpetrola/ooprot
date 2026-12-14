package com.empresa.proyecto.domain.transporte;

import java.util.List;
import com.empresa.proyecto.domain.Dinero;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * Une ciudades a través de paradas con salidas regulares.
 */
public final class Recorrido {

    private final List<Parada> paradas;

    private final List<Frecuencia> frecuencias;

    private final Dinero precioPorKilometro;

    private final Duration duracion;

    private final List<Promocion> promociones;

    private final List<Servicio> servicios = new ArrayList<>();

    public Recorrido(List<Parada> paradas, List<Frecuencia> frecuencias, Dinero precioPorKilometro, Duration duracion, List<Promocion> promociones) {
        this.paradas = paradas;
        this.frecuencias = frecuencias;
        this.precioPorKilometro = precioPorKilometro;
        this.duracion = duracion;
        this.promociones = promociones;
    }

    public Dinero tarifar(Tramo tramo) {
        return tramo.tarifar(precioPorKilometro);
    }

    public boolean cubre(Tramo tramo) {
        return tramo.cabeEn(paradas);
    }

    public Dinero aplicarPromociones(Dinero precio, LocalDateTime compra, Franja viaje) {
        Dinero mejor = precio;
        for (Promocion promocion : promociones) {
            Dinero candidato = promocion.aplicar(precio, compra, viaje);
            if (candidato.noSupera(mejor)) {
                mejor = candidato;
            }
        }
        return mejor;
    }

    public Dinero costearCon(Vehiculo vehiculo) {
        return vehiculo.costear(new Tramo(paradas.get(0), paradas.get(paradas.size() - 1)));
    }

    public boolean conecta(Ciudad origen, Ciudad destino) {
        int desde = indiceDe(origen);
        int hasta = indiceDe(destino);
        return desde >= 0 && hasta > desde;
    }

    public Tramo tramoEntre(String origen, String destino) {
        if (!conecta(new Ciudad(origen), new Ciudad(destino))) {
            throw new IllegalArgumentException("El recorrido no va de " + origen + " a " + destino);
        }
        return new Tramo(paradas.get(indiceDe(new Ciudad(origen))), paradas.get(indiceDe(new Ciudad(destino))));
    }

    private int indiceDe(Ciudad ciudad) {
        int indice = 0;
        for (Parada parada : paradas) {
            if (parada.estaEn(ciudad)) {
                return indice;
            }
            indice++;
        }
        return -1;
    }

    private Demanda demandaPara(LocalDateTime salida) {
        DayOfWeek dia = salida.getDayOfWeek();
        int mes = salida.getMonthValue();
        if (dia == DayOfWeek.FRIDAY || dia == DayOfWeek.SUNDAY || mes == 12 || mes == 1 || mes == 7) {
            return new DemandaAlta();
        }
        return new DemandaNormal();
    }

    public Servicio programar(LocalDateTime salida, Vehiculo vehiculo) {
        boolean habilitada = false;
        for (Frecuencia frecuencia : frecuencias) {
            habilitada = habilitada || frecuencia.admite(salida);
        }
        if (!habilitada) {
            throw new IllegalArgumentException("El recorrido no tiene una frecuencia con esa salida");
        }
        Franja franja = new Franja(salida, salida.plus(duracion));
        vehiculo.reservar(franja);
        Servicio nuevo = new Servicio(this, franja, vehiculo, demandaPara(salida));
        servicios.add(nuevo);
        return nuevo;
    }

    public List<Servicio> serviciosEntre(Ciudad origen, Ciudad destino, LocalDate fecha) {
        List<Servicio> encontrados = new ArrayList<>();
        if (!conecta(origen, destino)) {
            return encontrados;
        }
        for (Servicio servicio : servicios) {
            if (servicio.saleEl(fecha)) {
                encontrados.add(servicio);
            }
        }
        return encontrados;
    }

    public Rendimiento rendimiento() {
        Rendimiento total = Rendimiento.NULO;
        for (Servicio servicio : servicios) {
            total = total.sumar(servicio.rendimiento());
        }
        return total;
    }

    public NivelOcupacion ocupacion() {
        NivelOcupacion total = NivelOcupacion.VACIO;
        for (Servicio servicio : servicios) {
            total = total.sumar(servicio.ocupacion());
        }
        return total;
    }

    public boolean pasaPor(Ciudad ciudad) {
        return indiceDe(ciudad) >= 0;
    }
}
