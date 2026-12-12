package com.github.fpetrola.ooprot.operation.modeling;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code defineValueObject} (Fase 4): crea un value object inmutable, con igualdad por valor, invariantes
 * validadas en el constructor y al menos una operación real (la exige {@code EMPTY_VALUE_OBJECT}). No
 * acepta campos mutables ni operaciones que sean accesores.
 */
public final class DefineValueObject implements WriteOperation<ValueObjectBlueprint> {

    private static final OperationId NAME = new OperationId("defineValueObject");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("name", "Nombre del value object: un sustantivo del dominio.")
            .withRequiredObjectList("fields", "Campos {name, type}: al menos uno (primitivos, String, BigDecimal, value objects).",
                    FieldBlueprint.FIELD)
            .withRequiredTextList("invariants", "Expresiones booleanas que valida el constructor (puede ser []).")
            .withRequiredObjectList("operations", "Operaciones {selector, params, returnType, body, visibility?}: al menos"
                    + " una que no sea accesor ni comparación.", MessageBlueprint.spec("public (por defecto) o private."))
            .withOptionalObjectList("constants", "Constantes public static final {name, args}.", ParameterSpec.none()
                    .withRequiredText("name", "Nombre en mayúsculas (CERO).")
                    .withRequiredTextList("args", "Argumentos del constructor: expresiones Java."))
            .withOptionalObjectList("factories", "Fábricas estáticas {selector, params, body}.", ParameterSpec.none()
                    .withRequiredText("selector", "Selector de la fábrica.")
                    .withRequiredTextOrObjectList("params", "Parámetros: {name, type} o solo el tipo.", MessageBlueprint.PARAMETER)
                    .withRequiredText("body", "Solo las sentencias del cuerpo; devuelve el value object."))
            .withOptionalText("package", "Subpaquete del dominio (por defecto, el paquete de dominio).");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Crea un value object inmutable, con igualdad por valor, invariantes y al menos"
                + " una operación real.", PARAMETERS);
    }

    @Override
    public ValueObjectBlueprint parse(OperationRequest request, SnippetParser parser) {
        return ValueObjectBlueprint.from(request, parser);
    }

    @Override
    public List<Precondition<ValueObjectBlueprint>> preconditions() {
        return List.of((valueObject, snapshot) -> valueObject.verifyTarget(snapshot),
                (valueObject, snapshot) -> valueObject.verifyImmutability(snapshot),
                (valueObject, snapshot) -> valueObject.verifyNoAccessors());
    }

    @Override
    public ChangeSet transform(ValueObjectBlueprint valueObject, DomainSnapshot snapshot) {
        return valueObject.transform(snapshot);
    }
}
