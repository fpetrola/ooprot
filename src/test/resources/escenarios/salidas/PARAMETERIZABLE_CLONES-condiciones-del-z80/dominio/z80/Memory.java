package com.empresa.proyecto.domain.z80;

import java.util.List;
import java.util.ArrayList;

/**
 * Holds the 64 KB addressable by the CPU.
 */
public final class Memory {

    private final List<Octet> cells = new ArrayList<>();

    public Octet read(Address address) {
        initialize();
        return cells.get(address.indexInto(cells.size()));
    }

    public void write(Address address, Octet data) {
        initialize();
        cells.set(address.indexInto(cells.size()), data);
    }

    public void load(Address start, List<Octet> program) {
        Address current = start;
        for (Octet data : program) {
            write(current, data);
            current = current.next();
        }
    }

    private void initialize() {
        while (cells.size() < 0x10000) {
            cells.add(Octet.ZERO);
        }
    }
}
