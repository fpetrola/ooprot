package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.List;

/**
 * Métricas por método calculadas a mano (propios = atributos de Envidioso; ajenos = ATFD):
 * <pre>
 * nada            propios {}                ajenos {}                    LAA null  ATFD 0 FDP 0
 * propio          propios {escala}          ajenos {}                    LAA 1     ATFD 0 FDP 0
 * envidia         propios {punto, escala}   ajenos {Punto.x, Punto.y}    LAA 1/2   ATFD 2 FDP 1
 * noEsDato        propios {punto}           ajenos {}                    LAA 1     ATFD 0 FDP 0
 * mover           propios {punto, escala}   ajenos {Punto.x}             LAA 2/3   ATFD 1 FDP 1
 * conJdk          propios {}                ajenos {}                    LAA null  ATFD 0 FDP 0
 * soloAjeno       propios {}                ajenos {Punto.x, Punto.y}    LAA 0     ATFD 2 FDP 1
 * dosProveedores  propios {}                ajenos {Punto.x, Etiqueta.texto} LAA 0 ATFD 2 FDP 2
 * enLambdas       propios {}                ajenos {Punto.x, Punto.y}    LAA 0     ATFD 2 FDP 1
 * </pre>
 * ATFD de la clase = |{Punto.x, Punto.y, Etiqueta.texto}| = 3. La constante estática
 * {@code Punto.ORIGEN} no es un dato ajeno.
 */
public class Envidioso {

    private final Punto punto;
    private int escala;

    public Envidioso(Punto punto) {
        this.punto = punto;
    }

    public int nada() {
        return 1;
    }

    public int propio() {
        return escala * 2;
    }

    public int envidia() {
        return punto.x() + punto.coordY() + punto.x + escala;
    }

    public int noEsDato() {
        return punto.suma();
    }

    public void mover() {
        punto.moverX(escala);
    }

    public int conJdk() {
        return List.of(1).size() + BigDecimal.ZERO.intValue() + java.math.BigInteger.ONE.intValue();
    }

    public int soloAjeno(Punto otro) {
        return otro.x() + otro.coordY() + Punto.ORIGEN.suma();
    }

    public String dosProveedores(Punto otro, Etiqueta etiqueta) {
        return otro.x() + etiqueta.texto();
    }

    public int enLambdas(List<Punto> puntos) {
        return puntos.stream().map(Punto::x).reduce(0, Integer::sum)
                + puntos.stream().mapToInt(cada -> cada.coordY()).sum();
    }
}
