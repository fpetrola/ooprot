package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;

import com.github.fpetrola.ooprot.operation.ParameterSpec;

/**
 * {@code replaceConditionalWithPolymorphism} (mcp2.md): reemplaza un condicional por tipo con un rol y una
 * implementación por caso. No disponible en esta etapa.
 */
public final class ReplaceConditionalWithPolymorphism extends UnavailableOperation {

    public ReplaceConditionalWithPolymorphism() {
        super("replaceConditionalWithPolymorphism", "Reemplaza un condicional por tipo con un rol y una implementación por caso.",
                ParameterSpec.none()
                        .withRequiredText("class", "Clase que tiene el condicional (nombre simple).")
                        .withRequiredText("method", "Selector del método con el condicional, o selector/aridad.")
                        .withRequiredText("discriminator", "Campo o parámetro por el que se decide el caso.")
                        .withOptionalText("roleName", "Nombre simple del rol nuevo."),
                "El rol común con defineRole (el mensaje que varía); un concepto por caso con defineConcept, que cumple"
                        + " el rol con addImplementor y su versión del mensaje; el colaborador que decidía por tipo pasa al rol"
                        + " con generalizeCollaborator, y el método con el condicional, ya sin emisores, se quita con"
                        + " removeMethod. Reescribir un método que tiene emisores requiere escalate.",
                List.of(ArgumentCheck.classNames("class", "roleName"), ArgumentCheck.selectors("method"),
                        ArgumentCheck.variables("discriminator")));
    }
}
