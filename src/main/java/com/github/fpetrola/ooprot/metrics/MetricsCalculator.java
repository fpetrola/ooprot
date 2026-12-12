package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.stmt.BlockStmt;

/**
 * Calcula las métricas de Lanza y Marinescu de un tipo del dominio sobre su AST con símbolos
 * resueltos. Las definiciones exactas (qué cuenta y qué no) están en DECISIONS D-036. Si un símbolo
 * que hace falta no resuelve, falla cerrado con {@code UNRESOLVED_TYPE}.
 */
public final class MetricsCalculator {

    public ClassMetrics measure(TypeDeclaration<?> type) {
        MeasuredClass measured = new MeasuredClass(type);
        Map<MethodDeclaration, DataAccesses> accessesByMethod = new LinkedHashMap<>();
        List<MethodMetrics> methods = new ArrayList<>();
        int wmc = 0;
        Set<ForeignDataAccess> classForeignData = new TreeSet<>();
        for (MethodDeclaration method : type.getMethods()) {
            DataAccesses accesses = method.getBody().map(body -> DataAccesses.in(body, measured))
                    .orElseGet(() -> DataAccesses.none(measured));
            int cyclo = method.getBody().map(body -> new CyclomaticComplexity(body).value()).orElse(0);
            accessesByMethod.put(method, accesses);
            methods.add(new MethodMetrics(memberName(type, method), cyclo,
                    accesses.foreignData(), accesses.localDataCount()));
            wmc += cyclo;
            classForeignData.addAll(accesses.foreignData());
        }
        for (BlockStmt body : constructorBodies(type)) {
            wmc += new CyclomaticComplexity(body).value();
            classForeignData.addAll(DataAccesses.in(body, measured).foreignData());
        }
        return new ClassMetrics(tcc(type, accessesByMethod), woc(type), wmc, classForeignData.size(), methods);
    }

    /**
     * TCC: pares de métodos visibles (no privados, no estáticos, con cuerpo) que comparten al menos un
     * atributo declarado en la clase, sobre el total de pares. Un método usa los atributos que toca
     * directamente y los de los métodos propios que invoca, transitivamente.
     */
    private static Ratio tcc(TypeDeclaration<?> type, Map<MethodDeclaration, DataAccesses> accessesByMethod) {
        List<Set<String>> visible = type.getMethods().stream()
                .filter(method -> !method.isPrivate() && !method.isStatic() && method.getBody().isPresent())
                .map(method -> attributesReachedFrom(method, accessesByMethod))
                .toList();
        int pairs = visible.size() * (visible.size() - 1) / 2;
        int connected = 0;
        for (int i = 0; i < visible.size(); i++) {
            for (int j = i + 1; j < visible.size(); j++) {
                Set<String> shared = new HashSet<>(visible.get(i));
                shared.retainAll(visible.get(j));
                connected += shared.isEmpty() ? 0 : 1;
            }
        }
        return Ratio.of(connected, pairs);
    }

    private static Set<String> attributesReachedFrom(MethodDeclaration start,
            Map<MethodDeclaration, DataAccesses> accessesByMethod) {
        Set<String> attributes = new HashSet<>();
        Set<MethodDeclaration> visited = new HashSet<>();
        Deque<MethodDeclaration> pending = new ArrayDeque<>(List.of(start));
        while (!pending.isEmpty()) {
            MethodDeclaration method = pending.pop();
            DataAccesses accesses = accessesByMethod.get(method);
            if (visited.add(method) && accesses != null) {
                attributes.addAll(accesses.declaredAttributes());
                pending.addAll(accesses.ownCalls());
            }
        }
        return attributes;
    }

    /**
     * WOC: métodos públicos que no son accesores sobre miembros públicos (métodos públicos más
     * campos públicos que no son constantes {@code static final}). En una interfaz, todo método no
     * privado es público y sus campos son constantes.
     */
    private static Ratio woc(TypeDeclaration<?> type) {
        boolean isInterface = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
        List<MethodDeclaration> publicMethods = type.getMethods().stream()
                .filter(method -> method.isPublic() || isInterface && !method.isPrivate())
                .toList();
        long publicFields = isInterface ? 0 : type.getFields().stream()
                .filter(FieldDeclaration::isPublic)
                .filter(field -> !(field.isStatic() && field.isFinal()))
                .mapToLong(field -> field.getVariables().size())
                .sum();
        int functional = (int) publicMethods.stream().filter(method -> !new Accessor(method).isAccessor()).count();
        return Ratio.of(functional, publicMethods.size() + (int) publicFields + implicitAccessors(type));
    }

    /** Los accesores implícitos de un record (públicos, no funcionales): un componente sin método explícito que lo lea. */
    private static int implicitAccessors(TypeDeclaration<?> type) {
        if (!(type instanceof RecordDeclaration record)) {
            return 0;
        }
        return (int) record.getParameters().stream()
                .filter(component -> record.getMethodsBySignature(component.getNameAsString()).isEmpty())
                .count();
    }

    /**
     * {@code selector/aridad}; si otra sobrecarga tiene la misma aridad, se agregan los tipos de los
     * parámetros tal como se escriben: {@code medir/1(int)}.
     */
    private static String memberName(TypeDeclaration<?> type, MethodDeclaration method) {
        String member = method.getNameAsString() + "/" + method.getParameters().size();
        long sameArity = type.getMethodsByName(method.getNameAsString()).stream()
                .filter(other -> other.getParameters().size() == method.getParameters().size())
                .count();
        if (sameArity < 2) {
            return member;
        }
        return member + method.getParameters().stream()
                .map(parameter -> parameter.getTypeAsString() + (parameter.isVarArgs() ? "..." : ""))
                .collect(Collectors.joining(",", "(", ")"));
    }

    private static List<BlockStmt> constructorBodies(TypeDeclaration<?> type) {
        List<BlockStmt> bodies = new ArrayList<>();
        type.getConstructors().stream().map(ConstructorDeclaration::getBody).forEach(bodies::add);
        type.getMembers().stream().filter(CompactConstructorDeclaration.class::isInstance)
                .map(member -> ((CompactConstructorDeclaration) member).getBody()).forEach(bodies::add);
        return bodies;
    }
}
