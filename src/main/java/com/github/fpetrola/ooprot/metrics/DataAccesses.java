package com.github.fpetrola.ooprot.metrics;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.RecordPatternExpr;
import com.github.javaparser.ast.visitor.VoidVisitorWithDefaults;
import com.github.javaparser.resolution.declarations.ResolvedFieldDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;

/**
 * Los datos que usa el código de una operación de la clase medida (D-036):
 * <ul>
 * <li>atributos declarados en la clase usados directamente (con cualquier receptor), para TCC;</li>
 * <li>datos locales: atributos de la clase, de sus ancestros o de los tipos que declara adentro
 *     (anidados, locales, anónimos), directos o por accesores, para LAA;</li>
 * <li>datos ajenos ({@link ForeignDataAccess}): atributos de instancia de otras clases, directos o
 *     por accesores de clases del dominio, para ATFD y FDP;</li>
 * <li>métodos de la propia clase que invoca, para el cierre transitivo de TCC.</li>
 * </ul>
 * Los campos estáticos (constantes) no son datos. Del JDK solo cuentan los accesos directos a campos.
 * Cada nodo se examina con un visitor que no recorre los hijos (los recorre {@link OperationBody}).
 */
final class DataAccesses extends VoidVisitorWithDefaults<Void> {

    private final MeasuredClass measured;
    private final Set<String> declaredAttributes = new LinkedHashSet<>();
    private final Set<String> localData = new LinkedHashSet<>();
    private final Set<ForeignDataAccess> foreignData = new TreeSet<>();
    private final Set<MethodDeclaration> ownCalls = new LinkedHashSet<>();

    private DataAccesses(MeasuredClass measured) {
        this.measured = measured;
    }

    static DataAccesses none(MeasuredClass measured) {
        return new DataAccesses(measured);
    }

    static DataAccesses in(Node body, MeasuredClass measured) {
        DataAccesses accesses = new DataAccesses(measured);
        new OperationBody(body).nodes().forEach(node -> node.accept(accesses, null));
        return accesses;
    }

    void addDeclaredAttributesTo(Collection<String> attributes) {
        attributes.addAll(declaredAttributes);
    }

    void addOwnCallsTo(Collection<MethodDeclaration> methods) {
        methods.addAll(ownCalls);
    }

    void addForeignDataTo(Collection<ForeignDataAccess> accesses) {
        accesses.addAll(foreignData);
    }

    /**
     * Las métricas del método: las de su propio código y, para la envidia, los datos que usa a través de
     * los métodos propios que alcanza ({@code reached}, él incluido; E-040).
     */
    MethodMetrics metricsOf(MemberName member, String selector, int cyclomaticComplexity, List<DataAccesses> reached) {
        Set<ForeignDataAccess> reachedForeign = new TreeSet<>();
        Set<String> reachedLocal = new LinkedHashSet<>();
        reached.forEach(accesses -> {
            reachedForeign.addAll(accesses.foreignData);
            reachedLocal.addAll(accesses.localData);
        });
        return new MethodMetrics(member.toString(), selector, cyclomaticComplexity, new DataUse(foreignData, localData.size()),
                new DataUse(reachedForeign, reachedLocal.size()));
    }

    @Override
    public void defaultAction(Node node, Void unused) {
        // los demás nodos no son accesos a datos
    }

    @Override
    public void visit(FieldAccessExpr access, Void unused) {
        valueOf(access).ifPresent(value -> recordField(access, value, access.getNameAsString()));
    }

    @Override
    public void visit(NameExpr name, Void unused) {
        if (measured.mayReferToField(name.getNameAsString())) {
            recordField(name, measured.resolved(name, name::resolve), name.getNameAsString());
        }
    }

    @Override
    public void visit(MethodCallExpr call, Void unused) {
        methodsOf(call).ifPresent(methods -> recordMethods(call, methods));
    }

    @Override
    public void visit(MethodReferenceExpr reference, Void unused) {
        if (!"new".equals(reference.getIdentifier())) {
            recordMethods(reference, measured.resolved(reference, () -> new Invocation(reference).candidates()));
        }
    }

    /**
     * Un patrón de record ({@code case Reg(int x, var y)}) lee los componentes que deconstruye, como
     * sus accesores implícitos, aunque la variable ligada no se use. Solo para records de la foto (del
     * JDK cuentan solo los campos directos).
     */
    @Override
    public void visit(RecordPatternExpr pattern, Void unused) {
        ResolvedReferenceTypeDeclaration type = measured.resolved(pattern, () -> pattern.getType().resolve()
                .asReferenceType().getTypeDeclaration().orElseThrow());
        measured.resolved(pattern, type::toAst).filter(RecordDeclaration.class::isInstance).map(RecordDeclaration.class::cast)
                .ifPresent(record -> {
                    int deconstructed = Math.min(record.getParameters().size(), pattern.getPatternList().size());
                    for (int i = 0; i < deconstructed; i++) {
                        record(type.getQualifiedName(), record.getParameter(i).getNameAsString());
                    }
                });
    }

    /**
     * El método que invoca una llamada. No son accesos a datos (y no se resuelven): un método de una
     * clase anónima usada como receptor ni el {@code clone()} de un arreglo.
     */
    private Optional<List<ResolvedMethodDeclaration>> methodsOf(MethodCallExpr call) {
        if (call.getScope().filter(DataAccesses::isAnonymousClassCreation).isPresent() || isArrayClone(call)) {
            return Optional.empty();
        }
        return Optional.of(measured.resolved(call, () -> new Invocation(call).candidates()));
    }

