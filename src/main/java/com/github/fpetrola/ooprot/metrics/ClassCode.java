package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Todo el código de un archivo del dominio, atribuido a su tipo principal (D-036): los métodos del
 * tipo (los únicos que entran en TCC y WOC), sus constructores, sus bloques de inicialización (como un
 * constructor) y las decisiones de los inicializadores de campos (E-039), y el código de los tipos
 * anidados y de los cuerpos de las constantes de un enum, cuyos métodos se listan con el nombre del tipo
 * anidado adelante ({@code Interna.metodo/0}) (E-038).
 */
final class ClassCode {

    private final TypeDeclaration<?> type;
    private final MeasuredClass measured;

    ClassCode(TypeDeclaration<?> type, MeasuredClass measured) {
        this.type = type;
        this.measured = measured;
    }

    ClassMetrics metrics() {
        Map<MethodDeclaration, DataAccesses> accessesByMethod = new LinkedHashMap<>();
        List<MethodMetrics> methods = new ArrayList<>();
        CodeTotals totals = new CodeTotals();
        type.getMethods().forEach(method -> accessesByMethod.put(method, accessesOf(method)));
        OwnCallClosure closure = new OwnCallClosure(accessesByMethod);
        accessesByMethod.forEach((method, accesses) -> methods.add(totals.addMethod(new MemberName("", type, method),
                cyclomaticComplexityOf(method), accesses, closure.reachedFrom(method))));
        addSupportingCodeOf(type, totals);
        nestedMembersOf(type, "").forEach(nested -> nested.addTo(methods, totals));
        return totals.metricsWith(new TightClassCohesion(type, accessesByMethod).ratio(), new WeightOfClass(type).ratio(),
                methods, new EffectiveInterface(type));
    }

    /** Constructores, bloques de inicialización e inicializadores de campos de un tipo. */
    private void addSupportingCodeOf(TypeDeclaration<?> declaration, CodeTotals totals) {
        for (BodyDeclaration<?> member : declaration.getMembers()) {
            if (member instanceof ConstructorDeclaration constructor) {
                totals.addOperation(new CyclomaticComplexity(constructor.getBody()).value(),
                        DataAccesses.in(constructor.getBody(), measured));
            } else if (member instanceof CompactConstructorDeclaration compact) {
                totals.addOperation(new CyclomaticComplexity(compact.getBody()).value(),
                        DataAccesses.in(compact.getBody(), measured));
            } else if (member instanceof InitializerDeclaration initializer) {
                totals.addOperation(new CyclomaticComplexity(initializer.getBody()).value(),
                        DataAccesses.in(initializer.getBody(), measured));
            } else if (member instanceof FieldDeclaration field) {
                field.getVariables().forEach(variable -> variable.getInitializer().ifPresent(initial ->
                        totals.addOperation(new CyclomaticComplexity(initial).decisions(), DataAccesses.in(initial, measured))));
            }
        }
    }

    private List<NestedCode> nestedMembersOf(TypeDeclaration<?> declaration, String prefix) {
        List<NestedCode> nested = new ArrayList<>();
        declaration.getMembers().stream().filter(TypeDeclaration.class::isInstance)
                .map(member -> (TypeDeclaration<?>) member)
                .forEach(inner -> nested.add(new NestedCode(inner, prefix + inner.getNameAsString() + ".")));
        if (declaration instanceof EnumDeclaration enumeration) {
            for (EnumConstantDeclaration constant : enumeration.getEntries()) {
                nested.add(new NestedCode(constant, prefix + constant.getNameAsString() + "."));
            }
        }
        return nested;
    }

    private DataAccesses accessesOf(MethodDeclaration method) {
        return method.getBody().map(body -> DataAccesses.in(body, measured)).orElseGet(() -> DataAccesses.none(measured));
    }

    private static int cyclomaticComplexityOf(MethodDeclaration method) {
        return method.getBody().map(body -> new CyclomaticComplexity(body).value()).orElse(0);
    }

    /** Un tipo anidado o el cuerpo de una constante de enum: su código cuenta en la clase principal. */
    private final class NestedCode {

        private final Node declaration;
        private final String prefix;

        NestedCode(Node declaration, String prefix) {
            this.declaration = declaration;
            this.prefix = prefix;
        }

        void addTo(List<MethodMetrics> methods, CodeTotals totals) {
            if (declaration instanceof TypeDeclaration<?> nestedType) {
                nestedType.getMethods().forEach(method -> {
                    DataAccesses accesses = accessesOf(method);
                    methods.add(totals.addMethod(new MemberName(prefix, nestedType, method), cyclomaticComplexityOf(method),
                            accesses, List.of(accesses)));
                });
                addSupportingCodeOf(nestedType, totals);
                nestedMembersOf(nestedType, prefix).forEach(inner -> inner.addTo(methods, totals));
            } else if (declaration instanceof EnumConstantDeclaration constant) {
                constant.getClassBody().forEach(member -> {
                    if (member instanceof MethodDeclaration method) {
                        DataAccesses accesses = accessesOf(method);
                        methods.add(totals.addMethod(new MemberName(prefix, constant, method),
                                cyclomaticComplexityOf(method), accesses, List.of(accesses)));
                    }
                });
            }
        }
    }
}
