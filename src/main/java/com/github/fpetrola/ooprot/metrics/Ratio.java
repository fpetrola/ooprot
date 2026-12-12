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

    @Override
    public String toString() {
        return whole == 0 ? "n/a" : part + "/" + whole;
    }
}
