package com.github.fpetrola.ooprot.operation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.github.fpetrola.ooprot.operation.behavior.DefineMessage;
import com.github.fpetrola.ooprot.operation.behavior.RedefineMessage;
import com.github.fpetrola.ooprot.operation.modeling.RemoveClass;
import com.github.fpetrola.ooprot.operation.control.Escalate;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.operation.modeling.AddCollaborator;
import com.github.fpetrola.ooprot.operation.modeling.DefineConcept;
import com.github.fpetrola.ooprot.operation.modeling.DefineValueObject;
import com.github.fpetrola.ooprot.operation.polymorphism.AddImplementor;
import com.github.fpetrola.ooprot.operation.polymorphism.DefineRole;
import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.operation.query.ReadSource;
import com.github.fpetrola.ooprot.operation.query.RuleSetDetector;
import com.github.fpetrola.ooprot.operation.query.Smells;
import com.github.fpetrola.ooprot.operation.refactoring.ExtractClass;
import com.github.fpetrola.ooprot.operation.refactoring.GeneralizeCollaborator;
import com.github.fpetrola.ooprot.operation.refactoring.MoveMethod;
import com.github.fpetrola.ooprot.operation.refactoring.RemoveMethod;
import com.github.fpetrola.ooprot.operation.refactoring.ReplaceConditionalWithPolymorphism;
import com.github.fpetrola.ooprot.operation.refactoring.ReplacePrimitiveWithObject;
import com.github.fpetrola.ooprot.operation.refactoring.ParameterizeClasses;
import com.github.fpetrola.ooprot.operation.refactoring.ReplaceTypeCodeWithState;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.rules.RuleSet;

/** Conoce todas las operaciones del protocolo por nombre. No admite dos operaciones con el mismo nombre. */
public final class OperationCatalog {

    private final List<Operation> operations;

    public OperationCatalog(List<Operation> operations) {
        this.operations = List.copyOf(operations);
        rejectDuplicateNames();
    }

    /** El catálogo que publica el servidor; {@code smells} muestra los hallazgos de las reglas dadas (D-041). */
    public static OperationCatalog standard(RuleSet rules) {
        return new OperationCatalog(List.of(new DescribeModel(), new ReadSource(),
                new Smells(List.of(new RuleSetDetector(rules)))));
    }

    /**
     * El catálogo de producción: las consultas de {@link #standard}, las escrituras de modelado y comportamiento,
     * cada una publicada por el pipeline de escritura (Fase 4, D-025, D-060), las de polimorfismo ({@code defineRole},
     * {@code addImplementor}) y los refactorings {@code generalizeCollaborator} y {@code removeMethod} (Fase 9), también
     * por el pipeline; {@code replaceTypeCodeWithState} (Fase 9b), también por el pipeline; los cuatro refactorings
     * declarados como no disponibles y las operaciones de control {@code validateSession} y {@code escalate} (Fase 5).
     * Versión 2 (tramo 12a): {@code redefineMessage}, por el pipeline, junto a {@code defineMessage}; (tramo 12b)
     * {@code removeClass}, por el pipeline, junto a {@code removeMethod}.
     */
    public static OperationCatalog production(RuleSet rules, WritePublisher publisher) {
        List<Operation> operations = new ArrayList<>();
        standard(rules).forEach(operations::add);
        operations.add(publisher.publish(new DefineConcept()));
        operations.add(publisher.publish(new DefineValueObject()));
        operations.add(publisher.publish(new AddCollaborator()));
        operations.add(publisher.publish(new DefineMessage()));
        operations.add(publisher.publish(new RedefineMessage()));
        operations.add(publisher.publish(new DefineRole()));
        operations.add(publisher.publish(new AddImplementor()));
        operations.add(publisher.publish(new GeneralizeCollaborator()));
        operations.add(publisher.publish(new RemoveMethod()));
        operations.add(publisher.publish(new RemoveClass()));
        operations.add(new MoveMethod());
        operations.add(new ExtractClass());
        operations.add(publisher.publish(new ReplaceConditionalWithPolymorphism()));
        operations.add(publisher.publish(new ReplacePrimitiveWithObject()));
        operations.add(publisher.publish(new ReplaceTypeCodeWithState()));
        operations.add(publisher.publish(new ParameterizeClasses()));
        operations.add(new ValidateSession(rules));
        operations.add(new Escalate());
        return new OperationCatalog(operations);
    }

    public Optional<Operation> named(OperationId name) {
        return operations.stream().filter(operation -> operation.answersTo(name)).findFirst();
    }

    public void forEach(Consumer<Operation> action) {
        operations.forEach(action);
    }

    private void rejectDuplicateNames() {
        for (int i = 0; i < operations.size(); i++) {
            for (int j = i + 1; j < operations.size(); j++) {
                if (operations.get(i).sharesNameWith(operations.get(j))) {
                    throw new IllegalArgumentException(operations.get(i).<String>describeOn((name, description, parameters) ->
                            "Dos operaciones del catálogo se llaman igual: " + name));
                }
            }
        }
    }
}
