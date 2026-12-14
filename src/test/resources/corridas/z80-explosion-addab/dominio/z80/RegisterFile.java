package com.empresa.proyecto.domain.z80;

import java.util.List;
import java.util.ArrayList;

/**
 * Holds the eight-bit registers of the CPU.
 */
public final class RegisterFile {

    private final List<Octet> cells = new ArrayList<>();

    public Octet read(Register register) {
        initialize();
        return cells.get(register.indexInto(cells.size()));
    }

    public void write(Register register, Octet value) {
        initialize();
        cells.set(register.indexInto(cells.size()), value);
    }

    private void initialize() {
        while (cells.size() < 8) {
            cells.add(Octet.ZERO);
        }
    }
}
