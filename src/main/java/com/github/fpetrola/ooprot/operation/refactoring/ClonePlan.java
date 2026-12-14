package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.modeling.GeneratedCode;
import com.github.fpetrola.ooprot.operation.modeling.NewClass;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.parser.ParsedType;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.HoleKind;
import com.github.fpetrola.ooprot.rules.design.ParameterizableClones;
import com.github.fpetrola.ooprot.rules.design.ParameterizableClones.CloneGroup;
import com.github.fpetrola.ooprot.rules.design.ParameterizableClones.GroupHole;
import com.github.fpetrola.ooprot.rules.design.ParameterizableClones.GroupOrDifference;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.DoubleLiteralExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Lo que pidió el agente con {@code parameterizeClasses} (D-168, tramo 12f) y su plan sobre la foto: el grupo de clones
 * ({@link ParameterizableClones#exactGroup}), un parámetro por lugar de hueco en el orden de {@code evidence.holes}, la
 * clase nueva (value object si los clones no tienen estado y todos los huecos son literales o constantes; concepto si no),
 * la reescritura de cada {@code new Clon()} del dominio a {@code new Nueva(valores)} y el borrado de los clones. Las
 * precondiciones van todas juntas (falla cerrado, nada a medias).
 */
final class ClonePlan {

    private static final Set<String> PRIMITIVES = Set.of("byte", "short", "int", "long", "float", "double", "boolean",
            "char", "String", "java.lang.String", "Byte", "Short", "Integer", "Long", "Float", "Double", "Boolean",
            "Character");

    private record RequestedParameter(String name, Optional<ParsedType> type) {
    }

    private final List<ClassName> classes;
    private final ClassName newName;
    private final List<RequestedParameter> parameters;
    private final ParsedResponsibility responsibility;

    private ClonePlan(List<ClassName> classes, ClassName newName, List<RequestedParameter> parameters,
            ParsedResponsibility responsibility) {
        this.classes = List.copyOf(classes);
        this.newName = newName;
        this.parameters = List.copyOf(parameters);
        this.responsibility = responsibility;
    }

    static ClonePlan from(OperationRequest request, SnippetParser parser) {
        List<ClassName> classes = new ArrayList<>();
        List<String> names = request.texts("classes");
        for (int i = 0; i < names.size(); i++) {
            classes.add(parser.className("classes[" + i + "]", names.get(i)));
        }
        if (new LinkedHashSet<>(classes).size() < 2) {
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "classes tiene que nombrar al menos dos clases"
                            + " distintas del mismo grupo de clones.")
                    .withEvidence(Map.of("classes", names))
                    .requiring("Reenviar parameterizeClasses con las clases de evidence.group de PARAMETERIZABLE_CLONES."));
        }
        List<RequestedParameter> parameters = new ArrayList<>();
        List<OperationRequest> requested = request.objects("parameters");
        for (int i = 0; i < requested.size(); i++) {
            OperationRequest parameter = requested.get(i);
            String path = "parameters[" + i + "]";
            String name = parser.variableName(path + ".name", parameter.requiredText("name")).toString();
            int index = i;
            parameters.add(new RequestedParameter(name, parameter.text("type")
                    .map(type -> parser.type(path + ".type", type))));
            if (parameters.stream().limit(index).anyMatch(other -> other.name().equals(name))) {
                throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "Dos parámetros se llaman '" + name + "'.")
                        .withEvidence(Map.of("argument", path + ".name"))
                        .requiring("Darle a cada parámetro un nombre propio."));
            }
        }
        return new ClonePlan(classes, parser.className("newName", request.requiredText("newName")), parameters,
                parser.responsibility("responsibility", request.requiredText("responsibility")));
    }

    /** El plan sobre la foto, o {@link RejectedException} con todos los impedimentos. */
    Analysis analyze(DomainSnapshot snapshot) {
        List<Rejection> rejections = new ArrayList<>();
        List<String> missing = classes.stream().filter(name -> !snapshot.contains(name)).map(ClassName::toString).toList();
        if (!missing.isEmpty()) {
            throw new RejectedException(List.of(notAGroup("No están en el dominio: " + String.join(", ", missing) + ".")));
        }
        List<ClassOrInterfaceDeclaration> declarations = new ArrayList<>();
        for (ClassName name : classes) {
            TypeDeclaration<?> type = snapshot.inspect(name, declared -> declared).orElseThrow();
            if (!(type instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()) {
                throw new RejectedException(List.of(notAGroup(name + " no es una clase concreta.")));
            }
            declarations.add(declaration);
        }
        GroupOrDifference found = snapshot.inspectModel(model -> ParameterizableClones.exactGroup(model, declarations));
        if (found.group().isEmpty()) {
            throw new RejectedException(List.of(notAGroup("La primera diferencia que no es hueco: " + found.difference())));
        }
        CloneGroup group = found.group().get();
        if (group.holes().isEmpty()) {
            rejections.add(notAGroup("Las clases son iguales: no hay ningún dato que pasar a parámetro; quitar las que"
                    + " sobran con removeClass después de redefinir sus emisores."));
        }
        List<GroupHole> selectors = group.holes().stream().filter(hole -> hole.kind() == HoleKind.PARALLEL_SELECTOR)
                .toList();
        if (!selectors.isEmpty()) {
            GroupHole first = selectors.getFirst();
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Un hueco es un selector paralelo (" + String.join(" / ",
                            first.values()) + " en " + first.member() + "): en Java no se pasa a parámetro sin reflexión"
                            + " ni lambdas.")
                    .withSubcode("PARALLEL_SELECTOR")
                    .withEvidence(Map.of("method", first.member(), "values", first.values()))
                    .requiring("Primero definí en el receptor un mensaje unificado que reciba el dato (defineMessage, por"
                            + " ejemplo Flags.matches(Flag, boolean) o Z80.loadImmediate(Register)), redefiní cada clon"
                            + " para usarlo (redefineMessage con intent: refactor; el hueco pasa a ser una constante o un"
                            + " literal) y después aplicá parameterizeClasses.")
                    .notValid("pasar un texto con el nombre del mensaje", "usar reflexión o una lambda por clon"));
        }
        List<GroupHole> collaborators = group.holes().stream().filter(hole -> hole.kind() == HoleKind.COLLABORATOR)
                .toList();
        if (!collaborators.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Un hueco es un colaborador distinto ("
                            + String.join(" / ", collaborators.getFirst().values()) + "): qué objeto se usa no es un valor que"
                            + " se pueda recibir al construir sin cambiar cuándo se lee.")
                    .withSubcode("COLLABORATOR_HOLE")
                    .withEvidence(Map.of("method", collaborators.getFirst().member(), "values",
                            collaborators.getFirst().values()))
                    .requiring("Redefiní cada clon (redefineMessage) para que le pida al receptor el colaborador por un"
                            + " dato (una constante o un value object) y después aplicá parameterizeClasses."));
        }
        if (parameters.size() != group.holes().size()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "El grupo tiene " + group.holes().size()
                            + " lugar(es) de hueco y se pidieron " + parameters.size() + " parámetro(s).")
                    .withSubcode("PARAMETER_COUNT")
                    .withEvidence(Map.of("holes", group.holes().stream().map(hole -> hole.kind() + " en " + hole.member()
                            + ": " + String.join(" / ", hole.values())).toList()))
                    .requiring("Un parámetro {name, type?} por lugar de hueco, en el orden de evidence.holes."));
        }
        if (snapshot.contains(newName)) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + newName + " ya existe en el dominio.")
                    .withSubcode("NAME_COLLISION")
                    .withEvidence(Map.of("class", newName.toString()))
                    .requiring("Elegir otro nombre del dominio para la clase parametrizada.")
                    .notValid("Agregar un sufijo (" + newName + "2) para esquivar el nombre."));
        }
        List<String> typed = snapshot.inspectModel(model -> typedUses(model));
        if (!typed.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Un clon se usa como tipo (declarado, instanceof, cast,"
                            + " referencia a clase o a constructor): no se puede reescribir sin cambiar el significado.")
                    .withSubcode("TYPED_USE")
                    .withEvidence(Map.of("items", typed))
                    .requiring("Redefiní esos lugares (redefineMessage) para que usen el rol y no la clase del clon, y"
                            + " después aplicá parameterizeClasses."));
        }
        List<String> withConstructor = declarations.stream().filter(declaration -> declaration.getConstructors().stream()
                .anyMatch(constructor -> !constructor.getParameters().isEmpty())).map(TypeDeclaration::getNameAsString)
                .toList();
        if (!withConstructor.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Un clon tiene constructor propio con argumentos ("
                            + String.join(", ", withConstructor) + "): sus construcciones no se reescriben solas.")
                    .withSubcode("CONSTRUCTOR_WITH_ARGUMENTS")
                    .withEvidence(Map.of("items", withConstructor))
                    .requiring("Pedir revisión humana con escalate, o dejar las clases como están."));
        }
        List<String> external = new ArrayList<>();
        classes.forEach(name -> external.addAll(snapshot.outsideUsesOf(name, Set.of())));
        if (!external.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Fuera del dominio (aplicación, tests) se usan los"
                            + " clones: el servidor no escribe ahí.")
                    .withSubcode("EXTERNAL_USE")
                    .withEvidence(Map.of("items", external))
                    .requiring("Pedir revisión humana con escalate para adaptar esos usos."));
        }
        boolean stateless = declarations.stream().allMatch(declaration -> declaration.getFields().isEmpty());
        boolean valueObject = stateless && group.holes().stream()
                .allMatch(hole -> hole.kind() == HoleKind.LITERAL || hole.kind() == HoleKind.CONSTANT);
        List<String> types = group.holes().stream().map(ClonePlan::holeType).toList();
        List<String> resolvedTypes = new ArrayList<>();
        for (int i = 0; i < types.size(); i++) {
            String type = i < parameters.size() ? parameters.get(i).type().map(requested -> requested.typeName().toString()).orElse(types.get(i))
                    : types.get(i);
            resolvedTypes.add(type);
        }
        List<String> primitives = new ArrayList<>();
        for (int i = 0; i < Math.min(parameters.size(), resolvedTypes.size()); i++) {
            if (PRIMITIVES.contains(resolvedTypes.get(i))) {
                primitives.add(parameters.get(i).name() + ": " + resolvedTypes.get(i));
            }
        }
        if (!valueObject && !primitives.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase parametrizada sería un concepto (los clones"
                            + " tienen estado) y un dato es primitivo (" + String.join(", ", primitives) + "): un concepto"
                            + " no colabora con primitivos (P-13).")
                    .withSubcode("PRIMITIVE_PARAMETER")
                    .withEvidence(Map.of("items", primitives))
                    .requiring("Definí un value object para ese dato (defineValueObject), redefiní cada clon para usar una"
                            + " constante de ese value object (redefineMessage) y después aplicá parameterizeClasses.")
                    .notValid("pasar el primitivo como colaborador del concepto"));
        }
        if (!rejections.isEmpty()) {
            throw new RejectedException(rejections);
        }
        return new Analysis(group, resolvedTypes, valueObject);
    }

    /** El grupo con el tipo de cada parámetro y si el resultado es un value object. */
    record Analysis(CloneGroup group, List<String> types, boolean valueObject) {
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        Analysis analysis = analyze(snapshot);
        CloneGroup group = analysis.group();
        ClassOrInterfaceDeclaration reference = group.classes().getFirst();
        CompilationUnit referenceUnit = reference.findCompilationUnit().orElseThrow();
        String packageName = referenceUnit.getPackageDeclaration().map(declaration -> declaration.getNameAsString())
                .orElseThrow();
        ClassOrInterfaceDeclaration copy = reference.clone();
        for (int i = 0; i < group.holes().size(); i++) {
            GroupHole hole = group.holes().get(i);
            CloneNormalizer.at(memberRoot(copy, hole.member()), hole.path()).replace(new NameExpr(parameters.get(i).name()));
        }
        ChangeSet changes = NewClass.named(newName, new PackageName(packageName)).create(snapshot,
                declaration -> shape(declaration, copy, referenceUnit, analysis));
        Set<String> cloneNames = group.names().stream().collect(Collectors.toCollection(LinkedHashSet::new));
        DomainSnapshot current = snapshot.apply(changes);
        List<ClassName> owners = new ArrayList<>();
        for (ClassName clone : classes) {
            current.constructionSitesOf(clone).stream().filter(owner -> !cloneNames.contains(owner.toString())
                    && !owners.contains(owner)).forEach(owners::add);
        }
        for (ClassName owner : owners) {
            ChangeSet rewritten = current.edit(owner, type -> rewrite(type, group));
            changes = changes.followedBy(rewritten);
            current = current.apply(rewritten);
        }
        for (ClassName clone : classes) {
            ChangeSet deletion = current.deleting(clone);
            changes = changes.followedBy(deletion);
            current = current.apply(deletion);
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("class", newName.toString());
        report.put("stereotype", analysis.valueObject() ? "value_object" : "concept");
        report.put("replaced", group.names());
        report.put("parameters", parameters.stream().map(RequestedParameter::name).toList());
        report.put("rewrittenIn", owners.stream().map(ClassName::toString).toList());
        return changes.reporting("parameterized", report);
    }

    private void shape(ClassOrInterfaceDeclaration declaration, ClassOrInterfaceDeclaration copy,
            CompilationUnit referenceUnit, Analysis analysis) {
        declaration.findCompilationUnit().ifPresent(unit -> referenceUnit.getImports().forEach(imported -> {
            if (!classes.contains(new ClassName(imported.getName().getIdentifier()))) {
                unit.addImport(imported.clone());
            }
        }));
        responsibility.installAsJavadocOf(declaration);
        declaration.setImplementedTypes(copy.getImplementedTypes());
        declaration.setExtendedTypes(copy.getExtendedTypes());
        for (int i = 0; i < parameters.size(); i++) {
            declaration.addField(analysis.types().get(i), parameters.get(i).name(), Modifier.Keyword.PRIVATE,
                    Modifier.Keyword.FINAL);
        }
        List<BodyDeclaration<?>> rest = new ArrayList<>();
        copy.getMembers().forEach(member -> rest.add(member.clone()));
        rest.stream().filter(FieldDeclaration.class::isInstance).forEach(declaration::addMember);
        ConstructorDeclaration constructor = declaration.addConstructor(Modifier.Keyword.PUBLIC);
        BlockStmt body = new BlockStmt();
        for (int i = 0; i < parameters.size(); i++) {
            constructor.addParameter(new Parameter(com.github.javaparser.StaticJavaParser.parseType(analysis.types().get(i)),
                    parameters.get(i).name()));
            body.addStatement("this." + parameters.get(i).name() + " = " + parameters.get(i).name() + ";");
        }
        constructor.setBody(body);
        rest.stream().filter(member -> !(member instanceof FieldDeclaration) && !(member instanceof ConstructorDeclaration))
                .forEach(declaration::addMember);
        if (analysis.valueObject()) {
            String comparisons = parameters.stream().map(parameter -> " && Objects.equals(this." + parameter.name()
                    + ", comparado." + parameter.name() + ")").collect(Collectors.joining());
            declaration.addMember(new GeneratedCode("@Override public boolean equals(Object objeto) { return objeto"
                    + " instanceof " + newName + " comparado" + comparisons + "; }").member());
            declaration.addMember(new GeneratedCode("@Override public int hashCode() { return Objects.hash("
                    + parameters.stream().map(parameter -> "this." + parameter.name()).collect(Collectors.joining(", "))
                    + "); }").member());
            declaration.findCompilationUnit().ifPresent(unit -> unit.addImport("java.util.Objects"));
        }
    }

    /** Cambia cada {@code new Clon()} por {@code new Nueva(valores del clon)} y quita los imports de los clones. */
    private void rewrite(TypeDeclaration<?> type, CloneGroup group) {
        List<String> names = group.names();
        type.findAll(ObjectCreationExpr.class, creation -> names.contains(creation.getType().getNameAsString()))
                .forEach(creation -> {
                    int index = names.indexOf(creation.getType().getNameAsString());
                    NodeList<Expression> arguments = new NodeList<>();
                    group.holes().forEach(hole -> arguments.add(((Expression) hole.nodes().get(index)).clone()));
                    creation.setType(new ClassOrInterfaceType(null, newName.toString()));
                    creation.setArguments(arguments);
                });
        type.findCompilationUnit().ifPresent(unit -> {
            List<ImportDeclaration> stale = unit.getImports().stream()
                    .filter(imported -> !imported.isAsterisk() && names.contains(imported.getName().getIdentifier()))
                    .toList();
            stale.forEach(Node::remove);
        });
    }

    private static Node memberRoot(ClassOrInterfaceDeclaration copy, String member) {
        for (BodyDeclaration<?> declaration : copy.getMembers()) {
            if (declaration instanceof MethodDeclaration method
                    && member.equals(method.getNameAsString() + "/" + method.getParameters().size())) {
                return method;
            }
            if (declaration instanceof ConstructorDeclaration constructor
                    && member.equals("<init>/" + constructor.getParameters().size())) {
                return constructor;
            }
            if (declaration instanceof FieldDeclaration field) {
                for (VariableDeclarator variable : field.getVariables()) {
                    if (variable.getNameAsString().equals(member)) {
                        return variable.getInitializer().orElseThrow();
                    }
                }
            }
        }
        throw new IllegalStateException("No está el miembro " + member);
    }

    /** El tipo de un hueco: el del literal, o el de la constante. */
    private static String holeType(GroupHole hole) {
        Node node = hole.nodes().getFirst();
        if (node instanceof BooleanLiteralExpr) {
            return "boolean";
        }
        if (node instanceof IntegerLiteralExpr) {
            return "int";
        }
        if (node instanceof LongLiteralExpr) {
            return "long";
        }
        if (node instanceof DoubleLiteralExpr) {
            return "double";
        }
        if (node instanceof CharLiteralExpr) {
            return "char";
        }
        if (node instanceof StringLiteralExpr) {
            return "String";
        }
        if (node instanceof Expression expression && hole.kind() == HoleKind.CONSTANT) {
            try {
                ResolvedType type = expression.calculateResolvedType();
                if (type.isPrimitive()) {
                    return type.describe();
                }
                if (type.isReferenceType()) {
                    String qualified = type.asReferenceType().getQualifiedName();
                    return qualified.substring(qualified.lastIndexOf('.') + 1);
                }
            } catch (RuntimeException | StackOverflowError e) {
                return expression.asFieldAccessExpr().getScope().toString();
            }
            return expression.asFieldAccessExpr().getScope().toString();
        }
        return "Object";
    }

    /** Los usos de un clon como tipo en el dominio (fuera de los propios clones y de {@code new Clon()}). */
    private List<String> typedUses(List<TypeDeclaration<?>> model) {
        Set<String> names = classes.stream().map(ClassName::toString).collect(Collectors.toSet());
        List<String> uses = new ArrayList<>();
        for (TypeDeclaration<?> type : model) {
            if (names.contains(type.getNameAsString())) {
                continue;
            }
            type.findAll(ClassOrInterfaceType.class, reference -> names.contains(reference.getNameAsString())
                            && !(reference.getParentNode().orElse(null) instanceof ObjectCreationExpr))
                    .forEach(reference -> uses.add(type.getNameAsString() + ":" + reference.getBegin()
                            .map(position -> position.line).orElse(0) + " " + reference));
            type.findAll(MethodReferenceExpr.class, reference -> names.contains(reference.getScope().toString()))
                    .forEach(reference -> uses.add(type.getNameAsString() + ":" + reference.getBegin()
                            .map(position -> position.line).orElse(0) + " " + reference));
            type.findAll(NameExpr.class, name -> names.contains(name.getNameAsString()))
                    .forEach(name -> uses.add(type.getNameAsString() + ":" + name.getBegin()
                            .map(position -> position.line).orElse(0) + " " + name));
        }
        return uses;
    }

    private Rejection notAGroup(String why) {
        return Rejection.of(RuleId.PRECONDITION_FAILED, "Las clases " + classes + " no son un grupo de clones. " + why)
                .withSubcode("NOT_A_CLONE_GROUP")
                .withEvidence(Map.of("classes", classes.stream().map(ClassName::toString).toList(), "difference", why))
                .requiring("Pedir parameterizeClasses con las clases de evidence.group de PARAMETERIZABLE_CLONES, o"
                        + " redefinir los clones (redefineMessage) para que solo difieran en literales o constantes.");
    }
}
