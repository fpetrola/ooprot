package com.empresa.proyecto.domain.z80;

/**
 * Runs the program stored in memory.
 */
public final class Z80 {

    private final Memory memory;

    private Address pc = Address.START;

    private Octet a = Octet.ZERO;

    private Octet b = Octet.ZERO;

    private ExecutionState state = new Halted();

    public Z80(Memory memory) {
        this.memory = memory;
    }

    public Octet fetch() {
        Octet data = memory.read(pc);
        pc = pc.next();
        return data;
    }

    private Address fetchAddress() {
        Octet low = fetch();
        return low.asLowByteOf(fetch());
    }

    public void loadAImmediate() {
        a = fetch();
    }

    public void loadBImmediate() {
        b = fetch();
    }

    public void addBToA() {
        a = a.add(b);
    }

    public void jumpAbsolute() {
        pc = fetchAddress();
    }

    public void storeAAbsolute() {
        memory.write(fetchAddress(), a);
    }

    public void halt() {
        state = new Halted();
    }

    public void step() {
        state.step(this);
    }
}
