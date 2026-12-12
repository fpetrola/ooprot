package com.github.fpetrola.ooprot.operation;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.outcome.OperationId;

/** Conoce todas las operaciones del protocolo por nombre. No admite dos operaciones con el mismo nombre. */
public final class OperationCatalog {

    private final List<Operation> operations;

    public OperationCatalog(List<Operation> operations) {
        this.operations = List.copyOf(operations);
        rejectDuplicateNames();
    }

    /** El catálogo que publica el servidor. */
    public static OperationCatalog standard() {
        return new OperationCatalog(List.of(new DescribeModel()));
    }

    public Optional<Operation> named(OperationId name) {
        return operations.stream().filter(operation -> operation.answersTo(name)).findFirst();
    }

    public void forEach(Consumer<Operation> action) {
        operations.forEach(action);
    }

    private void rejectDuplicateNames() {
        Set<OperationId> names = new HashSet<>();
        operations.forEach(operation -> {
            OperationId name = operation.describeOn((operationName, description, parameters) -> operationName);
            if (!names.add(name)) {
                throw new IllegalArgumentException("Dos operaciones del catálogo se llaman igual: " + name);
            }
        });
    }
}
