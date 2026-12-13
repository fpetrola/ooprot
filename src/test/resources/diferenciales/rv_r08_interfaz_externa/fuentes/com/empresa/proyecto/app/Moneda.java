package com.empresa.proyecto.app;
import com.empresa.proyecto.domain.Dinero;
public class Moneda implements Cripto {
    @Override public boolean admite(Dinero i) { return false; }
}
