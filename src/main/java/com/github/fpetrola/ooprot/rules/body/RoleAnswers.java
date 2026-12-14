package com.github.fpetrola.ooprot.rules.body;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.metrics.StaticType;
import com.github.fpetrola.ooprot.parser.SnapshotTypeSolver;
import com.github.fpetrola.ooprot.rules.structure.TypeLabel;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Para {@code TYPE_DISPATCH} (tramo 8a): cómo contestan los implementadores de un rol del dominio el mensaje que se le
 * envía a un objeto del tipo del rol. Hace falta que el receptor tenga por tipo estático una interfaz del dominio con dos
 * o más implementadores (los ve por las unidades de la foto, D-134) y que cada uno conteste el mensaje con una constante
 * sin usar los parámetros ({@link TypeLabel#answerOf}, con el plegado de {@code ConstantAnswer}). {@link #foldable()}
 * dice si {@code replaceConditionalWithPolymorphism} puede plegar las respuestas: cada cuerpo es exactamente
 * {@code return literal;} y los argumentos se pueden dejar de evaluar (el mismo criterio que {@code ImplementorCases}).
 * Si el solver no resuelve el receptor, no decide (como {@code EQUALS_NEW_OBJECT}, D-119).
 */
record RoleAnswers(String role, String selector, boolean returnsBoolean, Map<String, String> answers,
        boolean foldable) {

    private static final Set<String> NOT_LABELS = Set.of("boolean", "Boolean", "java.lang.Boolean", "void");

    /** Las respuestas de los implementadores al envío, o vacío si no es un mensaje de un rol que todos contestan constante. */
    static Optional<RoleAnswers> of(MethodCallExpr call) {
        return of(call.getScope().flatMap(RoleAnswers::roleOf), call.getNameAsString(), call.getArguments(), call);
    }

    /**
     * Lo mismo para una referencia a un mensaje de un rol sin receptor ligado ({@code MedioDePago::esTarjeta}, E-157):
     * el mensaje no recibe nada.
     */
    static Optional<RoleAnswers> of(MethodReferenceExpr reference) {
        if (!(reference.getScope() instanceof TypeExpr written)) {
            return Optional.empty();
        }
        Optional<ClassOrInterfaceDeclaration> role;
        try {
            role = interfaceOf(written.getType().resolve());
        } catch (RuntimeException e) {
            role = Optional.empty();
        }
        return of(role, reference.getIdentifier(), new NodeList<>(), reference);
    }

    private static Optional<RoleAnswers> of(Optional<ClassOrInterfaceDeclaration> role, String selector,
            List<Expression> arguments, Node anywhere) {
        if (role.isEmpty()) {
            return Optional.empty();
        }
        List<MethodDeclaration> messages = role.get().getMethodsByName(selector).stream()
                .filter(method -> !method.isStatic() && !method.isDefault()
                        && method.getParameters().size() == arguments.size()).toList();
        if (messages.size() != 1) {
            return Optional.empty();
        }
        MethodDeclaration message = messages.getFirst();
        List<TypeDeclaration<?>> implementors = implementorsOf(role.get().getNameAsString(), anywhere);
        if (implementors.size() < 2) {
            return Optional.empty();
        }
        Map<String, String> answers = new LinkedHashMap<>();
        boolean foldable = arguments.stream().allMatch(RoleAnswers::withoutEffects);
        for (TypeDeclaration<?> implementor : implementors) {
            Optional<String> answer = TypeLabel.answerOf(implementor, message);
            if (answer.isEmpty()) {
                return Optional.empty();
            }
            answers.put(implementor.getNameAsString(), answer.get());
            foldable = foldable && literalAnswer(implementor, message);
        }
        return Optional.of(new RoleAnswers(role.get().getNameAsString(), selector,
                NOT_LABELS.contains(message.getType().asString()), answers, foldable));
    }

    /** Una bandera: el mensaje es booleano y los implementadores no contestan todos lo mismo. */
    boolean isFlag() {
        return returnsBoolean && new LinkedHashSet<>(answers.values()).size() > 1;
    }

    /** Una etiqueta: el mensaje no es booleano y cada implementador contesta una constante distinta (como {@code TYPE_LABEL}). */
    boolean isLabel() {
        return !returnsBoolean && new LinkedHashSet<>(answers.values()).size() == answers.size();
    }

    private static Optional<ClassOrInterfaceDeclaration> roleOf(Expression receiver) {
        try {
            return interfaceOf(new StaticType(receiver).resolve());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Optional<ClassOrInterfaceDeclaration> interfaceOf(ResolvedType type) {
        if (!type.isReferenceType()) {
            return Optional.empty();
        }
        return type.asReferenceType().getTypeDeclaration().flatMap(declaration -> declaration.toAst())
                .filter(ClassOrInterfaceDeclaration.class::isInstance).map(ClassOrInterfaceDeclaration.class::cast)
                .filter(ClassOrInterfaceDeclaration::isInterface);
    }

    /** Las clases del dominio (no interfaces) que declaran implementar el rol. */
    static List<TypeDeclaration<?>> implementorsOf(String role, Node anywhere) {
        List<TypeDeclaration<?>> implementors = new ArrayList<>();
        for (CompilationUnit unit : SnapshotTypeSolver.domainOf(anywhere)) {
            unit.walk(TypeDeclaration.class, declared -> {
                boolean isInterface = declared instanceof ClassOrInterfaceDeclaration declaration
                        && declaration.isInterface();
                if (!isInterface && declared instanceof NodeWithImplements<?> implementing && implementing
                        .getImplementedTypes().stream().anyMatch(found -> found.getNameAsString().equals(role))) {
                    implementors.add(declared);
                }
            });
        }
        return implementors;
    }

    private static boolean literalAnswer(TypeDeclaration<?> implementor, MethodDeclaration message) {
        List<MethodDeclaration> methods = implementor.getMethodsByName(message.getNameAsString()).stream()
                .filter(method -> !method.isStatic() && method.getParameters().size() == message.getParameters().size())
                .toList();
        if (methods.size() != 1 || methods.getFirst().getBody().isEmpty()) {
            return false;
        }
        BlockStmt body = methods.getFirst().getBody().get();
        if (body.getStatements().size() != 1 || !(body.getStatement(0) instanceof ReturnStmt returned)
                || returned.getExpression().isEmpty()) {
            return false;
        }
        Expression value = returned.getExpression().get();
        while (value instanceof EnclosedExpr enclosed) {
            value = enclosed.getInner();
        }
        return value instanceof BooleanLiteralExpr || value instanceof IntegerLiteralExpr
                || value instanceof CharLiteralExpr || value instanceof StringLiteralExpr;
    }

    private static boolean withoutEffects(Expression argument) {
        return argument instanceof LiteralExpr || argument instanceof NameExpr
                || argument instanceof FieldAccessExpr access && access.getScope().isThisExpr();
    }
}
