package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.refactoring.cases.CodePositions;
import com.github.fpetrola.ooprot.operation.refactoring.cases.Residue;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.ast.type.UnknownType;
import com.github.javaparser.resolution.declarations.ResolvedMethodLikeDeclaration;

/**
 * Los usos del código de tipo en el resto del dominio (9b.3, "usos externos"), con la lista blanca de
 * {@link CodePositions} (revisión de los pasos 1 a 7): cada expresión del código que no está en una posición de la
 * lista es residuo. Se revisan todas las clases del dominio menos el código de tipo; de los métodos del dueño que se
 * trasladan, todo menos el propio campo de estado y las constantes (los especializa el refactoring); del código de
 * tipo, los métodos que pasan al rol, menos {@code this} y las constantes. Además: un estático que no es una constante
 * ({@code STATIC_MEMBER}), un {@code new} del código ({@code CODE_WITHOUT_CASE}), un mapa o conjunto con clave del
 * código y un record con un componente del código, cuyo {@code equals} implícito compara casos ({@code CASE_COMPARISON}).
 * Las expresiones candidatas se eligen por nombre (variables, campos y parámetros del código, {@code var}, parámetros de
 * lambda sin tipo, métodos que devuelven el código, constantes) y se confirman con la foto; lo que no se resuelve
 * cuenta como uso (falla cerrado, riesgo de 9b.11).
 */
final class CodeUses {

    private static final Set<String> HASHED = Set.of("Map", "HashMap", "TreeMap", "LinkedHashMap", "SortedMap",
            "NavigableMap", "Set", "HashSet", "TreeSet", "LinkedHashSet", "SortedSet", "NavigableSet", "EnumMap",
            "ConcurrentHashMap");

    private final ClassName code;
    private final String qualifiedCode;
    private final Set<String> constants;
    private final String stateField;
    private final CodePositions positions;
    private final Set<String> variables = new HashSet<>();
    private final Set<String> methods = new HashSet<>();
    private final HistoryLists histories;
    private Set<String> domain = Set.of();

    CodeUses(ClassName code, String qualifiedCode, String codeField, Set<String> constants, Set<String> argumentReaders,
            Set<String> roleSelectors, String stateField) {
        this.code = code;
        this.qualifiedCode = qualifiedCode;
        this.constants = Set.copyOf(constants);
        this.stateField = stateField;
        this.histories = new HistoryLists(code.toString());
        this.positions = new CodePositions(codeField, roleSelectors, argumentReaders, this::isConstant,
                "CODE_TESTED_OUTSIDE_OWNER", this::acceptsCode, this::returnsCode, this::resolvesToCode,
                declarator -> isCodeType(declarator.getType()) || declarator.getType().isVarType());
    }

    /**
     * Agrega al residuo los usos del código en el dominio.
     *
     * @param moved     los métodos del dueño que se trasladan
     * @param receivers los métodos del código de tipo que pasan al rol
     */
    void scan(DomainSnapshot snapshot, List<MethodDeclaration> moved, List<MethodDeclaration> receivers, Residue residue) {
        String packagePrefix = qualifiedCode.substring(0, qualifiedCode.length() - code.toString().length());
        Set<String> qualified = new HashSet<>();
        snapshot.classNames().forEach(name -> qualified.add(packagePrefix + name));
        domain = qualified;
        for (ClassName name : snapshot.classNames()) {
            snapshot.inspect(name, declared -> declared).ifPresent(this::collectCandidates);
        }
        for (ClassName name : snapshot.classNames()) {
            TypeDeclaration<?> type = snapshot.inspect(name, declared -> declared).orElseThrow();
            if (name.equals(code)) {
                receivers.forEach(method -> method.walk(Node.class, node -> {
                    if (!isConstant(node) && !isConstantName(node)) {
                        candidate(type, node, residue);
                    }
                }));
                continue;
            }
            staticImports(type, residue);
            type.walk(Node.class, node -> {
                Optional<MethodDeclaration> movedMethod = node.findAncestor(MethodDeclaration.class)
                        .filter(method -> moved.stream().anyMatch(candidate -> candidate == method));
                if (movedMethod.isEmpty()) {
                    structural(type, node, residue);
                    candidate(type, node, residue);
                } else if (!isConstant(node) && !isConstantName(node) && !isOwnState(node, movedMethod.get())) {
                    candidate(type, node, residue);
                }
            });
        }
    }

