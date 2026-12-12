package com.github.fpetrola.ooprot.rules.body;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SuperExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * El colaborador directo del que sale un extraño: el amigo (campo, parámetro, objeto creado) al que se le
 * pidió el objeto que después recibe el mensaje. Es el que tiene que ofrecer el mensaje nuevo, así que la
 * sugerencia de {@code LAW_OF_DEMETER} apunta a su tipo (arrastre de la Fase 3, D-067). Sigue la cadena
 * de mensajes, los argumentos de las estáticas que envuelven, los paréntesis y las variables locales con
 * un único inicializador.
 */
final class DirectCollaborator {

    private final MessageSend sends;
    private final ReceiverTypes types;

    DirectCollaborator(MessageSend sends, ReceiverTypes types) {
        this.sends = sends;
        this.types = types;
    }

    /** El tipo del colaborador directo del que salió el extraño, si se lo puede seguir. */
    Optional<ResolvedType> of(Expression stranger) {
        return friendBehind(stranger, new HashSet<>()).map(types::typeOf);
    }

    private Optional<Expression> friendBehind(Expression expression, Set<Node> visiting) {
        if (!visiting.add(expression)) {
            return Optional.empty();
        }
        if (expression instanceof EnclosedExpr enclosed) {
            return friendBehind(enclosed.getInner(), visiting);
        }
        if (expression instanceof MethodCallExpr call && sends.isStatic(call)) {
            return call.getArguments().stream().map(argument -> friendBehind(argument, visiting)).flatMap(Optional::stream)
                    .findFirst();
        }
        Optional<Expression> scope = scopeOf(expression).filter(candidate -> !(candidate instanceof ThisExpr)
                && !(candidate instanceof SuperExpr));
        if (scope.isPresent()) {
            return sends.kindOf(scope.get()).isStranger() ? friendBehind(scope.get(), visiting) : scope;
        }
        return initializerOf(expression).flatMap(initializer -> friendBehind(initializer, visiting))
                .or(() -> sends.contaminationOf(expression).filter(Expression.class::isInstance).map(Expression.class::cast)
                        .flatMap(source -> friendBehind(source, visiting)));
    }

    private Optional<Expression> scopeOf(Expression expression) {
        if (expression instanceof MethodCallExpr call) {
            return call.getScope();
        }
        return Optional.empty();
    }

    /** El inicializador de la variable local que nombra la expresión, si es la única con ese nombre en el miembro. */
    private Optional<Expression> initializerOf(Expression expression) {
        if (!(expression instanceof NameExpr name)) {
            return Optional.empty();
        }
        Optional<BodyDeclaration> member = expression.findAncestor(BodyDeclaration.class);
        if (member.isEmpty()) {
            return Optional.empty();
        }
        List<VariableDeclarator> locals = member.get().findAll(VariableDeclarator.class,
                variable -> variable.getNameAsString().equals(name.getNameAsString()));
        return locals.size() == 1 ? locals.get(0).getInitializer() : Optional.empty();
    }
}
