package com.empresa.proyecto.app;
import com.empresa.proyecto.domain.*;
public class TarjetaVip extends Tarjeta {
    public TarjetaVip(Dinero r) { super(r); }
    @Override public boolean esTarjeta() { return false; }
}
