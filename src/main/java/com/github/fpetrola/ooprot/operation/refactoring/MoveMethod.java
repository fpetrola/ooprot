package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;

import com.github.fpetrola.ooprot.operation.ParameterSpec;

/** {@code moveMethod} (mcp2.md): mueve un método a la clase dueña de los datos que usa. No disponible en esta etapa. */
public final class MoveMethod extends UnavailableOperation {

    public MoveMethod() {
        super("moveMethod", "Mueve un método a la clase dueña de los datos que usa.",
                ParameterSpec.none()
                        .withRequiredText("sourceClass", "Clase que hoy tiene el método (nombre simple).")
                        .withRequiredText("method", "Selector del método, o selector/aridad si está sobrecargado.")
                        .withRequiredText("targetClass", "Clase dueña de los datos (nombre simple)."),
                "defineMessage en la clase destino con el cuerpo adaptado a sus propios datos; cuando el original ya no"
                        + " tiene emisores, removeMethod lo quita. Redirigir a sus emisores requiere escalate.",
                List.of(ArgumentCheck.classNames("sourceClass", "targetClass"), ArgumentCheck.selectors("method")));
    }
}