    /**
     * Lo que nombra un acceso con punto. Si el solver no lo resuelve, se intenta a través de una variable
     * de patrón ({@link PatternVariable}). Si tampoco y es una cadena de nombres que es receptor de otra
     * expresión ({@code java.math} en {@code java.math.BigInteger.ONE}), es un nombre de paquete o de
     * tipo y no un dato. El {@code length} de un arreglo tampoco es un dato.
     */
    private Optional<ResolvedValueDeclaration> valueOf(FieldAccessExpr access) {
        try {
            return Optional.of(access.resolve());
        } catch (RuntimeException e) {
            Optional<ResolvedValueDeclaration> throughPattern = PatternVariable.fieldOf(access, measured);
            if (throughPattern.isPresent() || isQualifiedNameUsedAsScope(access) || isArrayLength(access)) {
                return throughPattern;
            }
            return Optional.of(measured.resolved(access, () -> {
                throw e;
            }));
        }
    }

    private void recordField(Node node, ResolvedValueDeclaration value, String name) {
        if (!value.isField()) {
            return;
        }
        ResolvedFieldDeclaration field = value.asField();
        if (field.isStatic()) {
            return;
        }
        record(measured.resolved(node, () -> field.declaringType().getQualifiedName()), name);
    }

    /**
     * Los métodos que puede invocar una llamada o referencia ({@link Invocation}): uno si el solver la
     * resuelve, varios si se dedujo por nombre. Es un acceso si todos los candidatos leen el mismo
     * atributo; si ninguno es accesor, no lo es; si no coinciden, no se puede saber y falla cerrado.
     */
    private void recordMethods(Node node, List<ResolvedMethodDeclaration> methods) {
        Set<Set<String>> reads = new LinkedHashSet<>();
        for (ResolvedMethodDeclaration method : methods) {
            String owner = measured.resolved(node, () -> method.declaringType().getQualifiedName());
            Optional<MethodDeclaration> source = measured.resolved(node, method::toAst)
                    .filter(MethodDeclaration.class::isInstance)
                    .map(MethodDeclaration.class::cast);
            if (measured.isItself(owner)) {
                source.ifPresent(ownCalls::add);
            }
            Set<String> attributes = source.map(declaration -> new Accessor(declaration).attributes())
                    .orElseGet(() -> implicitRecordAccessor(node, method).map(Set::of).orElse(Set.of()));
            Set<String> read = new java.util.TreeSet<>();
            attributes.forEach(attribute -> read.add(owner + "#" + attribute));
            reads.add(read);
        }
        if (reads.size() > 1) {
            measured.resolved(node, () -> {
                throw new IllegalStateException("Candidatos que leen datos distintos: " + reads);
            });
        }
        reads.iterator().next().forEach(read -> record(read.substring(0, read.indexOf('#')),
                read.substring(read.indexOf('#') + 1)));
    }

    /**
     * El componente que lee un accesor implícito de un record de la foto: un método sin AST, sin
     * parámetros, con el nombre de un componente.
     */
    private Optional<String> implicitRecordAccessor(Node node, ResolvedMethodDeclaration method) {
        if (method.getNumberOfParams() != 0) {
            return Optional.empty();
        }
        return measured.resolved(node, () -> method.declaringType().toAst())
                .filter(RecordDeclaration.class::isInstance)
                .map(RecordDeclaration.class::cast)
                .flatMap(record -> record.getParameters().stream()
                        .map(component -> component.getNameAsString())
                        .filter(component -> component.equals(method.getName()))
                        .findFirst());
    }

    private void record(String owner, String attribute) {
        if (measured.isItself(owner) && measured.declaresAttribute(attribute)) {
            declaredAttributes.add(attribute);
        }
        if (measured.isRelatedTo(owner)) {
            localData.add(owner + "." + attribute);
        } else {
            foreignData.add(new ForeignDataAccess(owner, attribute));
        }
    }

    private static boolean isQualifiedNameUsedAsScope(FieldAccessExpr access) {
        boolean usedAsScope = access.getParentNode().map(parent ->
                parent instanceof FieldAccessExpr outer && outer.getScope() == access
                        || parent instanceof MethodCallExpr call && call.getScope().filter(scope -> scope == access).isPresent()
                        || parent instanceof MethodReferenceExpr reference && reference.getScope() == access)
                .orElse(false);
        return usedAsScope && isNameChain(access);
    }

    private static boolean isNameChain(Expression expression) {
        return expression.isNameExpr()
                || expression.isFieldAccessExpr() && isNameChain(expression.asFieldAccessExpr().getScope());
    }

    private static boolean isArrayLength(FieldAccessExpr access) {
        return "length".equals(access.getNameAsString()) && isArrayTyped(access.getScope());
    }

    private static boolean isArrayClone(MethodCallExpr call) {
        return "clone".equals(call.getNameAsString()) && call.getArguments().isEmpty()
                && call.getScope().filter(DataAccesses::isArrayTyped).isPresent();
    }

    /** Si una expresión es un arreglo. El solver tipa {@code xs.clone()} como {@code Object}; es del tipo de {@code xs}. */
    private static boolean isArrayTyped(Expression expression) {
        if (expression instanceof MethodCallExpr call && isArrayClone(call)) {
            return true;
        }
        try {
            return expression.calculateResolvedType().isArray();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean isAnonymousClassCreation(Expression expression) {
        return expression instanceof ObjectCreationExpr creation && creation.getAnonymousClassBody().isPresent();
    }
}
