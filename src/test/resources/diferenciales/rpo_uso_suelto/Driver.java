import com.empresa.proyecto.domain.*;
import java.util.List;

public class Driver {
    public static void main(String[] a) {
        List<Parada> paradas = List.of(new Ciudad("Buenos Aires").ubicarEn(0), new Ciudad("Rosario").ubicarEn(300),
                new Ciudad("Cordoba").ubicarEn(700));
        Recorrido recorrido = new Recorrido(paradas);
        String[][] pares = {{"Buenos Aires", "Cordoba"}, {"rosario", "CORDOBA"}, {"Cordoba", "Rosario"},
                {"Rosario", "Mendoza"}, {"buenos aires", "rosario"}, {"Rosario", "Rosario"}};
        for (String[] par : pares) {
            String r;
            try { r = "" + recorrido.kilometrosEntre(par[0], par[1]); } catch (RuntimeException e) { r = e.getClass().getSimpleName() + ":" + e.getMessage(); }
            System.out.println(par[0] + " -> " + par[1] + ": " + r);
        }
        System.out.println("capital " + recorrido.pasaPorLaCapital());
        System.out.println("capital " + new Recorrido(List.of(new Ciudad("Rosario").ubicarEn(1))).pasaPorLaCapital());
        Parada otra = new Ciudad("Rosario").ubicarEn(300);
        System.out.println("igual " + paradas.get(1).equals(otra) + " " + (paradas.get(1).hashCode() == otra.hashCode()));
        System.out.println("distinta " + paradas.get(1).equals(new Ciudad("rosario").ubicarEn(300)));
        System.out.println("km " + paradas.get(0).kilometrosHasta(paradas.get(2)));
        try { new Ciudad("Rosario").ubicarEn(-1); } catch (RuntimeException e) { System.out.println(e.getClass().getSimpleName() + ":" + e.getMessage()); }
    }
}
