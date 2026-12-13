package com.github.fpetrola.ooprot.metrics;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;

/**
 * Decide por la procedencia, no por el nombre ni por la forma, si un método es un accesor de atributos de
 * su clase (D-036, ampliado en la Fase 4 por D-058 y D-069, E-026 a E-032, E-072 a E-074):
 * <ul>
 * <li><b>getter</b>: de instancia, no {@code void}; todo lo que devuelve sale del estado propio (o es un
 *     relleno neutro), siguiendo alias locales, contenedores, vistas, envoltorios e identidades
 *     ({@link FieldProvenance}); las otras sentencias no importan;</li>
 * <li><b>setter</b>: de instancia, con parámetros; su cuerpo son solo asignaciones simples ({@code =}) de un
 *     parámetro (quizá entre paréntesis, con cast o en {@code Objects.requireNonNull}) a un campo, y a lo sumo
 *     un {@code return this;} final (setter fluido).</li>
 * </ul>
 * El campo es de instancia (o componente de record) de la clase que declara el método o de uno de sus
 * ancestros. Una asignación compuesta ({@code saldo += monto}) cambia el estado con lo que había: es
 * comportamiento, no un setter. Un getter delegado ({@code return detalle.total();}) tampoco es accesor:
 * es "ocultar al delegado" (E-033, aceptada en D-058). {@code darTotal()} que devuelve un campo es un
 * getter aunque no se llame {@code get...}.
 */
public final class Accessor {

    private final MethodDeclaration method;
    private final Optional<TypeDeclaration<?>> owner;

    public Accessor(MethodDeclaration method) {
        this.method = method;
        this.owner = method.findAncestor(TypeDeclaration.class).map(type -> (TypeDeclaration<?>) type);
    }

    /** El método como si estuviera declarado en {@code owner} (para juzgar un método antes de agregarlo). */
    public Accessor(MethodDeclaration method, TypeDeclaration<?> owner) {
        this.method = method;
        this.owner = Optional.of(owner);
    }

    /** Los atributos a los que accede (uno un getter; los asignados un setter), o vacío si no es accesor. */
    Set<String> attributes() {
        if (method.isStatic() || method.getBody().isEmpty() || method.getBody().get().getStatements().isEmpty()) {
            return Set.of();
        }
        NodeList<Statement> statements = method.getBody().get().getStatements();
        Set<String> fields = instanceFields();
        Set<String> found = method.getType().isVoidType() ? Set.of() : returned(statements, fields);
        return found.isEmpty() ? assigned(statements, fields) : found;
    }

    public boolean isAccessor() {
        return !attributes().isEmpty();
    }

    /** Qué clase de accesor es y de qué campos, para la evidencia ({@code getter de total}); vacío si no lo es. */
    public Optional<String> describe() {
        Set<String> attributes = attributes();
        if (attributes.isEmpty()) {
            return Optional.empty();
        }
        String kind = !method.getType().isVoidType() && !assigned(method.getBody().orElseThrow().getStatements(),
                instanceFields()).equals(attributes) ? "getter" : "setter";
        return Optional.of(kind + " de " + String.join(", ", attributes));
    }

    /** Los campos de los que sale lo que devuelve, por procedencia y no por forma (D-069). */
    private Set<String> returned(NodeList<Statement> statements, Set<String> fields) {
        return new FieldProvenance(method, fields, owner).returnedFields();
    }

    private static Optional<Expression> returnedValue(Statement statement) {
        return statement.toReturnStmt().flatMap(ReturnStmt::getExpression);
    }

    private Set<String> assigned(NodeList<Statement> statements, Set<String> fields) {
        if (method.getParameters().isEmpty()) {
            return Set.of();
        }
        List<Statement> assignments = statements;
        if (endsReturningThis(statements)) {
            assignments = statements.subList(0, statements.size() - 1);
        } else if (!method.getType().isVoidType()) {
            return Set.of();
        }
        Set<String> attributes = new LinkedHashSet<>();
        for (Statement statement : assignments) {
            Optional<String> field = statement.toExpressionStmt().map(ExpressionStmt::getExpression)
                    .flatMap(Expression::toAssignExpr)
                    .filter(assignment -> assignment.getOperator() == AssignExpr.Operator.ASSIGN)
                    .filter(assignment -> new TrivialWrapper(assignment.getValue()).name().filter(this::isParameter).isPresent())
                    .flatMap(assignment -> fieldTarget(assignment))
                    .filter(fields::contains);
            if (field.isEmpty()) {
                return Set.of();
            }
            attributes.add(field.get());
        }
        return attributes;
    }

    private static boolean endsReturningThis(NodeList<Statement> statements) {
        return statements.size() > 1 && returnedValue(statements.get(statements.size() - 1))
                .filter(Expression::isThisExpr).isPresent();
    }

    /** {@code f = p} (con {@code f} distinto de {@code p}) o {@code this.f = p}. */
    private Optional<String> fieldTarget(AssignExpr assignment) {
        Expression target = assignment.getTarget();
        if (target.isFieldAccessExpr() && target.asFieldAccessExpr().getScope() instanceof ThisExpr) {
            return Optional.of(target.asFieldAccessExpr().getNameAsString());
        }
        return target.toNameExpr().map(NameExpr::getNameAsString).filter(name -> !isParameter(name));
    }

    private boolean isParameter(String name) {
        return method.getParameters().stream().map(Parameter::getNameAsString).anyMatch(name::equals);
    }

    /** Los campos de instancia de la clase dueña y de sus ancestros (E-032); los componentes de un record. */
    private Set<String> instanceFields() {
        Set<String> fields = new HashSet<>();
        owner.ifPresent(type -> {
            type.getFields().stream().filter(field -> !field.isStatic())
                    .forEach(field -> field.getVariables().forEach(variable -> fields.add(variable.getNameAsString())));
            if (type instanceof RecordDeclaration record) {
                record.getParameters().forEach(component -> fields.add(component.getNameAsString()));
            }
            if (type instanceof ClassOrInterfaceDeclaration declaration && !declaration.getExtendedTypes().isEmpty()) {
                new MeasuredClass(type).addInheritedInstanceFieldsTo(fields);
            }
        });
        return fields;
    }
}
