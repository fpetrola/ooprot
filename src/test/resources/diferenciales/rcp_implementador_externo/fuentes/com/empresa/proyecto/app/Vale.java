package com.empresa.proyecto.app;

import com.empresa.proyecto.domain.Dinero;
import com.empresa.proyecto.domain.MedioDePago;

public class Vale implements MedioDePago {
    public boolean admite(Dinero importe) { return false; }
}
