import com.empresa.proyecto.domain.*;
import java.math.BigDecimal;
import java.util.*;
public class Driver {
    static Dinero d(int n) { return new Dinero(new BigDecimal(n)); }
    static String show(Object o) {
        if (o instanceof Dinero x) { for (int n = 0; n <= 400; n++) if (x.equals(d(n))) return "$" + n; return "$?"; }
        return String.valueOf(o);
    }
    interface F { Object run() throws Exception; }
    static void p(String name, F f) {
        String r; try { r = show(f.run()); } catch (Throwable e) { r = e.getClass().getSimpleName(); }
        System.out.println(name + " -> " + r);
    }
    public static void main(String[] a) {
List<MedioDePago> ms = List.of(new Tarjeta(d(3)), new Efectivo(), new Transferencia());
        for (MedioDePago m : ms) for (int n : new int[] {0, 7}) { Cajero c = new Cajero(d(2)); Contador k = new Contador(); p(m.getClass().getSimpleName() + " " + n, () -> show(c.recargoPara(m, d(n), k)) + "/" + show(k.total()) + "/" + show(c.recargoPara(m, d(n), k)) + "/" + show(k.total())); }
    }
}
