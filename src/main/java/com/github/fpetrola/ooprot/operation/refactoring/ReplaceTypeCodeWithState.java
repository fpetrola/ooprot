package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;

import com.github.fpetrola.ooprot.operation.ParameterSpec;

/** {@code replaceTypeCodeWithState} (mcp2.md): reemplaza un campo código de tipo por un rol de estado. No disponible en esta etapa. */
public final class ReplaceTypeCodeWithState extends UnavailableOperation {

    public ReplaceTypeCodeWithState() {
        super("replaceTypeCodeWithState", "Reemplaza un campo código de tipo por un rol de estado.",
                ParameterSpec.none()
                        .withRequiredText("class", "Clase que tiene el código de tipo (nombre simple).")
                        .withRequiredText("field", "Campo con el código de tipo.")
                        .withRequiredText("stateRoleName", "Nombre simple del rol de estado nuevo."),
                "Un concepto por estado con defineConcept, cada uno con el comportamiento de su estado (defineMessage);"
                        + " el rol de estado común llega con defineRole (planificada) y addImplementor (planificada)."
                        + " Quitar el código de tipo original requiere escalate.",
                List.of(ArgumentCheck.classNames("class", "stateRoleName"), ArgumentCheck.variables("field")));
    }
}
