import com.empresa.proyecto.domain.*;

public class Driver {
    public static void main(String[] a) {
        Recorrido recorrido = new Red().abrirTroncal(700);
        String[][] pares = {{"Buenos Aires", "Cordoba"}, {" rosario", "CORDOBA "}, {"Cordoba", "Rosario"},
                {"Rosario", "Mendoza"}, {"buenos aires", "rosario"}, {"Rosario", "Rosario"}};
        for (String[] par : pares) {
            String r;
            try { r = "" + recorrido.kilometrosEntre(par[0], par[1]); } catch (RuntimeException e) { r = e.getClass().getSimpleName() + ":" + e.getMessage(); }
            System.out.println(par[0] + " -> " + par[1] + ": " + r);
        }
        System.out.println("capital " + recorrido.pasaPorLaCapital());
        try { new Red().abrirTroncal(-2); } catch (RuntimeException e) { System.out.println(e.getClass().getSimpleName() + ":" + e.getMessage()); }
    }
}
