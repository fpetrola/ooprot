import com.empresa.proyecto.domain.*;
import java.math.BigDecimal;

public class Driver {
    public static void main(String[] a) {
        for (int importe : new int[] {0, 100, 250}) {
            for (Ajuste ajuste : new Caja().ajustes()) {
                System.out.println(importe + " -> " + ajuste.aplicadoA(new Monto(new BigDecimal(importe))));
            }
        }
    }
}
