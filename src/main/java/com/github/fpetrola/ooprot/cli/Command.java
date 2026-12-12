package com.github.fpetrola.ooprot.cli;

import java.io.PrintStream;
import java.util.List;

/** Un subcomando de la línea de comandos ({@code serve}; más adelante {@code approve}, {@code seal}). */
interface Command {

    boolean answersTo(String name);

    /** Ejecuta el comando con los argumentos que siguen a su nombre y devuelve el código de salida. */
    int run(List<String> arguments);

    void describeUsageOn(PrintStream err);
}
