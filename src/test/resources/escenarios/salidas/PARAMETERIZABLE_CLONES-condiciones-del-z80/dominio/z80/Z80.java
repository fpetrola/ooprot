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

    private Flags flags = Flags.CLEAR;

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

    public void executeNext() {
        fetch().executeAsOpcodeOn(this);
    }

    public void reset() {
        pc = Address.START;
        state = new Running();
    }

    public void subtractBFromA() {
        boolean borrow = a.borrowsWhenSubtracting(b);
        a = a.subtract(b);
        flags = Flags.after(a, borrow);
    }

    public void decrementB() {
        b = b.decrement();
        flags = flags.keepCarryWithZeroOf(b);
    }

    public void jumpAbsoluteIf(Condition condition) {
        Address target = fetchAddress();
        if (condition.holdsFor(flags)) {
            pc = target;
        }
    }

    public void addBToAWithFlags() {
        boolean carry = a.carriesWhenAdding(b);
        a = a.add(b);
        flags = Flags.after(a, carry);
    }
}