    /**
     * Un import estático de un miembro del código de tipo dentro del dominio ({@code import static ...Estado.C;} o
     * {@code ...Estado.*}): el refactoring no lo reescribe y javac rechazaría el resultado. Es precondición propia,
     * {@code STATIC_IMPORT} (D-115), en lugar de un {@code COMPILE_FAILED} (D-111.4).
     */
    private void staticImports(TypeDeclaration<?> type, Residue residue) {
        type.findCompilationUnit().ifPresent(unit -> unit.getImports().stream().filter(found -> found.isStatic())
                .filter(found -> found.isAsterisk() ? found.getNameAsString().equals(qualifiedCode)
                        : found.getName().getQualifier().map(Object::toString).filter(qualifiedCode::equals).isPresent())
                .forEach(found -> residue.add("STATIC_IMPORT", type.getNameAsString(), "", found.toString().strip(),
                        "importa estáticamente un miembro del código de tipo: el refactoring no reescribe imports")));
    }

    private void collectCandidates(TypeDeclaration<?> type) {
        type.findAll(VariableDeclarator.class, declarator -> isCodeType(declarator.getType()) || declarator.getType().isVarType())
                .forEach(declarator -> variables.add(declarator.getNameAsString()));
        type.findAll(Parameter.class, parameter -> isCodeType(parameter.getType()) || parameter.getType() instanceof UnknownType)
                .forEach(parameter -> variables.add(parameter.getNameAsString()));
        type.findAll(MethodDeclaration.class, method -> isCodeType(method.getType()))
                .forEach(method -> methods.add(method.getNameAsString()));
    }

    private void candidate(TypeDeclaration<?> type, Node node, Residue residue) {
        boolean byName = switch (node) {
            case NameExpr name -> variables.contains(name.getNameAsString()) || constants.contains(name.getNameAsString());
            case FieldAccessExpr access -> !isTypeName(access.getScope()) && variables.contains(access.getNameAsString())
                    || isConstant(access);
            case MethodCallExpr call -> methods.contains(call.getNameAsString()) && !isTypeName(call.getScope().orElse(null));
            default -> false;
        };
        if (byName && isCode((Expression) node)) {
            positions.check((Expression) node).ifPresent(found -> residue.add(found.subcode(), where(type, node), "",
                    found.node().toString(), found.reason()));
        }
    }

    private void structural(TypeDeclaration<?> type, Node node, Residue residue) {
        String where = where(type, node);
        switch (node) {
            case FieldAccessExpr access when isTypeName(access.getScope()) && !constants.contains(access.getNameAsString()) ->
                    residue.add("STATIC_MEMBER", where, "", access.toString(), "usa un estático del código de tipo que no es"
                            + " una de sus constantes");
            case MethodCallExpr call when call.getScope().filter(this::isTypeName).isPresent()
                    && (call.getNameAsString().equals("values") || call.getNameAsString().equals("valueOf")) ->
                    residue.add("TEXT_OF_THE_CODE", where, "", call.toString(), "usa la lista o el nombre de los casos del"
                            + " enum");
            case MethodCallExpr call when call.getScope().filter(this::isTypeName).isPresent() ->
                    residue.add("STATIC_MEMBER", where, "", call.toString(), "usa un método estático del código de tipo");
            case ObjectCreationExpr creation when creation.getType().getNameAsString().equals(code.toString()) ->
                    residue.add("CODE_WITHOUT_CASE", where, "", creation.toString(), "construye el código fuera de sus"
                            + " constantes");
            case ClassOrInterfaceType hashed when HASHED.contains(hashed.getNameAsString()) && keyIsCode(hashed) ->
                    residue.add("CASE_COMPARISON", where, "", hashed.toString(), "usa el código como clave de un mapa o"
                            + " elemento de un conjunto: compara casos por igualdad");
            case RecordDeclaration record when record.getParameters().stream().anyMatch(parameter -> mentionsCode(parameter.getType())) ->
                    residue.add("CASE_COMPARISON", where, "", record.getNameAsString() + record.getParameters(), "un record"
                            + " con un componente del código: su equals y su hash implícitos comparan casos por igualdad");
            default -> {
            }
        }
    }

