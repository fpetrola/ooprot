package com.empresa.proyecto.app;

import com.empresa.proyecto.domain.Empresa;
import com.empresa.proyecto.domain.Recorrido;
import java.util.List;

public class Mostrador {
    public int cuantos(Empresa empresa, String origen, String destino) {
        List<Recorrido> encontrados = empresa.buscar(origen, destino);
        return encontrados.size();
    }
}
