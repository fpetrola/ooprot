package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.LinkedHashSet;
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
import com.github.javaparser.resolution.declarations.ResolvedFieldDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;

/**
 * Los datos que usa el cuerpo de una operación de la clase medida (D-036):
 * <ul>
 * <li>atributos declarados en la clase usados directamente (con cualquier receptor), para TCC;</li>
 * <li>datos locales: atributos de la clase o de sus ancestros, directos o por accesores, para LAA;</li>
 * <li>datos ajenos ({@link ForeignDataAccess}): atributos de instancia de otras clases, directos o
 *     por accesores de clases del dominio, para ATFD y FDP;</li>
 * <li>métodos de la propia clase que invoca, para el cierre transitivo de TCC.</li>
 * </ul>
 * Los campos estáticos (constantes) no son datos. Del JDK solo cuentan los accesos directos a campos.
 */
final class DataAccesses {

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
        new OperationBody(body).nodes().forEach(accesses::examine);
        return accesses;
    }

    Set<String> declaredAttributes() {
        return Collections.unmodifiableSet(declaredAttributes);
    }

    Set<MethodDeclaration> ownCalls() {
        return Collections.unmodifiableSet(ownCalls);
    }

    Set<ForeignDataAccess> foreignData() {
        return Collections.unmodifiableSet(foreignData);
    }

    int localDataCount() {
        return localData.size();
    }

    private void examine(Node node) {
        if (node instanceof FieldAccessExpr access) {
            valueOf(access).ifPresent(value -> recordField(value, access.getNameAsString()));
        } else if (node instanceof NameExpr name && measured.mayReferToField(name.getNameAsString())) {
            recordField(measured.resolved(name, name::resolve), name.getNameAsString());
        } else if (node instanceof MethodCallExpr call) {
            methodOf(call).ifPresent(this::recordMethod);
        } else if (node instanceof MethodReferenceExpr reference && !"new".equals(reference.getIdentifier())) {
            recordMethod(measured.resolved(reference, reference::resolve));
        } else if (node instanceof RecordPatternExpr pattern) {
            recordDeconstruction(pattern);
        }
    }

    /**
     * Un patrón de record ({@code case Reg(int x, var y)}) lee los componentes que deconstruye, como
     * sus accesores implícitos. Solo para records de la foto (del JDK cuentan solo los campos directos).
     */
    private void recordDeconstruction(RecordPatternExpr pattern) {
        ResolvedReferenceTypeDeclaration type = measured.resolved(pattern, () -> pattern.getType().resolve()
                .asReferenceType().getTypeDeclaration().orElseThrow());
        type.toAst().filter(RecordDeclaration.class::isInstance).map(RecordDeclaration.class::cast).ifPresent(record -> {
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
    private Optional<ResolvedMethodDeclaration> methodOf(MethodCallExpr call) {
        if (call.getScope().filter(DataAccesses::isAnonymousClassCreation).isPresent()) {
            return Optional.empty();
        }
        try {
            return Optional.of(call.resolve());
        } catch (RuntimeException e) {
            if (isArrayClone(call)) {
                return Optional.empty();
            }
            return Optional.of(measured.resolved(call, () -> {
                throw e;
            }));
        }
    }

    /**
     * Lo que nombra un acceso con punto. Si no resuelve como valor y es una cadena de nombres que es
     * receptor de otra expresión ({@code java.math} en {@code java.math.BigInteger.ONE}), es un nombre de
     * paquete o de tipo y no un dato. El {@code length} de un arreglo tampoco es un dato.
     */
    private Optional<ResolvedValueDeclaration> valueOf(FieldAccessExpr access) {
        try {
            return Optional.of(access.resolve());
        } catch (RuntimeException e) {
            if (isQualifiedNameUsedAsScope(access) || isArrayLength(access)) {
                return Optional.empty();
            }
            Optional<ResolvedValueDeclaration> throughPattern = SwitchPatternVariable.namedBy(access.getScope())
                    .flatMap(variable -> variable.field(access.getNameAsString(), measured));
            return Optional.of(throughPattern.orElseGet(() -> measured.resolved(access, () -> {
                throw e;
            })));
        }
    }

    private void recordField(ResolvedValueDeclaration value, String name) {
        if (!value.isField()) {
            return;
        }
        ResolvedFieldDeclaration field = value.asField();
        if (field.isStatic()) {
            return;
        }
        record(field.declaringType().getQualifiedName(), name);
    }

    private void recordMethod(ResolvedMethodDeclaration method) {
        String owner = method.declaringType().getQualifiedName();
        Optional<MethodDeclaration> source = method.toAst().filter(MethodDeclaration.class::isInstance)
                .map(MethodDeclaration.class::cast);
        if (measured.isItself(owner)) {
            source.ifPresent(ownCalls::add);
        }
        Optional<String> attribute = source.isPresent()
                ? source.flatMap(declaration -> new Accessor(declaration).attribute())
                : implicitRecordAccessor(method);
        attribute.ifPresent(read -> record(owner, read));
    }

    /**
     * El componente que lee un accesor implícito de un record de la foto: un método sin AST, sin
     * parámetros, con el nombre de un componente.
     */
    private static Optional<String> implicitRecordAccessor(ResolvedMethodDeclaration method) {
        if (method.getNumberOfParams() != 0) {
            return Optional.empty();
        }
        return method.declaringType().toAst()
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
