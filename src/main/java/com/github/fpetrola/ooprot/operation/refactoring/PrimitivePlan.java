package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.operation.modeling.GeneratedCode;
import com.github.fpetrola.ooprot.operation.modeling.NewClass;
import com.github.fpetrola.ooprot.rules.structure.TextComparison;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.Range;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * El plan de {@code replacePrimitiveWithObject} (D-153): las ediciones de cada clase del dominio, ubicadas por su
 * posición en el fuente (la copia que edita la foto conserva las posiciones), y el value object nuevo si hay que crearlo.
 * Primero cambian los tipos, después se quitan las guardas que pasan al value object y al final se reescriben las
 * expresiones, de la última a la primera, para que una reescritura no mueva a otra.
 */
final class PrimitivePlan {

    private final ClassName owner;
    private final String field;
    private final ClassName valueObject;
    private final Map<ClassName, List<Edit>> edits;
    private final Optional<NewValueObject> created;
    private final Set<String> assumptions;

    /** El value object que se crea: su campo, las guardas que le pasan y las comparaciones que se le mudan. */
    record NewValueObject(ClassName name, String packageName, String field, List<String> guards,
            Map<String, String> comparisons, Map<String, String> returnTypes) {
    }

    PrimitivePlan(ClassName owner, String field, ClassName valueObject, Map<ClassName, List<Edit>> edits,
            Optional<NewValueObject> created, Set<String> assumptions) {
        this.owner = owner;
        this.field = field;
        this.valueObject = valueObject;
        this.edits = new LinkedHashMap<>(edits);
        this.created = created;
        this.assumptions = Set.copyOf(assumptions);
    }

    ChangeSet changes(DomainSnapshot snapshot) {
        ChangeSet changes = ChangeSet.empty();
        if (created.isPresent()) {
            NewValueObject shape = created.get();
            changes = changes.followedBy(NewClass.named(shape.name(), new PackageName(shape.packageName()))
                    .create(snapshot, declaration -> shapeOf(shape, declaration)));
        }
        for (Map.Entry<ClassName, List<Edit>> entry : edits.entrySet()) {
            List<Edit> ordered = new ArrayList<>(entry.getValue());
            ordered.sort(Comparator.comparingInt(Edit::phase).thenComparing(Edit::position, Comparator.reverseOrder()));
            changes = changes.followedBy(snapshot.edit(entry.getKey(), type -> ordered.forEach(edit -> edit.apply(type))));
        }
        return changes.withNext(next());
    }

    private void shapeOf(NewValueObject shape, ClassOrInterfaceDeclaration declaration) {
        String name = shape.name().toString();
        declaration.addMember(new GeneratedCode("private final String " + shape.field() + ";").member());
        StringBuilder constructor = new StringBuilder("public " + name + "(String " + shape.field() + ") {\n");
        shape.guards().forEach(guard -> constructor.append(guard).append('\n'));
        constructor.append("this.").append(shape.field()).append(" = ").append(shape.field()).append(";\n}");
        declaration.addMember(new GeneratedCode(constructor.toString()).member());
        shape.comparisons().forEach((selector, body) -> declaration.addMember(new GeneratedCode("public "
                + shape.returnTypes().get(selector) + " " + selector + "(" + name + " otro) {\nreturn " + body + ";\n}")
                .member()));
        declaration.addMember(new GeneratedCode("@Override\npublic boolean equals(Object objeto) {\nreturn objeto instanceof "
                + name + " otro && java.util.Objects.equals(" + shape.field() + ", otro." + shape.field() + ");\n}").member());
        declaration.addMember(new GeneratedCode("@Override\npublic int hashCode() {\nreturn java.util.Objects.hash("
                + shape.field() + ");\n}").member());
    }

    /** Lo que queda a criterio del agente: cerrar la sesión y los supuestos del reemplazo. */
    private List<Map<String, Object>> next() {
        List<Map<String, Object>> next = new ArrayList<>();
        next.add(Map.of("operation", "validateSession", "reason", "cerrar la sesión revisa " + owner + ", " + valueObject
                + " y los emisores que cambiaron"));
        if (assumptions.contains("WRAPPED_VALUES")) {
            next.add(Map.of("assumption", "WRAPPED_VALUES", "reason", "los textos que el dominio pasaba sueltos ahora se"
                    + " envuelven con new " + valueObject + "(...): se supuso que cumplen su invariante; si no, el envío"
                    + " lanza al construir el value object en lugar de no reconocer nada"));
        }
        if (assumptions.contains("GUARD_MOVED")) {
            next.add(Map.of("assumption", "GUARD_MOVED", "reason", "la validación del texto en el constructor de " + owner
                    + " pasa al de " + valueObject + ": un texto inválido falla al construir " + valueObject
                    + ", con su mensaje"));
        }
        assumptions.stream().filter(assumption -> assumption.startsWith("COMPARISON_DELEGATED:")).sorted()
                .forEach(assumption -> {
                    String[] parts = assumption.split(":", 4);
                    next.add(Map.of("assumption", "COMPARISON_DELEGATED", "member", owner + "." + parts[1], "reason",
                            "la comparación " + parts[2] + " pasa a " + valueObject + "." + parts[3] + ": desde ahora"
                                    + " reconoce con la regla del value object, no con la que estaba escrita"));
                });
        return next;
    }

