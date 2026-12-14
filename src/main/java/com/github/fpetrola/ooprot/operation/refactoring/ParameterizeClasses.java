package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;
import java.util.Optional;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code parameterizeClasses} (Versión 2, tramo 12f, D-168): la salida de {@code PARAMETERIZABLE_CLONES}. Reemplaza un
 * grupo de clones por una sola clase que recibe al construirse, como campo final, lo que cambiaba entre ellos (un literal o
 * una constante por lugar de hueco), reescribe cada {@code new Clon()} del dominio a {@code new Nueva(valores)} y borra los
 * clones, todo en una escritura. Es value object si los clones no tenían estado y todos los huecos son literales o
 * constantes; concepto si no (y entonces un dato primitivo es {@code PRIMITIVE_PARAMETER}, P-38 (a)). Un selector paralelo
 * no se pasa a parámetro: {@code PARALLEL_SELECTOR} con la ruta del mensaje unificado. El resultado pasa por todas las
 * reglas y por javac; un rechazo deja {@code src/} igual.
 */
public final class ParameterizeClasses implements WriteOperation<ClonePlan> {

    private static final OperationId NAME = new OperationId("parameterizeClasses");

    private static final ParameterSpec PARAMETER = ParameterSpec.none()
            .withRequiredText("name", "Nombre del campo que recibe el dato.")
            .withOptionalText("type", "Tipo del dato; por defecto, el del literal o la constante del hueco.");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredTextList("classes", "Las clases del grupo de clones (evidence.group de PARAMETERIZABLE_CLONES).")
            .withRequiredText("newName", "Nombre simple de la clase parametrizada.")
            .withRequiredObjectList("parameters", "Un parámetro {name, type?} por lugar de hueco, en el orden de"
                    + " evidence.holes.", PARAMETER)
            .withRequiredText("responsibility", "Responsabilidad de la clase parametrizada: una oración corta.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Reemplaza un grupo de clones (los que marca PARAMETERIZABLE_CLONES) por una sola"
                + " clase que recibe al construirse lo que cambiaba entre ellos; reescribe las construcciones y borra los"
                + " clones en una sola escritura.", PARAMETERS);
    }

    @Override
    public ClonePlan parse(OperationRequest request, SnippetParser parser) {
        return ClonePlan.from(request, parser);
    }

    @Override
    public List<Precondition<ClonePlan>> preconditions() {
        return List.of((plan, snapshot) -> {
            plan.analyze(snapshot);
            return Optional.empty();
        });
    }

    @Override
    public ChangeSet transform(ClonePlan plan, DomainSnapshot snapshot) {
        return plan.transform(snapshot);
    }
}
