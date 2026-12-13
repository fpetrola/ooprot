package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;

/**
 * Una lista de estados que solo se llena y se recorre (D-115, ampliación de la lista blanca de D-112): un campo
 * {@code private} de una clase del dominio, declarado {@code List<Código>} o {@code ArrayList<Código>}, sin
 * inicializar o con {@code new ArrayList<>()}, cuyos únicos usos en su clase son {@code lista.add(x);} como sentencia,
 * {@code size()}, {@code isEmpty()}, {@code clear()} y el iterable de un {@code for} mejorado. Ninguno de esos usos
 * compara elementos: agregar a un {@code ArrayList} no llama a {@code equals} ni a {@code hashCode}. Los elementos que
 * salen del {@code for} son variables del código y sus usos se revisan con la lista blanca de siempre. Cualquier otro uso
 * de la lista ({@code contains}, {@code indexOf}, {@code remove}, {@code get}, pasarla, devolverla, copiarla en un
 * conjunto, un {@code stream}) la descalifica, y el {@code add} vuelve a ser {@code CASE_COMPARISON} (falla cerrado).
 */
final class HistoryLists {

    private static final Set<String> LIST_TYPES = Set.of("List", "ArrayList", "java.util.List", "java.util.ArrayList");
    private static final Set<String> HARMLESS = Set.of("size", "isEmpty", "clear");

    private final String code;

    HistoryLists(String code) {
        this.code = code;
    }

    /** Si la llamada es {@code lista.add(x);} sobre una lista de estados que solo se llena y se recorre. */
    boolean isHarmlessAdd(MethodCallExpr call) {
        if (!call.getNameAsString().equals("add") || call.getArguments().size() != 1
                || !(call.getParentNode().orElse(null) instanceof ExpressionStmt) || call.getScope().isEmpty()) {
            return false;
        }
        Optional<String> field = fieldName(call.getScope().get());
        if (field.isEmpty()) {
            return false;
        }
        Optional<TypeDeclaration<?>> owner = call.findAncestor(TypeDeclaration.class).map(type -> (TypeDeclaration<?>) type);
        return owner.flatMap(type -> declaration(type, field.get()))
                .filter(variable -> qualifies(owner.get(), variable)).isPresent();
    }

    private static Optional<String> fieldName(Expression scope) {
        if (scope instanceof NameExpr name) {
            return Optional.of(name.getNameAsString());
        }
        if (scope instanceof FieldAccessExpr access && access.getScope().isThisExpr()) {
            return Optional.of(access.getNameAsString());
        }
        return Optional.empty();
    }

    private static Optional<VariableDeclarator> declaration(TypeDeclaration<?> type, String name) {
        return type.getFields().stream().filter(field -> !field.isStatic())
                .flatMap(field -> field.getVariables().stream())
                .filter(variable -> variable.getNameAsString().equals(name)).findFirst();
    }

    private boolean qualifies(TypeDeclaration<?> type, VariableDeclarator variable) {
        String name = variable.getNameAsString();
        boolean isPrivate = variable.getParentNode().filter(FieldDeclaration.class::isInstance)
                .map(field -> ((FieldDeclaration) field).isPrivate()).orElse(false);
        if (!isPrivate || !isListOfCode(variable.getType()) || !emptyOrFresh(variable)) {
            return false;
        }
        boolean shadowed = !type.findAll(Parameter.class, parameter -> parameter.getNameAsString().equals(name)).isEmpty()
                || type.findAll(VariableDeclarator.class, local -> local.getNameAsString().equals(name)
                        && local != variable).size() > 0;
        if (shadowed) {
            return false;
        }
        boolean foreign = !type.findAll(FieldAccessExpr.class, access -> access.getNameAsString().equals(name)
                && !access.getScope().isThisExpr()).isEmpty();
        if (foreign) {
            return false;
        }
        return type.findAll(Expression.class, expression -> isReference(expression, name)).stream()
                .allMatch(this::harmlessUse);
    }

    private static boolean isReference(Expression expression, String name) {
        return expression instanceof NameExpr found && found.getNameAsString().equals(name)
                || expression instanceof FieldAccessExpr access && access.getScope().isThisExpr()
                        && access.getNameAsString().equals(name);
    }

    /**
     * Un {@code add} como sentencia, {@code size}/{@code isEmpty}/{@code clear}, o el iterable de un {@code for} mejorado
     * cuya variable se declara con el tipo del código o con {@code var}: así {@link CodeUses} la sigue como el código. Con
     * {@code Object} (o una interfaz) el elemento se escapa a {@code equals} o {@code hashCode} sin que se vea (revisión
     * de los pasos 8 en adelante, D-120).
     */
    private boolean harmlessUse(Expression reference) {
        Node parent = reference.getParentNode().orElse(null);
        if (parent instanceof MethodCallExpr call && call.getScope().filter(scope -> scope == reference).isPresent()) {
            return call.getNameAsString().equals("add") && call.getArguments().size() == 1
                    && call.getParentNode().orElse(null) instanceof ExpressionStmt
                    || HARMLESS.contains(call.getNameAsString()) && call.getArguments().isEmpty();
        }
        return parent instanceof ForEachStmt loop && loop.getIterable() == reference
                && loop.findAncestor(CallableDeclaration.class).isPresent() && declaredAsTheCode(loop.getVariableDeclarator()
                        .getType());
    }

    private boolean declaredAsTheCode(Type type) {
        return type.isVarType() || type instanceof ClassOrInterfaceType element && element.getScope().isEmpty()
                && element.getNameAsString().equals(code) && element.getTypeArguments().isEmpty();
    }

    private boolean isListOfCode(Type type) {
        if (!(type instanceof ClassOrInterfaceType list) || !LIST_TYPES.contains(list.getNameWithScope())) {
            return false;
        }
        return list.getTypeArguments().filter(arguments -> arguments.size() == 1).map(arguments -> arguments.get(0))
                .filter(argument -> argument instanceof ClassOrInterfaceType element && element.getScope().isEmpty()
                        && element.getNameAsString().equals(code) && element.getTypeArguments().isEmpty())
                .isPresent();
    }

    private static boolean emptyOrFresh(VariableDeclarator variable) {
        return variable.getInitializer().map(initializer -> initializer instanceof ObjectCreationExpr creation
                && creation.getArguments().isEmpty() && creation.getAnonymousClassBody().isEmpty()
                && creation.getType().getNameAsString().equals("ArrayList")).orElse(true);
    }
}
