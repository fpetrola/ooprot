package com.github.fpetrola.ooprot.metrics;

import java.util.List;
import java.util.stream.Collectors;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;

/**
 * Cómo se nombra un método en {@code methods[]} (D-036): {@code selector/aridad}; si otra sobrecarga
 * del mismo tipo tiene la misma aridad, se agregan los tipos de los parámetros tal como se escriben
 * ({@code medir/1(int)}). Un método de un tipo anidado lleva su nombre adelante ({@code Interna.medir/1}).
 */
final class MemberName {

    private final String prefix;
    private final Node owner;
    private final MethodDeclaration method;

    MemberName(String prefix, Node owner, MethodDeclaration method) {
        this.prefix = prefix;
        this.owner = owner;
        this.method = method;
    }

    /** El selector del método, sin aridad ni prefijo. */
    String selector() {
        return method.getNameAsString();
    }

    @Override
    public String toString() {
        String member = prefix + method.getNameAsString() + "/" + method.getParameters().size();
        long sameArity = siblings().stream()
                .filter(other -> other.getNameAsString().equals(method.getNameAsString()))
                .filter(other -> other.getParameters().size() == method.getParameters().size())
                .count();
        if (sameArity < 2) {
            return member;
        }
        return member + method.getParameters().stream().map(MemberName::writtenType).collect(Collectors.joining(",", "(", ")"));
    }

    private List<MethodDeclaration> siblings() {
        return owner.getChildNodes().stream().filter(MethodDeclaration.class::isInstance)
                .map(MethodDeclaration.class::cast).toList();
    }

    private static String writtenType(Parameter parameter) {
        return parameter.getTypeAsString() + (parameter.isVarArgs() ? "..." : "");
    }
}
