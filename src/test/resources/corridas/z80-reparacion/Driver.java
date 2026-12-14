import java.util.ArrayList;
import java.util.List;

import com.empresa.proyecto.domain.z80.Address;
import com.empresa.proyecto.domain.z80.Memory;
import com.empresa.proyecto.domain.z80.Octet;
import com.empresa.proyecto.domain.z80.Z80;

/**
 * Tramo 12g: corre dos programas Z80 cortos sobre el dominio, antes y después de la reparación, y escribe lo que se
 * observa desde afuera (la memoria). Solo usa la API que el dominio de la corrida y el reparado tienen en común.
 */
public class Driver {

    private static final Address RESULT = new Address(0x1000);

    public static void main(String[] args) {
        // LD A,5; LD B,7; ADD A,B; LD (1000h),A; HALT
        System.out.println("LD A,5; LD B,7; ADD A,B -> (1000h) = 12: "
                + run(5, 0x3E, 5, 0x06, 7, 0x80, 0x32, 0x00, 0x10, 0x76).equals(new Octet(12)));
        // LD A,80h; LD B,80h; ADD A,B; JP Z,000Ah; LD A,1; 000Ah: LD (1000h),A; HALT
        String jump;
        try {
            Octet stored = run(10, 0x3E, 0x80, 0x06, 0x80, 0x80, 0xCA, 0x0A, 0x00, 0x3E, 0x01, 0x32, 0x00, 0x10, 0x76);
            jump = stored.equals(Octet.ZERO) ? "salta (A = 0 en 1000h)"
                    : stored.equals(new Octet(1)) ? "no salta (A = 1 en 1000h)" : "no llega a guardar A";
        } catch (RuntimeException e) {
            jump = "falla: " + e.getMessage();
        }
        System.out.println("ADD A,B con resultado cero; JP Z: " + jump);
    }

    private static Octet run(int steps, int... bytes) {
        Memory memory = new Memory();
        memory.write(RESULT, new Octet(0x55));
        List<Octet> program = new ArrayList<>();
        for (int value : bytes) {
            program.add(new Octet(value));
        }
        memory.load(Address.START, program);
        Z80 cpu = new Z80(memory);
        cpu.reset();
        for (int i = 0; i < steps; i++) {
            cpu.step();
        }
        return memory.read(RESULT);
    }
}
