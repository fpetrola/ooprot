import com.empresa.proyecto.domain.*;
import java.util.List;

public class Driver {
    public static void main(String[] a) {
        List<Parada> paradas = List.of(new Ciudad("Buenos Aires").ubicarEn(0), new Ciudad("Rosario").ubicarEn(300),
                new Ciudad("Cordoba").ubicarEn(700));
        Recorrido recorrido = new Recorrido(paradas);
        String[][] pares = {{"Buenos Aires", "Cordoba"}, {"rosario", "Cordoba"}, {"Cordoba", "Rosario"}, {"Rosario", "Cordoba"}};
        for (String[] par : pares) {
            String r;
            try { r = "" + recorrido.kilometrosEntre(par[0], par[1]); } catch (RuntimeException e) { r = e.getClass().getSimpleName() + ":" + e.getMessage(); }
            System.out.println(par[0] + " -> " + par[1] + ": " + r);
        }
        System.out.println(paradas.get(1).mismaCiudadQue(new Ciudad("Rosario").ubicarEn(5)) + " "
                + paradas.get(1).mismaCiudadQue(new Ciudad("rosario").ubicarEn(5)) + " " + paradas.get(1).mismaCiudadQue(paradas.get(2)));
    }
}
