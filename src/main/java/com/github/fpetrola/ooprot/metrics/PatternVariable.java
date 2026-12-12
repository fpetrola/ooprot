package com.github.fpetrola.ooprot.metrics;

import java.util.Comparator;
import java.util.Optional;

import com.github.javaparser.Position;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;

/**
 * Una variable de patrón ({@code o instanceof Dato d}, {@code case Dato d ->}). El symbol solver de
 * JavaParser 3.28 resuelve las llamadas sobre ellas, pero no siempre los accesos a campos: falla en un
 * {@code case}, en un ternario, en un {@code while} y después de un {@code if (!(o instanceof Dato d))
 * return ...;}. Acá el campo se busca en el tipo declarado en el patrón, también a lo largo de una
 * cadena ({@code d.otro.a}). La variable es la declaración de patrón con ese nombre más cercana antes
 * del uso dentro del mismo miembro de la clase: si el código compila, es la que está en alcance salvo
 * que dos patrones del mismo miembro repitan el nombre con alcances cruzados (límite, D-036).
 */
final class PatternVariable {

    private final TypePatternExpr pattern;

    private PatternVariable(TypePatternExpr pattern) {
        this.pattern = pattern;
    }

    /** El campo que nombra un acceso con punto cuyo receptor es (o empieza en) una variable de patrón. */
    static Optional<ResolvedValueDeclaration> fieldOf(FieldAccessExpr access, MeasuredClass measured) {
        return typeOf(access.getScope(), measured).flatMap(type -> measured.resolved(access, () -> type.getAllFields()
                .stream()
                .filter(field -> field.getName().equals(access.getNameAsString()))
                .<ResolvedValueDeclaration>map(field -> field)
                .findFirst()));
    }

    private static Optional<ResolvedReferenceTypeDeclaration> typeOf(Expression expression, MeasuredClass measured) {
        if (expression.isNameExpr()) {
            return namedBy(expression).map(variable -> variable.type(measured));
        }
        if (!expression.isFieldAccessExpr()) {
            return Optional.empty();
        }
        FieldAccessExpr inner = expression.asFieldAccessExpr();
        Optional<ResolvedValueDeclaration> field;
        try {
            field = Optional.of(inner.resolve());
        } catch (RuntimeException e) {
            field = fieldOf(inner, measured);
        }
        return field.flatMap(value -> measured.resolved(inner, () -> value.getType().isReferenceType()
                ? value.getType().asReferenceType().getTypeDeclaration()
                : Optional.<ResolvedReferenceTypeDeclaration>empty()));
    }

    /** La variable de patrón que nombra una expresión: la declaración con ese nombre más cercana antes del uso. */
    private static Optional<PatternVariable> namedBy(Expression expression) {
        String name = expression.asNameExpr().getNameAsString();
        Optional<Position> use = expression.getBegin();
        return expression.findAncestor(BodyDeclaration.class)
                .flatMap(member -> ((Node) member).findAll(TypePatternExpr.class).stream()
                        .filter(candidate -> candidate.getNameAsString().equals(name))
                        .filter(candidate -> use.isPresent() && candidate.getBegin().filter(begin -> begin.isBefore(use.get()))
                                .isPresent())
                        .max(Comparator.comparing(candidate -> candidate.getBegin().orElseThrow())))
                .map(PatternVariable::new);
    }

    private ResolvedReferenceTypeDeclaration type(MeasuredClass measured) {
        return measured.resolved(pattern, () -> pattern.getType().resolve().asReferenceType().getTypeDeclaration()
                .orElseThrow());
    }

    @Override
    public String toString() {
        return pattern.toString();
    }
}
