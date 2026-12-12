package com.github.fpetrola.ooprot.parser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.resolution.TypeSolver;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.model.SymbolReference;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.javaparsermodel.JavaParserFacade;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;

/**
 * Resuelve tipos sobre unidades de compilación en memoria (la foto del dominio, que todavía no
 * está en disco). Combinado con el JDK por reflexión, es el resolvedor de cada foto (D-003, D-020).
 * No ve el classpath del servidor: solo el dominio y {@code java.*}/{@code javax.*}.
 */
public final class SnapshotTypeSolver implements TypeSolver {

    private final Map<String, TypeDeclaration<?>> typesByQualifiedName = new HashMap<>();
    private TypeSolver parent;

    private SnapshotTypeSolver(List<CompilationUnit> units) {
        units.forEach(unit -> unit.walk(TypeDeclaration.class, this::register));
    }

    private void register(TypeDeclaration<?> type) {
        type.getFullyQualifiedName().ifPresent(name -> typesByQualifiedName.put(name, type));
    }

    /**
     * Hace que las unidades resuelvan símbolos entre sí y contra el JDK. Antes suelta las fachadas
     * que JavaParser guarda por resolvedor: su caché estática retiene cada foto para siempre (D-021).
     */
    public static void connect(List<CompilationUnit> units) {
        releaseCachedFacades();
        TypeSolver solver = new CombinedTypeSolver(new SnapshotTypeSolver(units), new ReflectionTypeSolver(true));
        JavaSymbolSolver symbolSolver = new JavaSymbolSolver(solver);
        units.forEach(symbolSolver::inject);
    }

    /**
     * {@code JavaParserFacade} guarda una fachada por resolvedor raíz en un {@code WeakHashMap} cuyo
     * valor apunta a la clave, así que nunca se libera. Vaciarla es seguro: una fachada se recrea a
     * pedido y es equivalente. Se vacía con el mismo monitor que usa {@code JavaParserFacade.get},
     * para no competir con otra resolución en curso.
     */
    private static void releaseCachedFacades() {
        synchronized (JavaParserFacade.class) {
            JavaParserFacade.clearInstances();
        }
    }

    @Override
    public TypeSolver getParent() {
        return parent;
    }

    @Override
    public void setParent(TypeSolver parent) {
        this.parent = parent;
    }

    @Override
    public SymbolReference<ResolvedReferenceTypeDeclaration> tryToSolveType(String name) {
        TypeDeclaration<?> type = typesByQualifiedName.get(name);
        if (type == null) {
            return SymbolReference.unsolved();
        }
        return SymbolReference.solved(JavaParserFacade.get(getRoot()).getTypeDeclaration(type));
    }

    @Override
    public SymbolReference<ResolvedReferenceTypeDeclaration> tryToSolveTypeInModule(String module, String name) {
        return tryToSolveType(name);
    }
}
