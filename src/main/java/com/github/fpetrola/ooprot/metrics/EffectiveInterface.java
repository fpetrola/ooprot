package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;

/**
 * La interfaz efectiva de una clase del dominio para {@code DATA_CLASS} (D-063): el dominio es un paquete,
 * así que todo miembro no privado es interfaz (E-045). Cuenta los datos que expone (campos de instancia no
 * privados, NOPA, y accesores no privados, NOAM, más los accesores implícitos de un record) y cuántos de
 * sus métodos son comportamiento: no son accesores ni devuelven solo constantes (E-046). El WOC de
 * {@code metrics} (D-036) no cambia: sigue mirando solo lo público.
 */
final class EffectiveInterface {

    private final List<String> exposedFields = new ArrayList<>();
    private final List<String> accessors = new ArrayList<>();
    private int functional;
    private int members;
    private int messages;

    EffectiveInterface(TypeDeclaration<?> type) {
        boolean isInterface = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
        if (isInterface) {
            return;
        }
        for (FieldDeclaration field : type.getFields()) {
            if (!field.isPrivate() && !field.isStatic()) {
                field.getVariables().forEach(variable -> exposedFields.add(variable.getNameAsString()));
            }
        }
        for (MethodDeclaration method : type.getMethods()) {
            if (method.isPrivate() || method.isStatic()) {
                continue;
            }
            members++;
            messages++;
            if (new Accessor(method).isAccessor()) {
                accessors.add(method.getNameAsString());
            } else if (usesSomething(method)) {
                functional++;
            }
        }
        if (type instanceof RecordDeclaration record) {
            record.getParameters().stream()
                    .filter(component -> record.getMethodsBySignature(component.getNameAsString()).isEmpty())
                    .forEach(component -> accessors.add(component.getNameAsString()));
        }
        members += exposedFields.size() + (type instanceof RecordDeclaration ? accessors.size() : 0);
    }

    /** Un método que no usa nada (solo devuelve literales) no es comportamiento (E-046). */
    private static boolean usesSomething(MethodDeclaration method) {
        return method.getBody().map(body -> body.findFirst(Node.class, node -> node instanceof NameExpr
                || node instanceof FieldAccessExpr || node instanceof MethodCallExpr || node instanceof ObjectCreationExpr
                || node instanceof MethodReferenceExpr || node instanceof LambdaExpr || node instanceof ThisExpr)
                .isPresent()).orElse(false);
    }

    /** Los mensajes de instancia no privados (la interfaz que ofrece, sin los campos expuestos). */
    int messages() {
        return messages;
    }

    int publicData() {
        return exposedFields.size() + accessors.size();
    }

    Ratio weight() {
        return Ratio.of(functional, members);
    }

    List<String> exposedFields() {
        return List.copyOf(exposedFields);
    }

    Map<String, Object> asEvidence() {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("woc", weight().asJson());
        evidence.put("publicData", publicData());
        evidence.put("accessors", List.copyOf(accessors));
        evidence.put("publicFields", List.copyOf(exposedFields));
        return evidence;
    }
}
