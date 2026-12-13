import com.empresa.proyecto.domain.*;
import java.math.BigDecimal;
import java.util.function.Function;

public class Driver {
    static Dinero d(int n) { return new Dinero(new BigDecimal(n)); }
    static String show(Object o) {
        if (o instanceof Dinero x) { for (int n = 0; n <= 400; n++) if (x.equals(d(n))) return "$" + n; return "$?"; }
        return String.valueOf(o);
    }
    static void probe(String name, Function<Tramite, Object> f) {
        for (int k = 0; k <= 3; k++) {
            Cuenta c = new Cuenta();
            Tramite t = new Tramite(c, d(5));
            for (int i = 0; i < k; i++) t.avanzar();
            String r;
            try { r = show(f.apply(t)); } catch (RuntimeException e) { r = e.getClass().getSimpleName() + ":" + e.getMessage(); }
            int nivel = 0; while (nivel < 400 && c.llegaA(d(nivel + 5))) nivel += 5;
            int pasos = 0; try { for (; pasos < 6; pasos++) t.avanzar(); } catch (RuntimeException e) { }
            System.out.println(name + " k=" + k + " -> " + r + " cuenta=" + nivel + " estado=" + (3 - pasos));
        }
    }
    public static void main(String[] a) {
        probe("registrar", t -> { t.registrar(); return "ok"; });
        probe("evaluarUno", t -> { return t.evaluarUno(); });
        probe("evaluarDos", t -> { return t.evaluarDos(); });
        probe("evaluarTres", t -> { return t.evaluarTres(); });
        probe("evaluarCuatro", t -> { return t.evaluarCuatro(); });
        probe("evaluarCinco", t -> { return t.evaluarCinco(); });
        probe("temprano", t -> { return t.temprano(); });
        probe("cerrar", t -> { t.cerrar(); return "ok"; });
    }
}
