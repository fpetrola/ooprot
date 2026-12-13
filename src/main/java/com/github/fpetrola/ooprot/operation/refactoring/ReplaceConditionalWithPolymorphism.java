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
                "Un concepto por caso con defineConcept, cada uno con su versión del mensaje que varía (defineMessage);"
                        + " el rol común y el reemplazo del condicional llegan con defineRole (planificada), addImplementor"
                        + " (planificada), generalizeCollaborator (planificada) y removeMethod (planificada). Mientras tanto,"
                        + " escalate.",
                List.of(ArgumentCheck.classNames("class", "roleName"), ArgumentCheck.selectors("method"),
                        ArgumentCheck.variables("discriminator")));
    }
}
