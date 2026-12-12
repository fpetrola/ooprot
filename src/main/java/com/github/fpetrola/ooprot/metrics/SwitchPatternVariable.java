package com.github.fpetrola.ooprot.metrics;

import java.util.Optional;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;

/**
 * Una variable de patrón de un {@code case} ({@code case Dato d when d.a > 0 -> d.b}). El symbol
 * solver de JavaParser 3.28 resuelve las llamadas sobre ellas, pero no los accesos a campos
 * ({@code d.b}); acá el campo se busca en el tipo declarado en el patrón (D-036).
 */
final class SwitchPatternVariable {

    private final TypePatternExpr pattern;

    private SwitchPatternVariable(TypePatternExpr pattern) {
        this.pattern = pattern;
    }

    /** La variable de patrón que nombra una expresión, si es un nombre declarado en un {@code case} que la contiene. */
    static Optional<SwitchPatternVariable> namedBy(Expression expression) {
        if (!expression.isNameExpr()) {
            return Optional.empty();
        }
        String name = expression.asNameExpr().getNameAsString();
        Optional<Node> ancestor = expression.getParentNode();
        while (ancestor.isPresent()) {
            if (ancestor.get() instanceof SwitchEntry entry) {
                Optional<TypePatternExpr> declared = entry.getLabels().stream()
                        .flatMap(label -> label.findAll(TypePatternExpr.class).stream())
                        .filter(candidate -> candidate.getNameAsString().equals(name))
                        .findFirst();
                if (declared.isPresent()) {
                    return declared.map(SwitchPatternVariable::new);
                }
            }
            ancestor = ancestor.get().getParentNode();
        }
        return Optional.empty();
    }

    Optional<ResolvedValueDeclaration> field(String name, MeasuredClass measured) {
        return type(measured).getAllFields().stream()
                .filter(field -> field.getName().equals(name))
                .<ResolvedValueDeclaration>map(field -> field)
                .findFirst();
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
