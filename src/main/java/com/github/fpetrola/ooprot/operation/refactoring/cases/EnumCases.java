package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;

/**
 * Los casos de un enum del dominio (forma B de 9b.3, Fase 9b paso 10, D-116): cada constante es un caso, con su
 * posición como código interno de la especialización (nunca se escribe). Solo entra la forma sin datos: constantes sin
 * argumentos y sin cuerpo propio, sin campos de instancia, sin constructores y sin {@code implements}. Lo demás es
 * {@code UNSUPPORTED_CODE_FORM}: con datos por constante el caso tiene estado (no es un código), un cuerpo por constante
 * ya es polimorfismo a mano, y un {@code implements} dejaría al rol nuevo con dos contratos.
 */
public final class EnumCases {

    private final List<String> constants;

    private EnumCases(List<String> constants) {
        this.constants = List.copyOf(constants);
    }

    /** Los casos del enum, o el motivo por el que no entra en la forma B. */
    public static EnumCases of(EnumDeclaration declared) {
        Optional<String> why = whyNot(declared);
        if (why.isPresent()) {
            throw new IllegalArgumentException(why.get());
        }
        return new EnumCases(declared.getEntries().stream().map(EnumConstantDeclaration::getNameAsString).toList());
    }

    /** Por qué el enum no entra en la forma B, o vacío si entra. */
    public static Optional<String> whyNot(EnumDeclaration declared) {
        if (declared.getEntries().size() < 2) {
            return Optional.of("tiene menos de dos constantes");
        }
        List<String> problems = new ArrayList<>();
        for (EnumConstantDeclaration constant : declared.getEntries()) {
            if (!constant.getArguments().isEmpty()) {
                problems.add("la constante " + constant.getNameAsString() + " tiene argumentos de constructor");
            }
            if (!constant.getClassBody().isEmpty()) {
                problems.add("la constante " + constant.getNameAsString() + " tiene un cuerpo propio");
            }
        }
        for (BodyDeclaration<?> member : declared.getMembers()) {
            if (member instanceof FieldDeclaration field && !field.isStatic()) {
                problems.add("tiene campos de instancia (" + field.getVariables().get(0).getNameAsString() + ")");
            } else if (member instanceof ConstructorDeclaration) {
                problems.add("declara un constructor");
            }
        }
        if (!declared.getImplementedTypes().isEmpty()) {
            problems.add("implementa " + declared.getImplementedTypes());
        }
        return problems.isEmpty() ? Optional.empty() : Optional.of(String.join("; ", problems));
    }

    /** Las constantes, en el orden en que se declaran. */
    public List<String> constants() {
        return constants;
    }

    /** El código interno de cada constante para la especialización: su posición. */
    public Map<String, Long> codes() {
        Map<String, Long> codes = new LinkedHashMap<>();
        for (int i = 0; i < constants.size(); i++) {
            codes.put(constants.get(i), (long) i);
        }
        return codes;
    }
}
