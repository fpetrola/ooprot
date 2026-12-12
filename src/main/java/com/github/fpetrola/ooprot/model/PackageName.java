package com.github.fpetrola.ooprot.model;

import java.util.Arrays;

/** Un nombre de paquete Java calificado ({@code com.empresa.proyecto.domain}): identificadores separados por puntos. */
public final class PackageName {

    private final String name;

    public PackageName(String name) {
        if (name.isEmpty() || name.startsWith(".") || name.endsWith(".")) {
            throw new IllegalArgumentException("No es un nombre de paquete: '" + name + "'");
        }
        Arrays.stream(name.split("\\.", -1)).forEach(part -> new JavaIdentifier(part, "Cada parte del paquete"));
        this.name = name;
    }

    /** Si es este mismo paquete o uno de sus subpaquetes. */
    public boolean isWithin(PackageName other) {
        return name.equals(other.name) || name.startsWith(other.name + ".");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PackageName that && name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
