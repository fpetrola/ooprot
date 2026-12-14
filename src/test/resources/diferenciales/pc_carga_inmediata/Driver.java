import com.empresa.proyecto.domain.*;

public class Driver {
    public static void main(String[] a) {
        Cpu cpu = new Cpu();
        for (Instruction step : new Program().steps()) {
            step.executeOn(cpu);
            System.out.println(cpu.state());
        }
    }
}
