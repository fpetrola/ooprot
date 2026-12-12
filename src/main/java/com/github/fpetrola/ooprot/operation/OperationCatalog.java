package com.github.fpetrola.ooprot.operation;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.operation.query.ReadSource;
import com.github.fpetrola.ooprot.operation.query.RuleSetDetector;
import com.github.fpetrola.ooprot.operation.query.Smells;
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
