package com.empresa.proyecto.domain;

import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * WMC calculado a mano = 25:
 * constructor 1; signo 3; esPar 3; sumarHasta 4; nombre 4; intentar 3; bucles 4; conClaseLocal 3.
 */
public class Complejidad {

    private int n;

    public Complejidad(int n) {
        this.n = n;
    }

    // 1 + 2 ternarios = 3
    public int signo() {
        return n > 0 ? 1 : (n < 0 ? -1 : 0);
    }

    // privado, cuenta igual: 1 + && + || = 3
    private boolean esPar() {
        return n % 2 == 0 && n != 0 || n == 2;
    }

    // 1 + for + if + lambda = 4
    public int sumarHasta() {
        int total = 0;
        for (int i = 0; i < n; i++) {
            if (esPar()) {
                total += i;
            }
        }
        IntUnaryOperator doble = x -> x * 2;
        return doble.applyAsInt(total);
    }

    // 1 + 3 etiquetas de case (default no cuenta) = 4
    public String nombre() {
        switch (n) {
            case 1:
                return "uno";
            case 2:
            case 3:
                return "pocos";
            default:
                return "muchos";
        }
    }

    // 1 + 2 catch = 3
    public void intentar() {
        try {
            n++;
        } catch (IllegalStateException e) {
            n--;
        } catch (RuntimeException e) {
            n = 0;
        }
    }

    // 1 + while + do + foreach = 4
    public void bucles() {
        while (n > 10) {
            n--;
        }
        do {
            n++;
        } while (n < 0);
        for (Integer valor : List.of(1, 2)) {
            n += valor;
        }
    }

    // 1 + método de la clase local (1) + su if (1) = 3: la clase local es código de este método (E-038)
    public int conClaseLocal() {
        class Local {
            int f(int x) {
                if (x > 0) {
                    return 1;
                }
                return 0;
            }
        }
        return new Local().f(n);
    }
}
