package com.github.fpetrola.ooprot.metrics;

/** Una proporción {@code parte / total}. Con total cero no aplica y se representa como {@code null} (D-036). */
final class Ratio {

    private final int part;
    private final int whole;

    private Ratio(int part, int whole) {
        this.part = part;
        this.whole = whole;
    }

    static Ratio of(int part, int whole) {
        return new Ratio(part, whole);
    }

    /** El valor como número JSON, o {@code null} si no aplica. */
    Double asJson() {
        return whole == 0 ? null : (double) part / whole;
    }

    /** Si aplica y es menor que el umbral. */
    boolean isBelow(double threshold) {
        return whole != 0 && (double) part / whole < threshold;
    }

    /** Si no aplica o no llega al umbral (sin datos no se puede afirmar que lo supere). */
    boolean isAtLeast(double threshold) {
        return whole != 0 && (double) part / whole >= threshold;
    }

    @Override
    public String toString() {
        return whole == 0 ? "n/a" : part + "/" + whole;
    }
}
