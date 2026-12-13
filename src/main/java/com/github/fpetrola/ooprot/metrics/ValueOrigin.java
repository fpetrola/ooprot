package com.github.fpetrola.ooprot.metrics;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * De dónde sale un valor que devuelve un método (D-069, D-076, D-077): del estado propio (con los campos de los que
 * sale), del propio objeto ({@code this}, un alias, otra instancia del propio tipo), de un relleno neutro (un
 * literal, una constante, {@code throw}) o de otra cosa (un parámetro, un cálculo, otro objeto). Al juntar
 * ramas, "otra cosa" gana; el estado propio gana sobre el relleno; estado propio y propio objeto mezclados son
 * "otra cosa".
 *
 * <p>Lleva además cuántos contenedores armados en el método envuelven al valor ({@code Optional.of(f)},
 * {@code List.of(f)}, {@code new X[] { f }}): sacar un elemento de un contenedor armado con el campo devuelve el
 * campo; sacar un elemento de un campo que es una colección devuelve un elemento, que no es el estado entero
 * (D-077).
 *
 * <p>Y si el valor es la colección propia entera solo que en otro orden ({@code sorted}, {@code reversed},
 * {@code descendingSet}...): ordenar no descarta elementos, así que sigue siendo el estado entero; el rechazo lo dice
 * con otras palabras (D-088).
 */
final class ValueOrigin {

    private static final ValueOrigin FILLER = new ValueOrigin(Kind.FILLER, Set.of(), 0, false);
    private static final ValueOrigin OTHER = new ValueOrigin(Kind.OTHER, Set.of(), 0, false);
    private static final ValueOrigin SELF = new ValueOrigin(Kind.SELF, Set.of(), 0, false);

    private enum Kind {
        FILLER, OWN, SELF, OTHER
    }

    private final Kind kind;
    private final Set<String> fields;
    private final int wrappers;
    private final boolean reordered;

    private ValueOrigin(Kind kind, Set<String> fields, int wrappers, boolean reordered) {
        this.kind = kind;
        this.fields = Set.copyOf(fields);
        this.wrappers = wrappers;
        this.reordered = reordered;
    }

    private ValueOrigin(Kind kind, Set<String> fields, int wrappers) {
        this(kind, fields, wrappers, false);
    }

    static ValueOrigin filler() {
        return FILLER;
    }

    static ValueOrigin other() {
        return OTHER;
    }

    static ValueOrigin ownField(String field) {
        return new ValueOrigin(Kind.OWN, Set.of(field), 0);
    }

    /** El propio objeto: {@code this}, un alias suyo, un parámetro o una instancia nueva del propio tipo (E-083). */
    static ValueOrigin self() {
        return SELF;
    }

    /** Lo que vale un valor que puede salir de cualquiera de los dos (ramas, argumentos de un envoltorio). */
    ValueOrigin joinedWith(ValueOrigin other) {
        if (kind == Kind.OTHER || other.kind == Kind.OTHER) {
            return OTHER;
        }
        if (kind == Kind.FILLER) {
            return other;
        }
        if (other.kind == Kind.FILLER) {
            return this;
        }
        if (kind != other.kind) {
            return OTHER;
        }
        Set<String> joined = new LinkedHashSet<>(fields);
        joined.addAll(other.fields);
        return new ValueOrigin(kind, joined, Math.max(wrappers, other.wrappers), reordered || other.reordered);
    }

    /** La misma colección propia entera, en otro orden ({@code sorted}, {@code reversed}): sigue siendo el estado (D-088). */
    ValueOrigin reordered() {
        return kind == Kind.OWN ? new ValueOrigin(kind, fields, wrappers, true) : this;
    }

    /** Si es la colección propia entera vista en otro orden (para el texto del rechazo, D-088). */
    boolean isReordered() {
        return kind == Kind.OWN && reordered;
    }

    /** El valor metido en un contenedor armado en el método ({@code Optional.of}, {@code List.of}, un arreglo). */
    ValueOrigin wrapped() {
        return kind == Kind.OWN || kind == Kind.SELF ? new ValueOrigin(kind, fields, wrappers + 1, reordered) : this;
    }

    /**
     * Un elemento elegido del valor ({@code getFirst()}, {@code getLast()}, {@code next()}, el de un {@code for}): si el
     * valor es un contenedor armado con el estado propio, el elemento es ese estado; si es el campo mismo (una
     * colección propia), un elemento no es el estado entero y cuenta como otra cosa (D-077).
     */
    ValueOrigin element() {
        if (kind == Kind.OWN || kind == Kind.SELF) {
            return wrappers > 0 ? new ValueOrigin(kind, fields, wrappers - 1) : OTHER;
        }
        return this;
    }

    /**
     * Un elemento elegido por un índice o una clave fija ({@code get(0)}, {@code get("total")}, {@code partes[1]},
     * {@code get(PRIMERO)}): de un contenedor armado con el estado propio, ese estado; de una colección propia,
     * también estado propio, porque la colección se usa como registro posicional y cada posición es un campo
     * disfrazado (D-077, E-087).
     */
    ValueOrigin picked() {
        return (kind == Kind.OWN || kind == Kind.SELF) && wrappers > 0 ? new ValueOrigin(kind, fields, wrappers - 1) : this;
    }

    /** Lo que hay dentro de un {@code Optional} ({@code get()}, {@code orElseThrow()}): un campo opcional es el campo. */
    ValueOrigin unwrapped() {
        return (kind == Kind.OWN || kind == Kind.SELF) && wrappers > 0 ? new ValueOrigin(kind, fields, wrappers - 1) : this;
    }

    /** Si sale del estado propio (y solo de él o de rellenos), quizá dentro de contenedores armados con él. */
    boolean isOwnState() {
        return kind == Kind.OWN;
    }

    /** Si es el propio objeto, sin envolver: leerle un campo es leer el estado propio. */
    boolean isSelf() {
        return kind == Kind.SELF && wrappers == 0;
    }

    /** Si es un relleno neutro (literal, constante). */
    boolean isFiller() {
        return kind == Kind.FILLER;
    }

    /** Si el valor sale de otra cosa (un parámetro, un cálculo, otro objeto). */
    boolean isOther() {
        return kind == Kind.OTHER;
    }

    /** Si tiene contenedores armados alrededor (filtrarlo no elige entre elementos del estado propio). */
    boolean isWrapped() {
        return wrappers > 0;
    }

    /** Los campos propios de los que sale, o vacío si no sale del estado propio. */
    Set<String> fields() {
        return kind == Kind.OWN ? fields : Set.of();
    }
}
