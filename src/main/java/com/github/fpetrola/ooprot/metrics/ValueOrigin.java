package com.github.fpetrola.ooprot.metrics;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * De dónde sale un valor que devuelve un método (D-069): del estado propio (con los campos de los que
 * sale), de un relleno neutro (un literal, una constante, {@code throw}) o de otra cosa (un parámetro, un
 * cálculo, otro objeto). Al juntar ramas, "otra cosa" gana; el estado propio gana sobre el relleno.
 */
final class ValueOrigin {

    private static final ValueOrigin FILLER = new ValueOrigin(Kind.FILLER, Set.of());
    private static final ValueOrigin OTHER = new ValueOrigin(Kind.OTHER, Set.of());

    private enum Kind {
        FILLER, OWN, OTHER
    }

    private final Kind kind;
    private final Set<String> fields;

    private ValueOrigin(Kind kind, Set<String> fields) {
        this.kind = kind;
        this.fields = Set.copyOf(fields);
    }

    static ValueOrigin filler() {
        return FILLER;
    }

    static ValueOrigin other() {
        return OTHER;
    }

    static ValueOrigin ownField(String field) {
        return new ValueOrigin(Kind.OWN, Set.of(field));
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
        Set<String> joined = new LinkedHashSet<>(fields);
        joined.addAll(other.fields);
        return new ValueOrigin(Kind.OWN, joined);
    }

    /** Si sale del estado propio (y solo de él o de rellenos). */
    boolean isOwnState() {
        return kind == Kind.OWN;
    }

    /** Si es un relleno neutro (literal, constante). */
    boolean isFiller() {
        return kind == Kind.FILLER;
    }

    /** Los campos propios de los que sale, o vacío si no sale del estado propio. */
    Set<String> fields() {
        return kind == Kind.OWN ? fields : Set.of();
    }
}
