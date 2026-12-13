package com.empresa.proyecto.app;

import com.empresa.proyecto.domain.Estado;
import java.util.Set;

public class Uso {
    boolean iguales(Estado uno, Estado otro) {
        return uno.equals(otro) && Set.of(uno).contains(otro);
    }
}
