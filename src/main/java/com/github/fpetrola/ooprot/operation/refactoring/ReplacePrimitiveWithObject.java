package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;

import com.github.fpetrola.ooprot.operation.ParameterSpec;

/** {@code replacePrimitiveWithObject} (mcp2.md): reemplaza un campo primitivo por un value object. No disponible en esta etapa. */
public final class ReplacePrimitiveWithObject extends UnavailableOperation {

    public ReplacePrimitiveWithObject() {
        super("replacePrimitiveWithObject", "Reemplaza un campo primitivo por un value object.",
                ParameterSpec.none()
                        .withRequiredText("class", "Clase que tiene el campo (nombre simple).")
                        .withRequiredText("field", "Campo primitivo a reemplazar.")
                        .withRequiredText("valueObjectName", "Nombre simple del value object nuevo.")
                        .withOptionalTextMap("operatorMapping", "Operador a selector del value object, por ejemplo {\"+\": \"sumar\"}."),
                "defineValueObject con el primitivo como campo y operaciones reales; addCollaborator con el nuevo tipo."
                        + " Quitar el campo primitivo original requiere escalate.",
                List.of(ArgumentCheck.classNames("class", "valueObjectName"), ArgumentCheck.variables("field"),
                        (request, parser) -> request.textMap("operatorMapping")
                                .forEach((operator, selector) -> parser.selector("operatorMapping." + operator, selector))));
    }
}
