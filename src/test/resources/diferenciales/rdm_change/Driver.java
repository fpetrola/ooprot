import com.empresa.proyecto.domain.*;
import java.math.BigDecimal;

public class Driver {
    static Dinero d(int n) { return new Dinero(new BigDecimal(n)); }
    public static void main(String[] a) {
        for (int limite : new int[] {0, 5, 10}) {
            for (int importe : new int[] {0, 3, 5, 7, 10, 12}) {
                System.out.println(limite + " " + importe + " -> " + new Tarjeta(d(limite)).admite(d(importe)));
            }
        }
    }
}
