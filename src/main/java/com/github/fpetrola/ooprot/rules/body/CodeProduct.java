package com.github.fpetrola.ooprot.rules.body;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.YieldStmt;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.resolution.types.ResolvedReferenceType;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Para {@code TYPE_DISPATCH/CODE_FACTORY} (D-159, tramo 12d): lo que produce la rama de una prueba de discriminador.
 * Producir es {@code return new X(...)}, {@code yield new X(...)}, la flecha {@code -> new X(...)}, asignar
 * {@code new X(...)} a la local que el método devuelve, devolver una constante del tipo de un rol del dominio
 * ({@code Instructions.NOP}), una referencia a constructor o una lambda que construye ({@code X::new},
 * {@code () -> new X()}, E-177), o llamar a un privado de la misma clase cuyo único cuerpo es una de esas formas (un
 * nivel). El producto se identifica por la clase construida (o la constante) y lleva los supertipos del dominio que
 * cumple: dos productos distintos con un supertipo común son una fábrica de código.
 */
record CodeProduct(String identity, Set<String> domainSupertypes) {

    /** Lo que produce la rama de la prueba cuyo nodo de decisión es {@code decision}, si produce algo reconocible. */
    static Optional<CodeProduct> ofBranch(Node decision) {
        return branchResult(decision).flatMap(expression -> of(expression, true));
    }

    private static Optional<Expression> branchResult(Node decision) {
        if (decision instanceof SwitchEntry entry) {
            return firstResult(entry.getStatements());
        }
        Node parent = decision.getParentNode().orElse(null);
        if (parent instanceof ConditionalExpr conditional && conditional.getCondition() == decision) {
            return Optional.of(conditional.getThenExpr());
        }
        if (parent instanceof IfStmt branch && branch.getCondition() == decision) {
            Statement then = branch.getThenStmt();
            NodeList<Statement> statements = then instanceof BlockStmt block ? block.getStatements()
                    : new NodeList<>(then);
            return firstResult(statements).or(() -> assignedToReturned(statements, branch));
        }
        return Optional.empty();
    }

    private static Optional<Expression> firstResult(NodeList<Statement> statements) {
        for (Statement statement : statements) {
            if (statement instanceof ReturnStmt returned) {
                return returned.getExpression();
            }
            if (statement instanceof YieldStmt yielded) {
                return Optional.of(yielded.getExpression());
            }
            if (statement instanceof ExpressionStmt expression && statement.getParentNode()
                    .filter(SwitchEntry.class::isInstance).map(SwitchEntry.class::cast)
                    .filter(entry -> entry.getType() == SwitchEntry.Type.EXPRESSION).isPresent()) {
                return Optional.of(expression.getExpression());
            }
            if (statement instanceof BlockStmt block) {
                return firstResult(block.getStatements());
            }
        }
        return Optional.empty();
    }

    /** {@code elegida = new X();} en la rama, con {@code return elegida;} en el método. */
    private static Optional<Expression> assignedToReturned(NodeList<Statement> statements, IfStmt branch) {
        if (statements.size() != 1 || !(statements.getFirst().get() instanceof ExpressionStmt expression)
                || !(expression.getExpression() instanceof AssignExpr assign)
                || !(assign.getTarget() instanceof NameExpr target)) {
            return Optional.empty();
        }
        Optional<MethodDeclaration> method = branch.findAncestor(MethodDeclaration.class);
        boolean returned = method.isPresent() && method.get().findAll(ReturnStmt.class).stream()
                .anyMatch(found -> found.getExpression().filter(NameExpr.class::isInstance)
                        .map(name -> ((NameExpr) name).getNameAsString().equals(target.getNameAsString())).orElse(false));
        return returned ? Optional.of(assign.getValue()) : Optional.empty();
    }

    /** Lo que produce un elemento de una tabla ({@code new X()}, {@code X::new}, una constante del rol), sin inlining. */
    static Optional<CodeProduct> ofElement(Expression expression) {
        return of(expression, false);
    }

    private static Optional<CodeProduct> of(Expression expression, boolean inline) {
        Expression value = Discriminator.unwrapped(expression);
        try {
            if (value instanceof ObjectCreationExpr creation) {
                return created(creation.getType().resolve().asReferenceType());
            }
            if (value instanceof MethodReferenceExpr reference && reference.getIdentifier().equals("new")
                    && reference.getScope() instanceof TypeExpr type) {
                return created(type.getType().resolve().asReferenceType());
            }
            if (value instanceof LambdaExpr lambda) {
                return lambda.getExpressionBody().or(() -> onlyReturn(lambda.getBody()))
                        .flatMap(body -> of(body, false));
            }
            if (value instanceof NameExpr || value instanceof FieldAccessExpr) {
                return constant(value);
            }
            if (inline && value instanceof MethodCallExpr call && call.getArguments().isEmpty()
                    && call.getScope().filter(scope -> !scope.isThisExpr()).isEmpty()) {
                return privateBody(call).flatMap(body -> of(body, false));
            }
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private static Optional<Expression> onlyReturn(Statement body) {
        return body instanceof BlockStmt block && block.getStatements().size() == 1
                && block.getStatement(0) instanceof ReturnStmt returned ? returned.getExpression() : Optional.empty();
    }

    private static Optional<Expression> privateBody(MethodCallExpr call) {
        Optional<TypeDeclaration<?>> owner = call.findAncestor(TypeDeclaration.class).map(found -> (TypeDeclaration<?>) found);
        return owner.flatMap(type -> type.getMethodsByName(call.getNameAsString()).stream()
                .filter(method -> method.isPrivate() && method.getParameters().isEmpty()).findFirst())
                .flatMap(MethodDeclaration::getBody).flatMap(CodeProduct::onlyReturn);
    }

    private static Optional<CodeProduct> created(ResolvedReferenceType type) {
        Set<String> supertypes = new LinkedHashSet<>();
        for (ResolvedReferenceType ancestor : type.getAllAncestors()) {
            if (isDomain(ancestor)) {
                supertypes.add(ancestor.getQualifiedName());
            }
        }
        return Optional.of(new CodeProduct(type.getQualifiedName(), supertypes));
    }

    /** Una constante {@code static} cuyo tipo es un rol del dominio (una interfaz), o un subtipo de uno. */
    private static Optional<CodeProduct> constant(Expression value) {
        ResolvedValueDeclaration declaration = value instanceof NameExpr name ? name.resolve()
                : ((FieldAccessExpr) value).resolve();
        if (!declaration.isField() || !declaration.asField().isStatic()) {
            return Optional.empty();
        }
        ResolvedType type = declaration.getType();
        if (!type.isReferenceType() || !isDomain(type.asReferenceType())) {
            return Optional.empty();
        }
        Set<String> supertypes = new LinkedHashSet<>();
        ResolvedReferenceTypeDeclaration declared = type.asReferenceType().getTypeDeclaration().orElseThrow();
        if (declared.isInterface()) {
            supertypes.add(type.asReferenceType().getQualifiedName());
        }
        type.asReferenceType().getAllAncestors().stream().filter(CodeProduct::isDomain)
                .forEach(ancestor -> supertypes.add(ancestor.getQualifiedName()));
        String owner = declaration.asField().declaringType().getName();
        return Optional.of(new CodeProduct(owner + "." + declaration.getName(), supertypes));
    }

    private static boolean isDomain(ResolvedReferenceType type) {
        return type.getTypeDeclaration().flatMap(declaration -> declaration.toAst()).isPresent();
    }
}
