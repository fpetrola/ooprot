package com.empresa.proyecto.domain.z80;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class Z80Test {

    private static List<Octet> program(int... bytes) {
        List<Octet> octets = new ArrayList<>();
        for (int b : bytes) {
            octets.add(new Octet(b));
        }
        return octets;
    }

    private static Z80 cpuRunning(Memory memory, int... bytes) {
        memory.load(Address.START, program(bytes));
        Z80 cpu = new Z80(memory);
        cpu.reset();
        return cpu;
    }

    private static void steps(Z80 cpu, int count) {
        for (int i = 0; i < count; i++) {
            cpu.step();
        }
    }

    @Test
    public void addsTwoNumbersAndStoresTheResult() {
        Memory memory = new Memory();
        Z80 cpu = cpuRunning(memory,
                0x3E, 5,          // LD A,5
                0x06, 7,          // LD B,7
                0x80,             // ADD A,B
                0x32, 0x00, 0x10, // LD (1000h),A
                0x76);            // HALT

        steps(cpu, 5);

        assertEquals(new Octet(12), memory.read(new Address(0x1000)));
    }

    @Test
    public void additionWrapsAroundAt256() {
        Memory memory = new Memory();
        Z80 cpu = cpuRunning(memory, 0x3E, 200, 0x06, 100, 0x80, 0x32, 0x00, 0x10, 0x76);

        steps(cpu, 5);

        assertEquals(new Octet(44), memory.read(new Address(0x1000)));
    }

    @Test
    public void jumpSkipsCode() {
        Memory memory = new Memory();
        Z80 cpu = cpuRunning(memory,
                0xC3, 0x06, 0x00, // JP 0006h
                0x3E, 1,          // LD A,1 (skipped)
                0x00,             // NOP (skipped)
                0x3E, 42,         // 0006h: LD A,42
                0x32, 0x00, 0x20, // LD (2000h),A
                0x76);

        steps(cpu, 4);

        assertEquals(new Octet(42), memory.read(new Address(0x2000)));
    }

    @Test
    public void aHaltedCpuDoesNothingMore() {
        Memory memory = new Memory();
        Z80 cpu = cpuRunning(memory, 0x76, 0x3E, 9, 0x32, 0x00, 0x10);

        steps(cpu, 10);

        assertEquals(Octet.ZERO, memory.read(new Address(0x1000)));
    }

    @Test
    public void theCpuStartsHaltedUntilReset() {
        Memory memory = new Memory();
        memory.load(Address.START, program(0x3E, 9, 0x32, 0x00, 0x10));
        Z80 cpu = new Z80(memory);

        steps(cpu, 2);
        assertEquals(Octet.ZERO, memory.read(new Address(0x1000)));

        cpu.reset();
        steps(cpu, 2);
        assertEquals(new Octet(9), memory.read(new Address(0x1000)));
    }

    @Test
    public void unsupportedOpcodesFail() {
        Z80 cpu = cpuRunning(new Memory(), 0xED);

        assertThrows(IllegalStateException.class, cpu::step);
    }
}
