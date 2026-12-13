package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;

/**
 * Qué métodos y constructores del dominio reciben el código de tipo, por nombre y aridad (revisión de los pasos 1 a 7).
 * Sirve para los cuerpos ya especializados, que son copias sin unidad de compilación y no se pueden resolver: pasar un
 * caso como argumento vale si todas las declaraciones del dominio con ese nombre y esa aridad (menos las del código de
 * tipo y las de los records) tienen el código en esa posición, sin varargs, y hay al menos una. Un método del JDK no
 * está en el dominio: no vale (falla cerrado).
 */
final class CodeParameters {

    private final Map<String, List<NodeList<Parameter>>> declarations = new HashMap<>();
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
                type.findAll(MethodDeclaration.class).forEach(method -> add(method.getNameAsString(), method));
                type.findAll(ConstructorDeclaration.class).forEach(constructor -> add("new " + constructor.getNameAsString(),
                        constructor));
            });
        }
    }

    private void add(String name, CallableDeclaration<?> callable) {
        declarations.computeIfAbsent(name + "/" + callable.getParameters().size(), key -> new ArrayList<>())
                .add(callable.getParameters());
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