    /** El campo de estado del dueño leído en un método que se traslada (no está sombreado por un parámetro o local). */
    private boolean isOwnState(Node node, MethodDeclaration method) {
        boolean named = node instanceof NameExpr name && name.getNameAsString().equals(stateField)
                || node instanceof FieldAccessExpr access && access.getScope().isThisExpr()
                        && access.getNameAsString().equals(stateField);
        return named && !(node.getParentNode().orElse(null) instanceof com.github.javaparser.ast.expr.MethodReferenceExpr)
                && method.getParameters().stream().noneMatch(parameter -> parameter.getNameAsString().equals(stateField))
                && method.findAll(VariableDeclarator.class, variable -> variable.getNameAsString().equals(stateField)).isEmpty();
    }

    private boolean acceptsCode(Node node, Integer index) {
        if (node instanceof MethodCallExpr call && index == 0 && histories.isHarmlessAdd(call)) {
            return true;
        }
        try {
            ResolvedMethodLikeDeclaration declaration = node instanceof MethodCallExpr call ? call.resolve()
                    : ((ObjectCreationExpr) node).resolve();
            String declaring = declaration.declaringType().getQualifiedName();
            if (!domain.contains(declaring) || declaring.equals(qualifiedCode) || index >= declaration.getNumberOfParams()) {
                return false;
            }
            var parameter = declaration.getParam(index);
            return !parameter.isVariadic() && parameter.getType().isReferenceType()
                    && parameter.getType().asReferenceType().getQualifiedName().equals(qualifiedCode);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private boolean returnsCode(ReturnStmt returned) {
        Optional<Node> callable = returned.findAncestor(Node.class, node -> node instanceof LambdaExpr
                || node instanceof CallableDeclaration<?>);
        return callable.filter(found -> found instanceof MethodDeclaration method && isCodeType(method.getType()))
                .isPresent();
    }

    private boolean isCodeType(Type type) {
        return type.isClassOrInterfaceType() && type.asClassOrInterfaceType().getNameAsString().equals(code.toString())
                && type.asClassOrInterfaceType().getTypeArguments().isEmpty();
    }

    private boolean mentionsCode(Type type) {
        return !type.findAll(ClassOrInterfaceType.class, found -> found.getNameAsString().equals(code.toString())).isEmpty();
    }

    private boolean keyIsCode(ClassOrInterfaceType hashed) {
        return hashed.getTypeArguments().flatMap(arguments -> arguments.getFirst())
                .filter(Type::isClassOrInterfaceType)
                .map(argument -> argument.asClassOrInterfaceType().getNameAsString().equals(code.toString()))
                .orElse(false);
    }

    private boolean isConstant(Node node) {
        return node instanceof FieldAccessExpr access && isTypeName(access.getScope())
                && constants.contains(access.getNameAsString());
    }

    /** Una constante sin calificar (dentro del código de tipo, o importada estáticamente). */
    private boolean isConstantName(Node node) {
        return node instanceof NameExpr name && constants.contains(name.getNameAsString()) && isCode(name);
    }

    private boolean isConstant(Expression expression) {
        return isConstant((Node) expression) || isConstantName(expression);
    }

    private boolean isTypeName(Expression expression) {
        return expression instanceof NameExpr name && name.getNameAsString().equals(code.toString())
                || expression instanceof FieldAccessExpr access && access.toString().endsWith("." + code)
                        && access.getNameAsString().equals(code.toString());
    }

    /** Si la expresión es del código de tipo; lo que no se resuelve cuenta (falla cerrado). */
    private boolean isCode(Expression expression) {
        if (isConstant((Node) expression)) {
            return true;
        }
        try {
            var resolved = expression.calculateResolvedType();
            return resolved.isReferenceType() && resolved.asReferenceType().getQualifiedName().equals(qualifiedCode);
        } catch (RuntimeException e) {
            return true;
        }
    }

    /** Si el destino de una asignación es del código; lo que no se resuelve no lo es (falla cerrado). */
    private boolean resolvesToCode(Expression expression) {
        try {
            var resolved = expression.calculateResolvedType();
            return resolved.isReferenceType() && resolved.asReferenceType().getQualifiedName().equals(qualifiedCode);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static String where(TypeDeclaration<?> type, Node node) {
        return type.getNameAsString() + node.findAncestor(CallableDeclaration.class)
                .map(callable -> "." + (callable instanceof MethodDeclaration ? callable.getNameAsString() : "<init>"))
                .orElse("");
    }
}
