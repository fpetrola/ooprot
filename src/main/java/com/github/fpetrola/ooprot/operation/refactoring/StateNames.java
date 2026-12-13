package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.fpetrola.ooprot.rules.naming.Naming;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;

/**
 * Los nombres de los implementadores de {@code replaceTypeCodeWithState} (9b.3): se derivan de la constante
 * ({@code EN_CAMINO} da {@code EnCamino}), sin sufijos ni prefijos ({@code Impl} está en el léxico de {@code NAMING};
 * {@code EstadoEntregado} repite el rol), y no se desambigua en silencio. Antes de transformar se verifica cada nombre:
 * identificador válido, sin choque con una clase del dominio (salvo el propio código de tipo, que se borra), con el rol,
 * entre sí, ni con {@code java.lang} ({@code ERROR} daría {@code Error}); y se pasa por el léxico de {@code NAMING}. Los
 * problemas van juntos, cada uno con {@code {constant, derived, problem}}; {@code states[].name} los resuelve.
 */
final class StateNames {

    private static final Set<String> NAME_SUBCODES = Set.of("FORBIDDEN_SUFFIX", "FORBIDDEN_PREFIX", "FORBIDDEN_WORD",
            "MIXED_SCRIPT", "INTERFACE_PREFIX");

    private final Map<String, String> names;

    /**
     * @param constants las constantes del código de tipo, en orden
     * @param requested los nombres pedidos en {@code states[].name}, por constante
     */
    StateNames(List<String> constants, Map<String, String> requested) {
        Map<String, String> chosen = new LinkedHashMap<>();
        constants.forEach(constant -> chosen.put(constant, requested.getOrDefault(constant, derive(constant))));
        this.names = Collections.unmodifiableMap(chosen);
    }

    /** {@code EN_CAMINO} da {@code EnCamino}: cada palabra entre guiones bajos, con mayúscula inicial. */
    static String derive(String constant) {
        StringBuilder name = new StringBuilder();
        for (String word : constant.split("_")) {
            if (!word.isEmpty()) {
                name.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return name.toString();
    }

    /** El nombre del implementador de cada constante, en el orden de las constantes. */
    Map<String, String> names() {
        return names;
    }

    String of(String constant) {
        return names.get(constant);
    }

    /**
     * Los problemas de los nombres, en el orden de las constantes.
     *
     * @param domainClasses los nombres simples de las clases del dominio
     * @param typeCode      el código de tipo, que se borra (un caso puede llamarse como él)
     * @param role          el rol de estado
     */
    List<Map<String, Object>> problems(Set<String> domainClasses, String typeCode, String role, RuleSettings settings) {
        List<Map<String, Object>> problems = new ArrayList<>();
        Naming naming = new Naming(settings);
        names.forEach((constant, name) -> {
            String problem = problemOf(constant, name, domainClasses, typeCode, role, naming);
            if (problem != null) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("constant", constant);
                item.put("derived", name);
                item.put("problem", problem);
                problems.add(Collections.unmodifiableMap(item));
            }
        });
        return problems;
    }

    private String problemOf(String constant, String name, Set<String> domainClasses, String typeCode, String role,
            Naming naming) {
        try {
            new ClassName(name);
        } catch (IllegalArgumentException e) {
            return "no es un nombre de clase válido";
        }
        if (name.equals(role)) {
            return "es el nombre del rol de estado";
        }
        if (domainClasses.contains(name) && !name.equals(typeCode)) {
            return "ya es el nombre de una clase del dominio";
        }
        List<String> same = names.entrySet().stream().filter(entry -> !entry.getKey().equals(constant)
                && entry.getValue().equals(name)).map(Map.Entry::getKey).toList();
        if (!same.isEmpty()) {
            return "también es el nombre de " + String.join(", ", same);
        }
        if (inJavaLang(name)) {
            return "taparía java.lang." + name;
        }
        return lexiconProblem(name, naming);
    }

    private static boolean inJavaLang(String name) {
        try {
            Class.forName("java.lang." + name, false, ClassLoader.getPlatformClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Lo que dice {@code NAMING} del nombre (afijos del léxico, escrituras mezcladas), o {@code null}. */
    private static String lexiconProblem(String name, Naming naming) {
        CompilationUnit unit = new CompilationUnit();
        ClassOrInterfaceDeclaration draft = unit.addClass(name);
        for (Violation violation : naming.check(new InspectedType(draft))) {
            String found = violation.<String>describeOn((rule, subcode, member, evidence, reason, refactoring, target,
                    hint) -> NAME_SUBCODES.contains(subcode) ? subcode + ": " + reason : null);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