    /** La comparación con el campo como {@code campoNuevo} y el otro lado como {@code otro.campoNuevo}. */
    static String movedComparison(TextComparison comparison, String newField) {
        Expression copy = comparison.node().clone();
        Range fieldRoot = PrimitiveReplacementRequest.rangeOf(comparison.fieldRoot());
        Range otherRoot = PrimitiveReplacementRequest.rangeOf(comparison.otherRoot());
        Expression own = at(copy, Expression.class, fieldRoot);
        Expression other = at(copy, Expression.class, otherRoot);
        own.replace(new NameExpr(newField));
        other.replace(new FieldAccessExpr(new NameExpr("otro"), newField));
        return copy.toString();
    }

    /** La guarda con el parámetro renombrado, como texto. */
    static String renamed(IfStmt guard, String from, String to) {
        IfStmt copy = guard.clone();
        copy.findAll(NameExpr.class, name -> name.getNameAsString().equals(from)).forEach(name -> name.setName(to));
        return copy.toString();
    }

    /** La condición de la guarda con el parámetro renombrado, como texto. */
    static String renamedCondition(IfStmt guard, String from, String to) {
        Expression copy = guard.getCondition().clone();
        copy.findAll(NameExpr.class, name -> name.getNameAsString().equals(from)).forEach(name -> name.setName(to));
        if (copy instanceof NameExpr name && name.getNameAsString().equals(from)) {
            name.setName(to);
        }
        return copy.toString();
    }

    private static <N extends Node> N at(Node root, Class<N> kind, Range range) {
        if (kind.isInstance(root) && root.getRange().filter(range::equals).isPresent()) {
            return kind.cast(root);
        }
        return root.findFirst(kind, node -> node.getRange().filter(range::equals).isPresent())
                .orElseThrow(() -> new IllegalStateException("No se encontró en la copia el nodo en " + range));
    }

    /** Una edición de una clase, ubicada por la posición del nodo en el fuente. */
    static final class Edit {

        private final int phase;
        private final Range range;
        private final boolean wraps;
        private final Consumer<TypeDeclaration<?>> action;

        private Edit(int phase, Range range, boolean wraps, Consumer<TypeDeclaration<?>> action) {
            this.phase = phase;
            this.range = range;
            this.wraps = wraps;
            this.action = action;
        }

        int phase() {
            return phase;
        }

        com.github.javaparser.Position position() {
            return range.begin;
        }

        boolean wraps() {
            return wraps;
        }

        void apply(TypeDeclaration<?> type) {
            action.accept(type);
        }

        static Edit fieldType(String field, String valueObject) {
            return new Edit(0, Range.range(0, 0, 0, 0), false, type -> type.getFields().stream()
                    .flatMap(declaration -> declaration.getVariables().stream())
                    .filter(variable -> variable.getNameAsString().equals(field)).findFirst()
                    .ifPresent(variable -> variable.setType(new ClassOrInterfaceType(null, valueObject))));
        }

        static Edit parameterType(CallableDeclaration<?> callable, String parameter, String valueObject) {
            Range range = PrimitiveReplacementRequest.rangeOf(callable);
            return new Edit(0, range, false, type -> {
                CallableDeclaration<?> found = at(type, CallableDeclaration.class, range);
                found.getParameters().stream().filter(declared -> declared.getNameAsString().equals(parameter))
                        .forEach(declared -> declared.setType(new ClassOrInterfaceType(null, valueObject)));
            });
        }

        static Edit removal(IfStmt guard) {
            Range range = PrimitiveReplacementRequest.rangeOf(guard);
            return new Edit(1, range, false, type -> at(type, IfStmt.class, range).remove());
        }

        static Edit wrap(Expression argument, String valueObject) {
            Range range = PrimitiveReplacementRequest.rangeOf(argument);
            Class<? extends Expression> kind = argument.getClass();
            return new Edit(2, range, true, type -> {
                Expression found = at(type, kind, range);
                Expression copy = found.clone();
                found.replace(new ObjectCreationExpr(null, new ClassOrInterfaceType(null, valueObject),
                        new NodeList<>(copy)));
            });
        }

        static Edit self(Expression argument) {
            Range range = PrimitiveReplacementRequest.rangeOf(argument);
            Class<? extends Expression> kind = argument.getClass();
            return new Edit(2, range, false, type -> at(type, kind, range).replace(new ThisExpr()));
        }

        static Edit comparison(TextComparison comparison, String selector) {
            Range range = PrimitiveReplacementRequest.rangeOf(comparison.node());
            Class<? extends Expression> kind = comparison.node().getClass();
            Expression ownRoot = comparison.fieldRoot();
            Expression otherRoot = comparison.otherRoot();
            Range own = PrimitiveReplacementRequest.rangeOf(ownRoot);
            Range other = PrimitiveReplacementRequest.rangeOf(otherRoot);
            Class<? extends Expression> ownKind = ownRoot.getClass();
            Class<? extends Expression> otherKind = otherRoot.getClass();
            return new Edit(2, range, false, type -> {
                Expression found = at(type, kind, range);
                Expression receiver = at(found, ownKind, own).clone();
                Expression argument = at(found, otherKind, other).clone();
                found.replace(new MethodCallExpr(receiver, selector, new NodeList<>(argument)));
            });
        }
    }

}
