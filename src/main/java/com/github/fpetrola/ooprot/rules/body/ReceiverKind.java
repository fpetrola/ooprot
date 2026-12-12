package com.github.fpetrola.ooprot.rules.body;

/**
 * De dónde viene el objeto que recibe un mensaje, según la Ley de Deméter: los "amigos" del método son
 * el propio objeto, sus campos, sus parámetros, los objetos que crea, el resultado de un mensaje a sí
 * mismo y las constantes; cualquier otro (lo que devuelve otro objeto, el campo de otro objeto) es un
 * extraño. Los elementos de una colección (o de un stream, un {@code Optional}) heredan la procedencia
 * de la colección.
 */
enum ReceiverKind {
    SELF("el propio objeto"),
    FIELD("un campo propio"),
    PARAMETER("un parámetro"),
    CREATED("un objeto creado en el método"),
    SELF_RESULT("el resultado de un mensaje a sí mismo"),
    CONSTANT("una constante"),
    STRANGER("un objeto que devolvió otro objeto");

    private final String description;

    ReceiverKind(String description) {
        this.description = description;
    }

    boolean isStranger() {
        return this == STRANGER;
    }

    /** El peor de los dos: si alguno es un extraño, extraño. */
    ReceiverKind worst(ReceiverKind other) {
        return isStranger() ? this : other.isStranger() ? other : this;
    }

    @Override
    public String toString() {
        return description;
    }
}
