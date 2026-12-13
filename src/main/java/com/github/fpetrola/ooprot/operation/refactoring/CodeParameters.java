package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.type.Type;

/**
 * Qué métodos y constructores del dominio reciben el código de tipo, por nombre y aridad (revisión de los pasos 1 a 7).
 * Sirve para los cuerpos ya especializados, que son copias sin unidad de compilación y no se pueden resolver: pasar un
 * caso como argumento vale si todas las declaraciones del dominio con ese nombre y esa aridad (menos las del código de
 * tipo y las de los records) tienen el código en esa posición, sin varargs, y hay al menos una. Un método del JDK no
 * está en el dominio: no vale (falla cerrado).
 */
final class CodeParameters {

    private final Map<String, List<NodeList<Parameter>>> declarations = new HashMap<>();
    private final Set<String> declaredBy = new HashSet<>();
    private final String codeName;

    CodeParameters(DomainSnapshot snapshot, ClassName code) {
        this.codeName = code.toString();
        for (ClassName name : snapshot.classNames()) {
            if (name.equals(code)) {
                continue;
            }
            snapshot.inspect(name, declared -> declared).ifPresent(type -> {
                if (type instanceof RecordDeclaration) {
                    return;
                }
                type.findAll(MethodDeclaration.class).forEach(method -> {
                    add(method.getNameAsString(), method);
                    declaredBy.add(name + "#" + method.getNameAsString() + "/" + method.getParameters().size());
                });
                type.findAll(ConstructorDeclaration.class).forEach(constructor -> add("new " + constructor.getNameAsString(),
                        constructor));
            });
        }
    }

    private void add(String name, CallableDeclaration<?> callable) {
        declarations.computeIfAbsent(name + "/" + callable.getParameters().size(), key -> new ArrayList<>())
                .add(callable.getParameters());
    }

    /**
     * La revisión para un cuerpo especializado del método dado (cierra el límite de D-112, D-115): además de
     * {@link #accepts}, el receptor del envío tiene que ser una variable, un parámetro o un campo del dueño cuyo tipo
     * declarado es una clase del dominio que declara ella misma un método con ese nombre y esa aridad. Un envío sin
     * receptor vale como antes; un receptor encadenado, de un tipo del JDK o que no se encuentra no vale (falla cerrado).
     * Así {@code lista.contains(estado)} sobre una {@code List} no pasa aunque una clase del dominio tenga un
     * {@code contains(Estado)}.
     */
    BiPredicate<Node, Integer> in(MethodDeclaration method, Map<String, Type> ownerFields, Set<String> domainClasses,
            BlockStmt body) {
        return (node, index) -> accepts(node, index) && (!(node instanceof MethodCallExpr call)
                || call.getScope().isEmpty() || receiverClass(call.getScope().get(), method, ownerFields, body)
                        .filter(domainClasses::contains)
                        .filter(type -> declaredBy.contains(type + "#" + call.getNameAsString() + "/"
                                + call.getArguments().size()))
                        .isPresent());
    }

    /** El nombre simple del tipo declarado del receptor, si es un nombre que se encuentra. */
    private static Optional<String> receiverClass(Expression scope, MethodDeclaration method, Map<String, Type> ownerFields,
            BlockStmt body) {
        String name;
        boolean onlyField;
        if (scope instanceof NameExpr variable) {
            name = variable.getNameAsString();
            onlyField = false;
        } else if (scope instanceof FieldAccessExpr access && access.getScope().isThisExpr()) {
            name = access.getNameAsString();
            onlyField = true;
        } else {
            return Optional.empty();
        }
        List<Type> declared = new ArrayList<>();
        if (!onlyField) {
            method.getParameters().stream().filter(parameter -> parameter.getNameAsString().equals(name))
                    .forEach(parameter -> declared.add(parameter.getType()));
            body.findAll(com.github.javaparser.ast.body.VariableDeclarator.class,
                    variable -> variable.getNameAsString().equals(name)).forEach(variable -> declared.add(variable.getType()));
            body.findAll(Parameter.class, parameter -> parameter.getNameAsString().equals(name))
                    .forEach(parameter -> declared.add(parameter.getType()));
        }
        if (declared.isEmpty() && ownerFields.containsKey(name)) {
            declared.add(ownerFields.get(name));
        }
        if (declared.size() != 1 || !declared.getFirst().isClassOrInterfaceType()
                || declared.getFirst().asClassOrInterfaceType().getScope().isPresent()) {
            return Optional.empty();
        }
        return Optional.of(declared.getFirst().asClassOrInterfaceType().getNameAsString());
    }

    /** Si la llamada o la construcción recibe el código en esa posición. */
    boolean accepts(Node node, int index) {
        String key = switch (node) {
            case MethodCallExpr call -> call.getNameAsString() + "/" + call.getArguments().size();
            case ObjectCreationExpr creation -> "new " + creation.getType().getNameAsString() + "/" + creation.getArguments().size();
            default -> null;
        };
        List<NodeList<Parameter>> found = key == null ? List.of() : declarations.getOrDefault(key, List.of());
        return !found.isEmpty() && found.stream().allMatch(parameters -> index < parameters.size()
                && !parameters.get(index).isVarArgs() && parameters.get(index).getType().isClassOrInterfaceType()
                && parameters.get(index).getType().asClassOrInterfaceType().getNameAsString().equals(codeName)
                && parameters.get(index).getType().asClassOrInterfaceType().getTypeArguments().isEmpty());
    }
}
