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

    private RegisterFile registers = new RegisterFile();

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

    public void jumpAbsolute() {
        pc = fetchAddress();
    }

    public void storeAAbsolute() {
        memory.write(fetchAddress(), registers.read(Register.A));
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

    public void jumpAbsoluteIf(Condition condition) {
        Address target = fetchAddress();
        if (condition.holdsFor(flags)) {
            pc = target;
        }
    }

    public void loadImmediate(Register register) {
        registers.write(register, fetch());
    }

    public void add(Register source, Register destination) {
        Octet augend = registers.read(destination);
        Octet addend = registers.read(source);
        boolean carry = augend.carriesWhenAdding(addend);
        Octet sum = augend.add(addend);
        registers.write(destination, sum);
        flags = Flags.after(sum, carry);
    }

    public void addCToA() {
        add(Register.C, Register.A);
    }

    public void addDToA() {
        add(Register.D, Register.A);
    }
}
