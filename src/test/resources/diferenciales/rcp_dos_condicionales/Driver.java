import com.empresa.proyecto.domain.*;
import java.math.BigDecimal;
import java.util.List;

public class Driver {
    static Dinero d(int n) { return new Dinero(new BigDecimal(n)); }
    static String show(Object o) {
        if (o instanceof Dinero x) { for (int n = 0; n <= 400; n++) if (x.equals(d(n))) return "$" + n; return "$?"; }
        return String.valueOf(o);
    }
    public static void main(String[] a) {
        List<MedioDePago> medios = List.of(new Tarjeta(d(3)), new Efectivo(), new Transferencia());
        for (MedioDePago medio : medios) {
            for (int monto : new int[] {0, 7, 50}) {
                Cajero cajero = new Cajero(d(2));
                String r;
                try { r = show(cajero.recargoPara(medio, d(monto)) + "/" + cajero.aceptaCuotas(medio)); } catch (RuntimeException e) { r = e.getClass().getSimpleName() + ":" + e.getMessage(); }
                System.out.println(medio.getClass().getSimpleName() + " " + monto + " -> " + r);
            }
        }
    }
}
