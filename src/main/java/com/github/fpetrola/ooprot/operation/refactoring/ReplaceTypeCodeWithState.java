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
                "El rol de estado con defineRole (las transiciones o el comportamiento que cambia, por ejemplo"
                        + " siguiente()); un concepto por estado con defineConcept, sin colaboradores si no tiene datos, que"
                        + " cumple el rol con addImplementor; en el dueño, el estado interno del tipo del rol con addCollaborator"
                        + " (internal, initial: new EstadoInicial()) y transiciones como estado = estado.siguiente()."
                        + " Quitar el código de tipo original requiere escalate.",
                List.of(ArgumentCheck.classNames("class", "stateRoleName"), ArgumentCheck.variables("field")));
    }
}
