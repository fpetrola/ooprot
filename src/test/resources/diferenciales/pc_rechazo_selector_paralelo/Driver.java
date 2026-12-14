import com.empresa.proyecto.domain.*;

public class Driver {
    public static void main(String[] a) {
        Cpu cpu = new Cpu();
        new LoadAImmediate().executeOn(cpu);
        new LoadBImmediate().executeOn(cpu);
        System.out.println(cpu.state());
    }
}
