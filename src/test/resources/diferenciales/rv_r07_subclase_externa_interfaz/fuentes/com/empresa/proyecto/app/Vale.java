package com.empresa.proyecto.app;
import com.empresa.proyecto.domain.*;
public class Vale extends Efectivo implements Digital {
    @Override public Dinero costoDeRed(Dinero i) { return i; }
}
