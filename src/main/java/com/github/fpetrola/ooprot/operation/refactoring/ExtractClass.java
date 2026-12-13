package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;

import com.github.fpetrola.ooprot.operation.ParameterSpec;

/** {@code extractClass} (mcp2.md): separa campos y métodos de una clase en una clase nueva. No disponible en esta etapa. */
public final class ExtractClass extends UnavailableOperation {

    public ExtractClass() {
        super("extractClass", "Separa campos y métodos de una clase en una clase nueva.",
                ParameterSpec.none()
                        .withRequiredText("sourceClass", "Clase de la que se extrae (nombre simple).")
                        .withRequiredText("newName", "Nombre simple de la clase nueva.")
                        .withRequiredTextList("fields", "Campos que pasan a la clase nueva.")
                        .withRequiredTextList("methods", "Selectores de los métodos que pasan a la clase nueva.")
                        .withRequiredText("responsibility", "Responsabilidad de la clase nueva, en una oración."),
                "defineConcept (o defineValueObject) con la parte extraída; addCollaborator en la clase original hacia la"
                        + " nueva; el comportamiento nuevo, con defineMessage. Los métodos de la clase original que ya nadie"
                        + " envía se quitan con removeMethod; quitar campos requiere escalate.",
                List.of(ArgumentCheck.classNames("sourceClass", "newName"), ArgumentCheck.variables("fields"),
                        ArgumentCheck.selectors("methods"), ArgumentCheck.responsibility("responsibility")));
    }
}
