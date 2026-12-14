import com.empresa.proyecto.domain.*;

public class Driver {
    public static void main(String[] a) {
        for (boolean zero : new boolean[] {false, true}) {
            for (boolean carry : new boolean[] {false, true}) {
                StringBuilder linea = new StringBuilder(zero + " " + carry + " ->");
                for (Condition condition : new JumpConditions().all()) {
                    linea.append(' ').append(condition.holdsFor(new Flags(zero, carry)));
                }
                System.out.println(linea);
            }
        }
    }
}
